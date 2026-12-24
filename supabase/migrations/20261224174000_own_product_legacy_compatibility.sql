-- Keep own_products and supplier_products as independent write stores.
-- Mirror both into the legacy products table so checkout, storefront reads,
-- category workflows and existing integrations continue to see both catalogs.
-- Legacy writes are routed back to the correct owner table.

create or replace function private.upsert_product_compat_row(
  target_table regclass,
  row_data jsonb
)
returns void
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare
  target_schema text;
  target_name text;
  assignments text;
begin
  if target_table not in (
    'public.products'::regclass,
    'public.own_products'::regclass,
    'public.supplier_products'::regclass
  ) then
    raise exception 'Unsupported product compatibility target: %', target_table;
  end if;

  select n.nspname, c.relname
    into target_schema, target_name
  from pg_class c
  join pg_namespace n on n.oid = c.relnamespace
  where c.oid = target_table;

  select string_agg(
    format('%1$I = EXCLUDED.%1$I', column_name),
    ', ' order by ordinal_position
  )
    into assignments
  from information_schema.columns
  where table_schema = target_schema
    and table_name = target_name
    and column_name <> 'id';

  execute format(
    'insert into %s select (jsonb_populate_record(null::%s, $1)).* ' ||
    'on conflict (id) do update set %s',
    target_table,
    target_table,
    assignments
  ) using row_data;
end;
$$;

create or replace function public.sync_legacy_supplier_product()
returns trigger
language plpgsql
security definer
set search_path = public, private, pg_temp
as $$
declare
  is_own boolean;
begin
  -- Writes caused by a mirror operation must not recurse.
  if pg_trigger_depth() > 1 then
    return coalesce(new, old);
  end if;

  if tg_op = 'DELETE' then
    if tg_table_name = 'products' then
      delete from public.own_products where id = old.id;
      delete from public.supplier_products where id = old.id;
    elsif tg_table_name = 'own_products' then
      delete from public.products where id = old.id;
    elsif tg_table_name = 'supplier_products' then
      delete from public.own_products where id = old.id;
      delete from public.products where id = old.id;
    end if;
    return old;
  end if;

  if tg_table_name = 'products' then
    is_own := coalesce(nullif(new.supplier_id, ''), 'own') = 'own';
    if is_own then
      delete from public.supplier_products where id = new.id;
      perform private.upsert_product_compat_row(
        'public.own_products'::regclass,
        to_jsonb(new)
      );
    else
      delete from public.own_products where id = new.id;
      perform private.upsert_product_compat_row(
        'public.supplier_products'::regclass,
        to_jsonb(new)
      );
    end if;
    return new;
  end if;

  if tg_table_name = 'own_products' then
    delete from public.supplier_products where id = new.id;
    perform private.upsert_product_compat_row(
      'public.products'::regclass,
      to_jsonb(new)
    );
    return new;
  end if;

  if tg_table_name = 'supplier_products' then
    delete from public.own_products where id = new.id;
    perform private.upsert_product_compat_row(
      'public.products'::regclass,
      to_jsonb(new)
    );
    return new;
  end if;

  return coalesce(new, old);
end;
$$;

drop trigger if exists trg_sync_legacy_supplier_product on public.products;
create trigger trg_sync_legacy_supplier_product
after insert or update or delete on public.products
for each row execute function public.sync_legacy_supplier_product();

drop trigger if exists trg_sync_own_product_compat on public.own_products;
create trigger trg_sync_own_product_compat
after insert or update or delete on public.own_products
for each row execute function public.sync_legacy_supplier_product();

drop trigger if exists trg_sync_supplier_product_compat on public.supplier_products;
create trigger trg_sync_supplier_product_compat
after insert or update or delete on public.supplier_products
for each row execute function public.sync_legacy_supplier_product();

-- Keep each independent store's search vector current as well as the legacy
-- compatibility table's existing search vector.
drop trigger if exists trg_own_products_search_vector on public.own_products;
create trigger trg_own_products_search_vector
before insert or update of title, brand, description, category_id, search_keywords,
  supplier_product_id, supplier_category_raw, category_image_label,
  category_text_label, sizes, colors
on public.own_products
for each row execute function public.mmb_refresh_product_search_vector();

drop trigger if exists trg_supplier_products_search_vector on public.supplier_products;
create trigger trg_supplier_products_search_vector
before insert or update of title, brand, description, category_id, search_keywords,
  supplier_product_id, supplier_category_raw, category_image_label,
  category_text_label, sizes, colors
on public.supplier_products
for each row execute function public.mmb_refresh_product_search_vector();

-- This function is a trigger implementation, not a public RPC endpoint.
revoke all on function public.sync_legacy_supplier_product() from public, anon, authenticated;
revoke all on function private.upsert_product_compat_row(regclass, jsonb) from public, anon, authenticated;

comment on function public.sync_legacy_supplier_product() is
  'Internal trigger: routes legacy product writes to the matching owner store and mirrors both owner stores to the legacy compatibility table.';
comment on table public.products is
  'Temporary compatibility shadow for own_products and supplier_products; owner-specific stores are authoritative.';
