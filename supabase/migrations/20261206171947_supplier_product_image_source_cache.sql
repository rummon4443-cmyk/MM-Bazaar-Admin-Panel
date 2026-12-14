-- Keep the last supplier image URL in an internal table so routine product
-- syncs do not download and mirror every unchanged image on every run.
-- Customer-facing roles have no table privileges; Edge Functions use service_role.

create table if not exists public.supplier_product_image_sources (
  supplier_id text not null references public.suppliers(id) on delete cascade,
  supplier_product_id text not null,
  source_url text not null,
  updated_at timestamptz not null default now(),
  primary key (supplier_id, supplier_product_id)
);

alter table public.supplier_product_image_sources enable row level security;
revoke all on public.supplier_product_image_sources from public, anon, authenticated;
grant all on public.supplier_product_image_sources to service_role;

comment on table public.supplier_product_image_sources is
  'Private operational mapping of supplier product image source URLs; never expose to customer clients.';
