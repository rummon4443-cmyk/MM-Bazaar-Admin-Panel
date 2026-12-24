-- Separate own and supplier catalog read endpoints while preserving the canonical products
-- table used by checkout, historical orders, stock, and accounting.
create or replace function public.admin_get_own_products()
returns setof public.products
language plpgsql
stable
security definer
set search_path = public, private, pg_temp
as $$
begin
  if not private.can_manage_products() then
    raise exception 'অনুমতি নেই';
  end if;
  return query
    select p.*
    from public.products p
    where coalesce(nullif(p.supplier_id, ''), 'own') = 'own'
    order by p.created_at desc;
end;
$$;

create or replace function public.admin_get_supplier_products()
returns setof public.products
language plpgsql
stable
security definer
set search_path = public, private, pg_temp
as $$
begin
  if not private.can_manage_products() then
    raise exception 'অনুমতি নেই';
  end if;
  return query
    select p.*
    from public.products p
    where coalesce(nullif(p.supplier_id, ''), 'own') <> 'own'
    order by p.created_at desc;
end;
$$;

revoke all on function public.admin_get_own_products() from public;
revoke all on function public.admin_get_supplier_products() from public;
grant execute on function public.admin_get_own_products() to authenticated;
grant execute on function public.admin_get_supplier_products() to authenticated;

comment on function public.admin_get_own_products() is
  'Own-catalog-only read endpoint. Keeps canonical product ids compatible with order history and own inventory ledgers.';
comment on function public.admin_get_supplier_products() is
  'Supplier-catalog-only read endpoint. Keeps canonical product ids compatible with supplier fulfillment and settlement.';
