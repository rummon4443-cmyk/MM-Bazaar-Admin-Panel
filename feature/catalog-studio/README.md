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

A hosted customer-facing storefront website and public share URL still require a hosting target/domain and deployment configuration. The Android module does not silently assume or configure a production domain.
