-- Recalculate existing supplier-linked product prices as soon as the admin
-- saves a new supplier profit percentage. New syncs use the same formula.
-- Customer apps continue reading the canonical products.price field.

create or replace function private.reprice_supplier_products()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog, public
as $$
begin
  if new.id = 'fw2EDBdANABh1eilCTXd' then
    update public.products
       set price = ceil(
         purchase_price * (
           1 + greatest(coalesce(new.profit_percent, 0), 0)::numeric / 100
         )
       )
     where supplier_id = new.id
       and purchase_price is not null
       and purchase_price > 0;
  end if;

  return new;
end;
$$;

revoke all on function private.reprice_supplier_products() from public;
revoke all on function private.reprice_supplier_products() from anon;
revoke all on function private.reprice_supplier_products() from authenticated;

drop trigger if exists trg_reprice_supplier_products on public.suppliers;

create trigger trg_reprice_supplier_products
after update of profit_percent on public.suppliers
for each row
execute function private.reprice_supplier_products();

comment on function private.reprice_supplier_products() is
  'Recalculates supplier-linked catalog sale prices when the saved supplier profit percentage changes.';

-- Bring the existing supplier catalog onto the same saved-margin formula
-- when this migration is applied. This is intentionally limited to ResellHat.
update public.products as product
   set price = ceil(
     product.purchase_price * (
       1 + greatest(coalesce(supplier.profit_percent, 0), 0)::numeric / 100
     )
   )
  from public.suppliers as supplier
 where supplier.id = 'fw2EDBdANABh1eilCTXd'
   and product.supplier_id = supplier.id
   and product.purchase_price is not null
   and product.purchase_price > 0;
