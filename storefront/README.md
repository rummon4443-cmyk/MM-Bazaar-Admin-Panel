# MM Bazaar public catalog storefront

Static customer-facing storefront for published Marketing catalogs.

## Route

A published catalog is available at:

`https://mm-bazaar-catalog.pages.dev/{public_slug}`

The page reads only from the curated `catalog_studio_public_view` Supabase view using the project's public publishable key. It does not query Business catalog tables and does not contain a service-role credential.

## Deployment

This folder is deployed to Cloudflare Pages using Direct Upload. `_redirects` maps slug routes to the static app shell; the app then queries the view by `public_slug`. The GitHub Actions workflow validates the storefront JavaScript and Android module build on each push to `main`.
