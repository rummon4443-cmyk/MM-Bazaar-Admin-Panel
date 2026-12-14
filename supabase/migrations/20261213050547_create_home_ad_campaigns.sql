create table if not exists public.ads (
  id text primary key default gen_random_uuid()::text,
  title text not null default '',
  subtitle text not null default '',
  badge_text text not null default 'FEATURED',
  button_text text not null default 'এখনই দেখুন',
  image_url text not null,
  link_url text not null default '',
  sort_order integer not null default 1 check (sort_order >= 0),
  is_active boolean not null default true,
  created_at timestamptz not null default now()
);

create index if not exists ads_active_order_idx
  on public.ads (is_active, sort_order, created_at desc);

alter table public.ads enable row level security;

grant select on public.ads to anon, authenticated;
grant insert, update, delete on public.ads to authenticated;

create policy public_read_active_ads on public.ads
  for select to anon, authenticated
  using (is_active = true or private.can_manage_products());

create policy admin_insert_ads on public.ads
  for insert to authenticated
  with check (private.can_manage_products());

create policy admin_update_ads on public.ads
  for update to authenticated
  using (private.can_manage_products())
  with check (private.can_manage_products());

create policy admin_delete_ads on public.ads
  for delete to authenticated
  using (private.can_manage_products());

insert into public.ads (
  title, subtitle, badge_text, button_text, image_url,
  link_url, sort_order, is_active
)
select
  'শীতের স্টাইল, দারুণ দামে',
  'স্টাইলিশ হুডি ও আরামদায়ক ফ্যাশন কালেকশন দেখুন MM BAZAAR-এ।',
  'WINTER COLLECTION',
  'এখনই দেখুন',
  'https://xayxwilczioscmldqxxj.supabase.co/storage/v1/object/public/product-images/catalog/02be83b52a48eca2aaa07308.webp',
  'mmbazaar://product?p=14567c5f-7bc2-43f7-af5c-ee55bb46aaf8',
  1,
  true
where not exists (
  select 1 from public.ads where title = 'শীতের স্টাইল, দারুণ দামে'
);