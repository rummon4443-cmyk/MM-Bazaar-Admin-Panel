-- Make the dedicated supplier table the write source while keeping a temporary
-- bidirectional compatibility shadow for legacy integrations.
create or replace function public.sync_legacy_supplier_product()
returns trigger
language plpgsql
security definer
set search_path = public, pg_temp
as $$
begin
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
    if coalesce(nullif(new.supplier_id, ''), 'own') <> 'own' then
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
    end if;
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

drop trigger if exists trg_sync_legacy_supplier_product on public.products;
create trigger trg_sync_legacy_supplier_product after insert or update or delete on public.products
for each row execute function public.sync_legacy_supplier_product();

drop trigger if exists trg_sync_supplier_product_compat on public.supplier_products;
create trigger trg_sync_supplier_product_compat after insert or update or delete on public.supplier_products
for each row execute function public.sync_legacy_supplier_product();

comment on table public.supplier_products is
  'Dedicated supplier-catalog write store; products is a temporary compatibility shadow.';
