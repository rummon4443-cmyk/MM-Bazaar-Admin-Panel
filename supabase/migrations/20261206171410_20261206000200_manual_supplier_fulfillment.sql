-- Keep supplier order identifiers and internal notes out of customer-readable orders rows.
create table if not exists public.order_supplier_fulfillment (
  order_id text primary key references public.orders(id) on delete cascade,
  supplier_order_id text not null default '',
  supplier_order_status text not null default 'not_ordered'
    check (supplier_order_status in ('not_ordered','ordered','processing','shipped','delivered','cancelled','returned')),
  supplier_courier text not null default '',
  supplier_tracking_id text not null default '',
  supplier_order_note text not null default '',
  updated_at timestamptz not null default now()
);

alter table public.order_supplier_fulfillment enable row level security;
revoke all on public.order_supplier_fulfillment from anon, authenticated;
-- No direct table policies: all access is through the permission-checked RPCs below.

create or replace function public.admin_get_supplier_fulfillment(p_order_id text)
returns jsonb
language plpgsql
stable
security definer
set search_path = public, private, pg_temp
as $$
declare v_result jsonb;
begin
  if not private.can_manage_orders() then raise exception 'অনুমতি নেই'; end if;
  if not exists (select 1 from public.orders where id = p_order_id) then
    raise exception 'অর্ডার পাওয়া যায়নি';
  end if;
  select jsonb_build_object(
    'supplier_order_id', coalesce(f.supplier_order_id, ''),
    'supplier_order_status', coalesce(f.supplier_order_status, 'not_ordered'),
    'supplier_courier', coalesce(f.supplier_courier, ''),
    'supplier_tracking_id', coalesce(f.supplier_tracking_id, ''),
    'supplier_order_note', coalesce(f.supplier_order_note, ''),
    'supplier_order_updated_at', f.updated_at
  ) into v_result
  from (select 1) seed
  left join public.order_supplier_fulfillment f on f.order_id = p_order_id;
  return v_result;
end;
$$;

create or replace function public.admin_save_supplier_fulfillment(
  p_order_id text,
  p_supplier_order_id text,
  p_supplier_order_status text,
  p_supplier_courier text default '',
  p_supplier_tracking_id text default '',
  p_supplier_order_note text default ''
)
returns void
language plpgsql
security definer
set search_path = public, private, pg_temp
as $$
declare v_status text;
begin
  if not private.can_manage_orders() then raise exception 'অনুমতি নেই'; end if;
  if not exists (select 1 from public.orders where id = p_order_id) then
    raise exception 'অর্ডার পাওয়া যায়নি';
  end if;
  v_status := lower(coalesce(p_supplier_order_status, 'not_ordered'));
  if v_status not in ('not_ordered','ordered','processing','shipped','delivered','cancelled','returned') then
    raise exception 'অবৈধ সাপ্লায়ার স্ট্যাটাস';
  end if;
  if v_status <> 'not_ordered' and nullif(trim(coalesce(p_supplier_order_id,'')), '') is null then
    raise exception 'সাপ্লায়ার অর্ডার ID প্রয়োজন';
  end if;
  insert into public.order_supplier_fulfillment (
    order_id, supplier_order_id, supplier_order_status, supplier_courier,
    supplier_tracking_id, supplier_order_note, updated_at
  ) values (
    p_order_id, left(coalesce(p_supplier_order_id,''), 200), v_status,
    left(coalesce(p_supplier_courier,''), 100),
    left(coalesce(p_supplier_tracking_id,''), 200),
    left(coalesce(p_supplier_order_note,''), 2000), now()
  )
  on conflict (order_id) do update set
    supplier_order_id = excluded.supplier_order_id,
    supplier_order_status = excluded.supplier_order_status,
    supplier_courier = excluded.supplier_courier,
    supplier_tracking_id = excluded.supplier_tracking_id,
    supplier_order_note = excluded.supplier_order_note,
    updated_at = now();
end;
$$;

revoke all on function public.admin_get_supplier_fulfillment(text) from public;
revoke all on function public.admin_save_supplier_fulfillment(text,text,text,text,text,text) from public;
grant execute on function public.admin_get_supplier_fulfillment(text) to authenticated;
grant execute on function public.admin_save_supplier_fulfillment(text,text,text,text,text,text) to authenticated;
