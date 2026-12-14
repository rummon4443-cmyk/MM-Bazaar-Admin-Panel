-- Supplier settlement ledger. Starts empty; legacy supplier totals/history are intentionally untouched.
create table if not exists public.supplier_cod_settlements (
  id uuid primary key default gen_random_uuid(),
  supplier_id text not null references public.suppliers(id) on delete restrict,
  order_id text not null references public.orders(id) on delete restrict,
  supplier_order_ref text not null default '',
  collected_amount numeric(12,2) not null check (collected_amount >= 0),
  product_cost numeric(12,2) not null check (product_cost >= 0),
  delivery_cost numeric(12,2) not null check (delivery_cost >= 0),
  other_deductions numeric(12,2) not null default 0 check (other_deductions >= 0),
  note text not null default '',
  created_by uuid references auth.users(id),
  created_at timestamptz not null default now(),
  unique (supplier_id, order_id, supplier_order_ref)
);
create table if not exists public.supplier_remittances (
  id uuid primary key default gen_random_uuid(),
  supplier_id text not null references public.suppliers(id) on delete restrict,
  amount numeric(12,2) not null check (amount > 0),
  method text not null check (method in ('bkash','nagad','cash')),
  transaction_ref text not null default '',
  note text not null default '',
  created_by uuid references auth.users(id),
  created_at timestamptz not null default now()
);
create table if not exists public.supplier_settlement_adjustments (
  id uuid primary key default gen_random_uuid(),
  supplier_id text not null references public.suppliers(id) on delete restrict,
  order_id text references public.orders(id) on delete restrict,
  delta_amount numeric(12,2) not null check (delta_amount <> 0),
  reason text not null,
  created_by uuid references auth.users(id),
  created_at timestamptz not null default now()
);
alter table public.supplier_settlement_adjustments enable row level security;
revoke all on public.supplier_settlement_adjustments from anon, authenticated;

alter table public.supplier_cod_settlements enable row level security;
alter table public.supplier_remittances enable row level security;
revoke all on public.supplier_cod_settlements, public.supplier_remittances from anon, authenticated;

create or replace function public.admin_get_supplier_settlement(p_supplier_id text)
returns jsonb language plpgsql stable security definer
set search_path = public, private, pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_orders() then raise exception 'অনুমতি নেই'; end if;
  if not exists (select 1 from public.suppliers where id = p_supplier_id) then raise exception 'সাপ্লায়ার পাওয়া যায়নি'; end if;
  select jsonb_build_object(
    'collected_total', coalesce((select sum(collected_amount) from public.supplier_cod_settlements where supplier_id=p_supplier_id),0),
    'product_cost_total', coalesce((select sum(product_cost) from public.supplier_cod_settlements where supplier_id=p_supplier_id),0),
    'delivery_cost_total', coalesce((select sum(delivery_cost) from public.supplier_cod_settlements where supplier_id=p_supplier_id),0),
    'other_deductions_total', coalesce((select sum(other_deductions) from public.supplier_cod_settlements where supplier_id=p_supplier_id),0),
    'remitted_total', coalesce((select sum(amount) from public.supplier_remittances where supplier_id=p_supplier_id),0),
    'adjustments_total', coalesce((select sum(delta_amount) from public.supplier_settlement_adjustments where supplier_id=p_supplier_id),0),
    'outstanding', coalesce((select sum(collected_amount-product_cost-delivery_cost-other_deductions) from public.supplier_cod_settlements where supplier_id=p_supplier_id),0)
      + coalesce((select sum(delta_amount) from public.supplier_settlement_adjustments where supplier_id=p_supplier_id),0)
      - coalesce((select sum(amount) from public.supplier_remittances where supplier_id=p_supplier_id),0),
    'settlements', coalesce((select jsonb_agg(to_jsonb(x) order by x.created_at desc) from (
      select id, order_id, supplier_order_ref, collected_amount, product_cost, delivery_cost, other_deductions, note, created_at
      from public.supplier_cod_settlements where supplier_id=p_supplier_id order by created_at desc limit 50
    ) x),'[]'::jsonb),
    'remittances', coalesce((select jsonb_agg(to_jsonb(x) order by x.created_at desc) from (
      select id, amount, method, transaction_ref, note, created_at
      from public.supplier_remittances where supplier_id=p_supplier_id order by created_at desc limit 50
    ) x),'[]'::jsonb)
  ) into v_result;
  return v_result;
end; $$;

create or replace function public.admin_record_supplier_cod(
  p_supplier_id text, p_order_id text, p_supplier_order_ref text,
  p_collected_amount numeric, p_product_cost numeric, p_delivery_cost numeric,
  p_other_deductions numeric default 0, p_note text default ''
) returns uuid language plpgsql security definer
set search_path = public, private, pg_temp
as $$
declare v_id uuid;
begin
  if not private.can_manage_orders() then raise exception 'অনুমতি নেই'; end if;
  if p_collected_amount < 0 or p_product_cost < 0 or p_delivery_cost < 0 or coalesce(p_other_deductions,0) < 0 then raise exception 'অবৈধ টাকার পরিমাণ'; end if;
  if p_collected_amount - p_product_cost - p_delivery_cost - coalesce(p_other_deductions,0) < 0 then raise exception 'সাপ্লায়ারের কাটা খরচ সংগ্রহ করা টাকার বেশি হতে পারে না'; end if;
  if not exists (select 1 from public.orders where id=p_order_id) then raise exception 'অর্ডার পাওয়া যায়নি'; end if;
  perform 1 from public.suppliers where id=p_supplier_id for update;
  if not found then raise exception 'সাপ্লায়ার পাওয়া যায়নি'; end if;
  if not exists (
    select 1 from public.order_supplier_fulfillment f
    where f.order_id=p_order_id and f.supplier_order_status='delivered'
  ) then
    raise exception 'সাপ্লায়ারের ডেলিভারি সম্পন্ন নিশ্চিত না করে COD হিসাব যোগ করা যাবে না';
  end if;
  insert into public.supplier_cod_settlements(supplier_id,order_id,supplier_order_ref,collected_amount,product_cost,delivery_cost,other_deductions,note,created_by)
  values(p_supplier_id,p_order_id,left(coalesce(p_supplier_order_ref,''),200),p_collected_amount,p_product_cost,p_delivery_cost,coalesce(p_other_deductions,0),left(coalesce(p_note,''),2000),auth.uid())
  returning id into v_id;
  return v_id;
exception when unique_violation then raise exception 'এই অর্ডারের এই সাপ্লায়ারের COD হিসাব আগে থেকেই আছে'; end; $$;

create or replace function public.admin_record_supplier_remittance(
  p_supplier_id text, p_amount numeric, p_method text, p_transaction_ref text default '', p_note text default ''
) returns uuid language plpgsql security definer
set search_path = public, private, pg_temp
as $$
declare v_due numeric(12,2); v_id uuid;
begin
  if not private.can_manage_orders() then raise exception 'অনুমতি নেই'; end if;
  if p_amount <= 0 or p_method not in ('bkash','nagad','cash') then raise exception 'পেমেন্টের তথ্য সঠিক নয়'; end if;
  perform 1 from public.suppliers where id=p_supplier_id for update;
  if not found then raise exception 'সাপ্লায়ার পাওয়া যায়নি'; end if;
  select coalesce(sum(collected_amount-product_cost-delivery_cost-other_deductions),0)
    + coalesce((select sum(delta_amount) from public.supplier_settlement_adjustments where supplier_id=p_supplier_id),0)
    - coalesce((select sum(amount) from public.supplier_remittances where supplier_id=p_supplier_id),0)
  into v_due from public.supplier_cod_settlements where supplier_id=p_supplier_id;
  if p_amount > v_due then raise exception 'জমা পাওনা ৳% এর বেশি গ্রহণ করা যাবে না', round(v_due,2); end if;
  insert into public.supplier_remittances(supplier_id,amount,method,transaction_ref,note,created_by)
  values(p_supplier_id,p_amount,p_method,left(coalesce(p_transaction_ref,''),200),left(coalesce(p_note,''),2000),auth.uid())
  returning id into v_id;
  return v_id;
end; $$;


create or replace function public.admin_record_supplier_adjustment(
  p_supplier_id text, p_delta_amount numeric, p_order_id text default null, p_reason text default ''
) returns uuid language plpgsql security definer
set search_path = public, private, pg_temp
as $$
declare v_id uuid;
begin
  if not private.can_manage_orders() then raise exception 'অনুমতি নেই'; end if;
  if p_delta_amount = 0 or nullif(trim(coalesce(p_reason,'')), '') is null then raise exception 'সমন্বয়ের পরিমাণ ও কারণ দিন'; end if;
  perform 1 from public.suppliers where id=p_supplier_id for update;
  if not found then raise exception 'সাপ্লায়ার পাওয়া যায়নি'; end if;
  if p_order_id is not null and not exists (select 1 from public.orders where id=p_order_id) then raise exception 'অর্ডার পাওয়া যায়নি'; end if;
  insert into public.supplier_settlement_adjustments(supplier_id,order_id,delta_amount,reason,created_by)
  values(p_supplier_id,p_order_id,p_delta_amount,left(trim(p_reason),2000),auth.uid())
  returning id into v_id;
  return v_id;
end; $$;

revoke all on function public.admin_record_supplier_adjustment(text,numeric,text,text) from public;
grant execute on function public.admin_record_supplier_adjustment(text,numeric,text,text) to authenticated;

revoke all on function public.admin_get_supplier_settlement(text) from public;
revoke all on function public.admin_record_supplier_cod(text,text,text,numeric,numeric,numeric,numeric,text) from public;
revoke all on function public.admin_record_supplier_remittance(text,numeric,text,text,text) from public;
grant execute on function public.admin_get_supplier_settlement(text) to authenticated;
grant execute on function public.admin_record_supplier_cod(text,text,text,numeric,numeric,numeric,numeric,text) to authenticated;
grant execute on function public.admin_record_supplier_remittance(text,numeric,text,text,text) to authenticated;
