-- Own-product inventory ledger. Existing stock remains the live opening quantity;
-- this migration does not rewrite products, supplier balances, or historical orders.

create table if not exists public.own_inventory_purchases (
  id uuid primary key default gen_random_uuid(),
  product_id text not null references public.products(id) on delete restrict,
  quantity integer not null check (quantity > 0),
  unit_cost numeric(12,2) not null check (unit_cost >= 0),
  total_cost numeric(14,2) generated always as (quantity * unit_cost) stored,
  vendor_name text not null default '',
  invoice_ref text not null default '',
  note text not null default '',
  created_by uuid references auth.users(id),
  created_at timestamptz not null default now()
);

create index if not exists own_inventory_purchases_product_created_idx
  on public.own_inventory_purchases(product_id, created_at desc);

create table if not exists public.own_inventory_adjustments (
  id uuid primary key default gen_random_uuid(),
  product_id text not null references public.products(id) on delete restrict,
  quantity_delta integer not null check (quantity_delta <> 0),
  unit_cost_snapshot numeric(12,2) not null default 0 check (unit_cost_snapshot >= 0),
  stock_before integer not null check (stock_before >= 0),
  stock_after integer not null check (stock_after >= 0),
  reason text not null,
  created_by uuid references auth.users(id),
  created_at timestamptz not null default now()
);

create index if not exists own_inventory_adjustments_product_created_idx
  on public.own_inventory_adjustments(product_id, created_at desc);

alter table public.own_inventory_purchases enable row level security;
alter table public.own_inventory_adjustments enable row level security;
revoke all on public.own_inventory_purchases, public.own_inventory_adjustments from anon, authenticated;

create or replace function public.admin_record_own_product_purchase(
  p_product_id text,
  p_quantity integer,
  p_unit_cost numeric,
  p_vendor_name text default '',
  p_invoice_ref text default '',
  p_note text default ''
) returns uuid
language plpgsql security definer
set search_path = public, private, pg_temp
as $$
declare
  v_stock integer;
  v_cost numeric(12,2);
  v_id uuid;
begin
  if not private.can_manage_products() then raise exception 'অনুমতি নেই'; end if;
  if p_quantity is null or p_quantity <= 0 or p_unit_cost is null or p_unit_cost < 0 then
    raise exception 'ক্রয়ের পরিমাণ ও একক ক্রয়মূল্য সঠিকভাবে দিন';
  end if;

  select stock, purchase_price into v_stock, v_cost
  from public.products
  where id = p_product_id and coalesce(supplier_id, 'own') = 'own'
  for update;

  if not found then raise exception 'নিজস্ব পণ্য পাওয়া যায়নি'; end if;

  update public.products
  set stock = coalesce(stock, 0) + p_quantity,
      purchase_price = case
        when coalesce(stock, 0) <= 0 then p_unit_cost
        else round(((coalesce(stock, 0) * coalesce(purchase_price, 0)) + (p_quantity * p_unit_cost))
                   / (coalesce(stock, 0) + p_quantity), 2)
      end
  where id = p_product_id;

  insert into public.own_inventory_purchases(
    product_id, quantity, unit_cost, vendor_name, invoice_ref, note, created_by
  ) values (
    p_product_id, p_quantity, p_unit_cost,
    left(coalesce(p_vendor_name, ''), 200),
    left(coalesce(p_invoice_ref, ''), 200),
    left(coalesce(p_note, ''), 2000),
    auth.uid()
  ) returning id into v_id;

  return v_id;
end;
$$;

create or replace function public.admin_adjust_own_product_stock(
  p_product_id text,
  p_quantity_delta integer,
  p_reason text
) returns uuid
language plpgsql security definer
set search_path = public, private, pg_temp
as $$
declare
  v_stock integer;
  v_cost numeric(12,2);
  v_after integer;
  v_id uuid;
begin
  if not private.can_manage_products() then raise exception 'অনুমতি নেই'; end if;
  if p_quantity_delta is null or p_quantity_delta = 0
     or nullif(trim(coalesce(p_reason, '')), '') is null then
    raise exception 'স্টক পরিবর্তনের পরিমাণ ও কারণ লিখুন';
  end if;

  select coalesce(stock, 0), coalesce(purchase_price, 0)
    into v_stock, v_cost
  from public.products
  where id = p_product_id and coalesce(supplier_id, 'own') = 'own'
  for update;

  if not found then raise exception 'নিজস্ব পণ্য পাওয়া যায়নি'; end if;
  v_after := v_stock + p_quantity_delta;
  if v_after < 0 then raise exception 'স্টক শূন্যের নিচে নামানো যাবে না'; end if;

  update public.products set stock = v_after where id = p_product_id;

  insert into public.own_inventory_adjustments(
    product_id, quantity_delta, unit_cost_snapshot, stock_before, stock_after, reason, created_by
  ) values (
    p_product_id, p_quantity_delta, v_cost, v_stock, v_after,
    left(trim(p_reason), 2000), auth.uid()
  ) returning id into v_id;

  return v_id;
end;
$$;

create or replace function public.admin_get_own_inventory_summary()
returns jsonb
language plpgsql stable security definer
set search_path = public, private, pg_temp
as $$
declare
  v_result jsonb;
begin
  if not private.can_manage_products() then raise exception 'অনুমতি নেই'; end if;

  select jsonb_build_object(
    'product_count', count(*),
    'stock_units', coalesce(sum(coalesce(stock, 0)), 0),
    'stock_value', coalesce(sum(coalesce(stock, 0) * coalesce(purchase_price, 0)), 0)
  ) into v_result
  from public.products
  where coalesce(supplier_id, 'own') = 'own';

  v_result := v_result || jsonb_build_object(
    'purchase_total', coalesce((
      select sum(p.total_cost)
      from public.own_inventory_purchases p
      join public.products pr on pr.id = p.product_id
      where coalesce(pr.supplier_id, 'own') = 'own'
    ), 0),
    'purchase_units', coalesce((
      select sum(p.quantity)
      from public.own_inventory_purchases p
      join public.products pr on pr.id = p.product_id
      where coalesce(pr.supplier_id, 'own') = 'own'
    ), 0),
    'sales_total', coalesce((
      select sum((item->>'price')::numeric * (item->>'qty')::numeric)
      from public.orders o
      cross join lateral jsonb_array_elements(coalesce(o.items, '[]'::jsonb)) item
      join public.products pr on pr.id = item->>'id'
      where coalesce(pr.supplier_id, 'own') = 'own'
        and o.status in ('delivered', 'completed')
        and coalesce(o.refund_status, '') <> 'approved'
    ), 0),
    'sold_units', coalesce((
      select sum((item->>'qty')::integer)
      from public.orders o
      cross join lateral jsonb_array_elements(coalesce(o.items, '[]'::jsonb)) item
      join public.products pr on pr.id = item->>'id'
      where coalesce(pr.supplier_id, 'own') = 'own'
        and o.status in ('delivered', 'completed')
        and coalesce(o.refund_status, '') <> 'approved'
    ), 0),
    'cost_of_goods_sold', coalesce((
      select sum(coalesce(nullif(item->>'purchasePrice', '')::numeric, pr.purchase_price, 0)
                 * (item->>'qty')::numeric)
      from public.orders o
      cross join lateral jsonb_array_elements(coalesce(o.items, '[]'::jsonb)) item
      join public.products pr on pr.id = item->>'id'
      where coalesce(pr.supplier_id, 'own') = 'own'
        and o.status in ('delivered', 'completed')
        and coalesce(o.refund_status, '') <> 'approved'
    ), 0),
    'purchases', coalesce((
      select jsonb_agg(to_jsonb(x) order by x.created_at desc)
      from (
        select p.id, p.product_id, pr.title as product_title, p.quantity, p.unit_cost,
               p.total_cost, p.vendor_name, p.invoice_ref, p.note, p.created_at
        from public.own_inventory_purchases p
        join public.products pr on pr.id = p.product_id
        where coalesce(pr.supplier_id, 'own') = 'own'
        order by p.created_at desc limit 100
      ) x
    ), '[]'::jsonb),
    'adjustments', coalesce((
      select jsonb_agg(to_jsonb(x) order by x.created_at desc)
      from (
        select a.id, a.product_id, pr.title as product_title, a.quantity_delta,
               a.unit_cost_snapshot, a.stock_before, a.stock_after, a.reason, a.created_at
        from public.own_inventory_adjustments a
        join public.products pr on pr.id = a.product_id
        where coalesce(pr.supplier_id, 'own') = 'own'
        order by a.created_at desc limit 100
      ) x
    ), '[]'::jsonb)
  );

  v_result := v_result || jsonb_build_object(
    'gross_profit',
      coalesce((v_result->>'sales_total')::numeric, 0)
      - coalesce((v_result->>'cost_of_goods_sold')::numeric, 0)
  );

  return v_result;
end;
$$;

revoke all on function public.admin_record_own_product_purchase(text, integer, numeric, text, text, text) from public;
revoke all on function public.admin_adjust_own_product_stock(text, integer, text) from public;
revoke all on function public.admin_get_own_inventory_summary() from public;
grant execute on function public.admin_record_own_product_purchase(text, integer, numeric, text, text, text) to authenticated;
grant execute on function public.admin_adjust_own_product_stock(text, integer, text) to authenticated;
grant execute on function public.admin_get_own_inventory_summary() to authenticated;
