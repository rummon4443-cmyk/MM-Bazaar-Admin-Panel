# Catalog Studio

Independent Android feature module: `:feature:catalog-studio:catalog-studio-ui`. It owns its repository and UI and does not depend on the existing Product-management UI or ViewModel.

Marketing snapshots contain customer-safe product fields. Business records store purchase price, SKU, stock, and supplier references in a separate RLS-protected table. The public database view exposes published Marketing catalogs only.

Initial scope: catalog creation, product selection, five template choices, saved catalog dashboard, publish/draft, duplicate/delete, PDF and CSV export, and export-history writes. Rich visual previews, image-based PDF/PNG layouts, XLSX, and a hosted storefront website remain follow-on work. The public view is a data endpoint, not a website.