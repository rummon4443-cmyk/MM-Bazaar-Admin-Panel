-- Keep the public product catalog readable while preventing customer-facing
-- roles from selecting supplier identity, wholesale pricing, and internal AI
-- category-review metadata directly through the Supabase Data API.

revoke select on table public.products from public, anon, authenticated;

grant select (
  id,
  title,
  price,
  old_price,
  brand,
  description,
  category_id,
  category_review_status,
  stock,
  image_url,
  image_gallery,
  sizes,
  colors,
  variant_stock,
  is_flash_sale,
  flash_ends_at,
  avg_rating,
  review_count,
  is_active,
  created_at
) on table public.products to anon, authenticated;

-- Admin product reads continue through the permission-checked
-- admin_get_products() SECURITY DEFINER RPC. Admin write privileges and RLS
-- policies are intentionally unchanged.
notify pgrst, 'reload schema';
