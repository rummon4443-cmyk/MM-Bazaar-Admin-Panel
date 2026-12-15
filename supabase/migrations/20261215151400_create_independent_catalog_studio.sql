create table public.catalog_studio_catalogs (
 id uuid primary key default gen_random_uuid(), owner_id text not null default auth.uid()::text,
 title text not null check(char_length(title) between 1 and 120), description text not null default '',
 mode text not null default 'marketing' check(mode in ('marketing','business')),
 template text not null default 'premium_gold' check(template in ('premium_gold','modern_minimal','fashion_collection','wholesale','simple_list')),
 status text not null default 'draft' check(status in ('draft','published','archived')), public_slug text unique,
 show_prices boolean not null default true, show_stock boolean not null default false, show_sku boolean not null default false,
 show_descriptions boolean not null default true, show_whatsapp boolean not null default true,
 whatsapp_phone text not null default '', contact_name text not null default '', contact_phone text not null default '',
 contact_website text not null default '', expires_at timestamptz, created_at timestamptz not null default now(),
 updated_at timestamptz not null default now(),
 constraint catalog_studio_published_slug check(status <> 'published' or mode <> 'marketing' or public_slug is not null)
);
create table public.catalog_studio_items (
 id uuid primary key default gen_random_uuid(), catalog_id uuid not null references public.catalog_studio_catalogs(id) on delete cascade,
 product_id text not null, sort_order integer not null default 0, product_snapshot jsonb not null default '{}'::jsonb,
 created_at timestamptz not null default now(), unique(catalog_id,product_id)
);
create table public.catalog_studio_business_items (
 id uuid primary key default gen_random_uuid(), catalog_id uuid not null references public.catalog_studio_catalogs(id) on delete cascade,
 product_id text not null, sku text not null default '', purchase_price numeric(12,2) not null default 0 check(purchase_price>=0),
 selling_price numeric(12,2) not null default 0 check(selling_price>=0), stock integer not null default 0 check(stock>=0),
 supplier_id text, internal_note text not null default '', unique(catalog_id,product_id)
);
create table public.catalog_studio_exports (
 id uuid primary key default gen_random_uuid(), catalog_id uuid not null references public.catalog_studio_catalogs(id) on delete cascade,
 format text not null check(format in ('pdf','png','jpg','csv','xlsx')), status text not null default 'completed',
 file_uri text not null default '', created_by text not null default auth.uid()::text, created_at timestamptz not null default now()
);
create index catalog_studio_catalogs_owner_updated_idx on public.catalog_studio_catalogs(owner_id,updated_at desc);
create index catalog_studio_items_catalog_order_idx on public.catalog_studio_items(catalog_id,sort_order);
create index catalog_studio_business_items_catalog_idx on public.catalog_studio_business_items(catalog_id);
create index catalog_studio_exports_catalog_created_idx on public.catalog_studio_exports(catalog_id,created_at desc);
alter table public.catalog_studio_catalogs enable row level security;
alter table public.catalog_studio_items enable row level security;
alter table public.catalog_studio_business_items enable row level security;
alter table public.catalog_studio_exports enable row level security;
create policy catalog_studio_admin_all on public.catalog_studio_catalogs for all to authenticated using(private.can_manage_products()) with check(private.can_manage_products());
create policy catalog_studio_public_published on public.catalog_studio_catalogs for select to anon,authenticated using(mode='marketing' and status='published' and (expires_at is null or expires_at>now()));
create policy catalog_studio_items_admin_all on public.catalog_studio_items for all to authenticated using(private.can_manage_products()) with check(private.can_manage_products());
create policy catalog_studio_items_public_published on public.catalog_studio_items for select to anon,authenticated using(exists(select 1 from public.catalog_studio_catalogs c where c.id=catalog_id and c.mode='marketing' and c.status='published' and (c.expires_at is null or c.expires_at>now())));
create policy catalog_studio_business_admin_all on public.catalog_studio_business_items for all to authenticated using(private.can_manage_products()) with check(private.can_manage_products());
create policy catalog_studio_exports_admin_all on public.catalog_studio_exports for all to authenticated using(private.can_manage_products()) with check(private.can_manage_products());
grant select(id,title,description,mode,template,status,public_slug,show_prices,show_stock,show_descriptions,show_whatsapp,whatsapp_phone,contact_name,contact_phone,contact_website,expires_at,created_at,updated_at) on public.catalog_studio_catalogs to anon,authenticated;
grant select(owner_id,show_sku) on public.catalog_studio_catalogs to authenticated;
grant insert,update,delete on public.catalog_studio_catalogs to authenticated;
grant select(id,catalog_id,product_id,sort_order,product_snapshot,created_at) on public.catalog_studio_items to anon,authenticated;
grant insert,update,delete on public.catalog_studio_items to authenticated;
grant select,insert,update,delete on public.catalog_studio_business_items to authenticated;
grant select,insert,update,delete on public.catalog_studio_exports to authenticated;
create or replace view public.catalog_studio_public_view with (security_invoker=true) as
select c.public_slug,c.title,c.description,c.template,c.show_prices,c.show_stock,c.show_descriptions,c.show_whatsapp,c.whatsapp_phone,c.contact_name,c.contact_phone,c.contact_website,c.expires_at,i.sort_order,i.product_snapshot
from public.catalog_studio_catalogs c join public.catalog_studio_items i on i.catalog_id=c.id
where c.mode='marketing' and c.status='published' and (c.expires_at is null or c.expires_at>now());
grant select on public.catalog_studio_public_view to anon,authenticated;