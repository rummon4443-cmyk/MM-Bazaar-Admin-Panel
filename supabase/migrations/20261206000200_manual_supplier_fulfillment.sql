-- Manual supplier fulfillment metadata. Kept separate from customer courier/status fields.
alter table public.orders
  add column if not exists supplier_order_id text not null default '',
  add column if not exists supplier_order_status text not null default 'not_ordered',
  add column if not exists supplier_courier text not null default '',
  add column if not exists supplier_tracking_id text not null default '',
  add column if not exists supplier_order_note text not null default '',
  add column if not exists supplier_order_updated_at timestamptz;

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
  select jsonb_build_object(
    'supplier_order_id', coalesce(o.supplier_order_id, ''),
    'supplier_order_status', coalesce(o.supplier_order_status, 'not_ordered'),
    'supplier_courier', coalesce(o.supplier_courier, ''),
    'supplier_tracking_id', coalesce(o.supplier_tracking_id, ''),
    'supplier_order_note', coalesce(o.supplier_order_note, ''),
    'supplier_order_updated_at', o.supplier_order_updated_at
  ) into v_result
  from public.orders o where o.id = p_order_id;
  if v_result is null then raise exception 'অর্ডার পাওয়া যায়নি'; end if;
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
  v_status := lower(coalesce(p_supplier_order_status, 'not_ordered'));
  if v_status not in ('not_ordered','ordered','processing','shipped','delivered','cancelled','returned') then
    raise exception 'অবৈধ সাপ্লায়ার স্ট্যাটাস';
  end if;
  if v_status <> 'not_ordered' and nullif(trim(coalesce(p_supplier_order_id,'')), '') is null then
    raise exception 'সাপ্লায়ার অর্ডার ID প্রয়োজন';
  end if;
  update public.orders set
    supplier_order_id = left(coalesce(p_supplier_order_id,''), 200),
    supplier_order_status = v_status,
    supplier_courier = left(coalesce(p_supplier_courier,''), 100),
    supplier_tracking_id = left(coalesce(p_supplier_tracking_id,''), 200),
    supplier_order_note = left(coalesce(p_supplier_order_note,''), 2000),
    supplier_order_updated_at = now()
  where id = p_order_id;
  if not found then raise exception 'অর্ডার পাওয়া যায়নি'; end if;
end;
$$;

revoke all on function public.admin_get_supplier_fulfillment(text) from public;
revoke all on function public.admin_save_supplier_fulfillment(text,text,text,text,text,text) from public;
grant execute on function public.admin_get_supplier_fulfillment(text) to authenticated;
grant execute on function public.admin_save_supplier_fulfillment(text,text,text,text,text,text) to authenticated;
