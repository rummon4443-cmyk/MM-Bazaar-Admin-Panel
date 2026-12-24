-- Physical product ownership split. Legacy products remains a compatibility surface
-- for existing checkout/order integrations while supplier records are mirrored.
create table if not exists public.own_products (like public.products including all);
create table if not exists public.supplier_products (like public.products including all);
alter table public.own_products enable row level security;
alter table public.supplier_products enable row level security;

drop policy if exists own_products_admin_all on public.own_products;
create policy own_products_admin_all on public.own_products for all to authenticated using (private.can_manage_products()) with check (private.can_manage_products());
drop policy if exists supplier_products_admin_all on public.supplier_products;
create policy supplier_products_admin_all on public.supplier_products for all to authenticated using (private.can_manage_products()) with check (private.can_manage_products());
drop policy if exists supplier_products_public_read on public.supplier_products;
create policy supplier_products_public_read on public.supplier_products for select to anon,authenticated using (coalesce(nullif(supplier_id,''),'own') <> 'own' and is_active=true);

insert into public.supplier_products select * from public.products
where coalesce(nullif(supplier_id,''),'own') <> 'own'
on conflict (id) do update set
 title=excluded.title,price=excluded.price,old_price=excluded.old_price,purchase_price=excluded.purchase_price,
 brand=excluded.brand,description=excluded.description,category_id=excluded.category_id,supplier_id=excluded.supplier_id,
 supplier_product_id=excluded.supplier_product_id,stock=excluded.stock,image_url=excluded.image_url,
 image_gallery=excluded.image_gallery,sizes=excluded.sizes,colors=excluded.colors,variant_stock=excluded.variant_stock,
 is_flash_sale=excluded.is_flash_sale,flash_ends_at=excluded.flash_ends_at,avg_rating=excluded.avg_rating,
 review_count=excluded.review_count,is_active=excluded.is_active,created_at=excluded.created_at,
 category_locked=excluded.category_locked,category_confidence=excluded.category_confidence,
 category_match_type=excluded.category_match_type,category_review_status=excluded.category_review_status,
 supplier_category_raw=excluded.supplier_category_raw,category_image_label=excluded.category_image_label,
 category_image_confidence=excluded.category_image_confidence,category_text_label=excluded.category_text_label,
 category_ai_model=excluded.category_ai_model,category_ai_notes=excluded.category_ai_notes,
 category_ai_checked_at=excluded.category_ai_checked_at,category_ai_status=excluded.category_ai_status,
 category_previous_id=excluded.category_previous_id,search_keywords=excluded.search_keywords,search_vector=excluded.search_vector;

create or replace function public.sync_legacy_supplier_product()
returns trigger language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if pg_trigger_depth() > 1 then return coalesce(new,old); end if;
 if tg_op='DELETE' then
   if coalesce(nullif(old.supplier_id,''),'own') <> 'own' then delete from public.supplier_products where id=old.id; end if;
   return old;
 end if;
 if coalesce(nullif(new.supplier_id,''),'own') <> 'own' then
   insert into public.supplier_products select new.*
   on conflict (id) do update set
    title=excluded.title,price=excluded.price,old_price=excluded.old_price,purchase_price=excluded.purchase_price,
    brand=excluded.brand,description=excluded.description,category_id=excluded.category_id,supplier_id=excluded.supplier_id,
    supplier_product_id=excluded.supplier_product_id,stock=excluded.stock,image_url=excluded.image_url,
    image_gallery=excluded.image_gallery,sizes=excluded.sizes,colors=excluded.colors,variant_stock=excluded.variant_stock,
    is_flash_sale=excluded.is_flash_sale,flash_ends_at=excluded.flash_ends_at,avg_rating=excluded.avg_rating,
    review_count=excluded.review_count,is_active=excluded.is_active,created_at=excluded.created_at,
    category_locked=excluded.category_locked,category_confidence=excluded.category_confidence,
    category_match_type=excluded.category_match_type,category_review_status=excluded.category_review_status,
    supplier_category_raw=excluded.supplier_category_raw,category_image_label=excluded.category_image_label,
    category_image_confidence=excluded.category_image_confidence,category_text_label=excluded.category_text_label,
    category_ai_model=excluded.category_ai_model,category_ai_notes=excluded.category_ai_notes,
    category_ai_checked_at=excluded.category_ai_checked_at,category_ai_status=excluded.category_ai_status,
    category_previous_id=excluded.category_previous_id,search_keywords=excluded.search_keywords,search_vector=excluded.search_vector;
 end if;
 return new;
end $$;
drop trigger if exists trg_sync_legacy_supplier_product on public.products;
create trigger trg_sync_legacy_supplier_product after insert or update or delete on public.products
for each row execute function public.sync_legacy_supplier_product();

drop function if exists public.admin_get_own_products();
drop function if exists public.admin_get_supplier_products();
create function public.admin_get_own_products() returns setof public.own_products
language plpgsql stable security definer set search_path=public,private,pg_temp as $$
begin
 if not private.can_manage_products() then raise exception 'অনুমতি নেই'; end if;
 return query select p.* from public.own_products p order by p.created_at desc;
end $$;
create function public.admin_get_supplier_products() returns setof public.supplier_products
language plpgsql stable security definer set search_path=public,private,pg_temp as $$
begin
 if not private.can_manage_products() then raise exception 'অনুমতি নেই'; end if;
 return query select p.* from public.supplier_products p order by p.created_at desc;
end $$;
revoke all on public.own_products,public.supplier_products from public,anon;
grant select,insert,update,delete on public.own_products,public.supplier_products to authenticated;
revoke all on function public.admin_get_own_products() from public;
revoke all on function public.admin_get_supplier_products() from public;
grant execute on function public.admin_get_own_products() to authenticated;
grant execute on function public.admin_get_supplier_products() to authenticated;
comment on table public.own_products is 'Dedicated own-catalog storage, independent from supplier_products.';
comment on table public.supplier_products is 'Dedicated supplier-catalog storage; legacy products rows mirror into this table during compatibility migration.';
