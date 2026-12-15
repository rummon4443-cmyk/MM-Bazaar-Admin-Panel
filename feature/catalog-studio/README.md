# Catalog Studio

Independent Android feature module: `:feature:catalog-studio:catalog-studio-ui`. It owns its repository and UI and does not depend on the existing Product-management UI or ViewModel.

## Available workflows

- Separate Marketing and Business catalogs with product selection and five visual template choices.
- Saved catalog dashboard with draft/published status, duplicate and delete actions.
- Catalog metadata and Marketing display/contact settings can be edited after creation.
- Live in-app product preview.
- Marketing PDF export with product images, CSV, XLSX, and paginated PNG/JPG image exports.
- Export history is recorded in `catalog_studio_exports` and can be reviewed per catalog.
- Business item editor for SKU, purchase/selling price, stock, supplier reference and internal note. Business duplication copies the internal item records too.
- Business data remains in its separate RLS-protected table. It is never exposed through the public Marketing view.

## Public access

The Supabase `catalog_studio_public_view` remains the public data endpoint for published Marketing catalogs. It is protected by the anonymous-only RLS policy and returns curated Marketing snapshots only.

The customer-facing Marketing storefront is deployed on Cloudflare Pages:\n\n- Base URL: `https://mm-bazaar-catalog.pages.dev`\n- Published catalog route: `https://mm-bazaar-catalog.pages.dev/{public_slug}`\n- Static source: `storefront/`\n- Data source: the curated `catalog_studio_public_view` Supabase view, queried with the public publishable key. No service-role key or Business table access is included.\n\nA custom domain can be attached later without changing catalog slugs. The current Pages deployment is a Direct Upload deployment; pushing new storefront assets to `main` does not by itself redeploy them until a deployment workflow/API credential is configured.
