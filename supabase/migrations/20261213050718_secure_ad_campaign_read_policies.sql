drop policy if exists public_read_active_ads on public.ads;
drop policy if exists admin_read_ads on public.ads;

create policy public_read_active_ads on public.ads
  for select to anon, authenticated
  using (is_active = true);

create policy admin_read_ads on public.ads
  for select to authenticated
  using (private.can_manage_products());