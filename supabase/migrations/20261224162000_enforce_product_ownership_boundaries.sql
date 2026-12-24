-- Enforce ownership at the database boundary, not only in Android repositories.
-- Own products can never be written into the supplier catalog and vice versa.
do $$
begin
  if not exists (
    select 1 from pg_constraint
    where conrelid = 'public.own_products'::regclass
      and conname = 'own_products_owner_check'
  ) then
    alter table public.own_products
      add constraint own_products_owner_check
      check (coalesce(nullif(supplier_id, ''), 'own') = 'own') not valid;
  end if;

  if not exists (
    select 1 from pg_constraint
    where conrelid = 'public.supplier_products'::regclass
      and conname = 'supplier_products_owner_check'
  ) then
    alter table public.supplier_products
      add constraint supplier_products_owner_check
      check (supplier_id is not null and supplier_id <> '' and supplier_id <> 'own') not valid;
  end if;
end
$$;

alter table public.own_products validate constraint own_products_owner_check;
alter table public.supplier_products validate constraint supplier_products_owner_check;

-- Keep the old products table as a compatibility shadow only for supplier rows.
-- If a legacy writer changes a supplier row into an own row, remove the supplier
-- copy rather than leaving a stale duplicate in supplier_products.
create or replace function public.sync_legacy_supplier_product()
returns trigger
language plpgsql
security definer
set search_path = public, pg_temp
as $$
begin
  -- Writes mirrored to the opposite table must not recurse.
  if pg_trigger_depth() > 1 then
    return coalesce(new, old);
  end if;

  if tg_table_name = 'products' then
    if tg_op = 'DELETE' then
      if coalesce(nullif(old.supplier_id, ''), 'own') <> 'own' then
        delete from public.supplier_products where id = old.id;
      end if;
      return old;
    end if;

    if coalesce(nullif(new.supplier_id, ''), 'own') = 'own' then
      delete from public.supplier_products where id = new.id;
      return new;
    end if;

    insert into public.supplier_products select new.*
    on conflict (id) do update set
      title=excluded.title, price=excluded.price, old_price=excluded.old_price,
      purchase_price=excluded.purchase_price, brand=excluded.brand,
      description=excluded.description, category_id=excluded.category_id,
      supplier_id=excluded.supplier_id, supplier_product_id=excluded.supplier_product_id,
      stock=excluded.stock, image_url=excluded.image_url, image_gallery=excluded.image_gallery,
      sizes=excluded.sizes, colors=excluded.colors, variant_stock=excluded.variant_stock,
      is_flash_sale=excluded.is_flash_sale, flash_ends_at=excluded.flash_ends_at,
      avg_rating=excluded.avg_rating, review_count=excluded.review_count,
      is_active=excluded.is_active, created_at=excluded.created_at,
      category_locked=excluded.category_locked, category_confidence=excluded.category_confidence,
      category_match_type=excluded.category_match_type,
      category_review_status=excluded.category_review_status,
      supplier_category_raw=excluded.supplier_category_raw,
      category_image_label=excluded.category_image_label,
      category_image_confidence=excluded.category_image_confidence,
      category_text_label=excluded.category_text_label,
      category_ai_model=excluded.category_ai_model, category_ai_notes=excluded.category_ai_notes,
      category_ai_checked_at=excluded.category_ai_checked_at,
      category_ai_status=excluded.category_ai_status,
      category_previous_id=excluded.category_previous_id,
      search_keywords=excluded.search_keywords, search_vector=excluded.search_vector;
    return new;
  end if;

  if tg_table_name = 'supplier_products' then
    if tg_op = 'DELETE' then
      delete from public.products where id = old.id;
      return old;
    end if;

    insert into public.products select new.*
    on conflict (id) do update set
      title=excluded.title, price=excluded.price, old_price=excluded.old_price,
      purchase_price=excluded.purchase_price, brand=excluded.brand,
      description=excluded.description, category_id=excluded.category_id,
      supplier_id=excluded.supplier_id, supplier_product_id=excluded.supplier_product_id,
      stock=excluded.stock, image_url=excluded.image_url, image_gallery=excluded.image_gallery,
      sizes=excluded.sizes, colors=excluded.colors, variant_stock=excluded.variant_stock,
      is_flash_sale=excluded.is_flash_sale, flash_ends_at=excluded.flash_ends_at,
      avg_rating=excluded.avg_rating, review_count=excluded.review_count,
      is_active=excluded.is_active, created_at=excluded.created_at,
      category_locked=excluded.category_locked, category_confidence=excluded.category_confidence,
      category_match_type=excluded.category_match_type,
      category_review_status=excluded.category_review_status,
      supplier_category_raw=excluded.supplier_category_raw,
      category_image_label=excluded.category_image_label,
      category_image_confidence=excluded.category_image_confidence,
      category_text_label=excluded.category_text_label,
      category_ai_model=excluded.category_ai_model, category_ai_notes=excluded.category_ai_notes,
      category_ai_checked_at=excluded.category_ai_checked_at,
      category_ai_status=excluded.category_ai_status,
      category_previous_id=excluded.category_previous_id,
      search_keywords=excluded.search_keywords, search_vector=excluded.search_vector;
    return new;
  end if;

  return coalesce(new, old);
end;
$$;
