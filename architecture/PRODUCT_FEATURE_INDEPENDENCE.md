# Product Feature Independence

## Goal

The Product area is composed of independently owned features. A feature may depend on shared platform contracts and core primitives, but must not import another feature's UI, data, or domain implementation.

## Feature ownership

| Feature | UI owner | Domain owner | Data owner |
|---|---|---|---|
| Product list | product-list-ui | product-list-domain | product-list-data |
| Product editor | product-editor-ui | product-editor-domain | product-editor-data |
| Product details | product-details-ui | product-details-domain | product-details-data |
| Product stock | product-stock-ui | product-stock-domain | product-stock-data |
| Category management | category-management-ui | category-management-domain | category-management-data |
| AI category audit | category-audit-ui | category-audit-domain | category-audit-data |
| Category review | category-review-ui | category-review-domain | category-review-data |
| Product notifications | product-notifications-ui | product-notifications-domain | product-notifications-data |
| Own products | own-products-ui | own-products-domain | own-products-data |
| Supplier products | supplier-products-ui | supplier-products-domain | supplier-products-data |

The existing supplier management feature remains separate from the supplier product catalog.

## Dependency rules

1. UI may depend on its own domain module and shared core UI/platform modules.
2. Data may depend on its own domain module, core networking/storage, and serialization libraries.
3. Domain may depend only on pure Kotlin and approved pure core contracts/models. It must not depend on Android, Supabase, Retrofit/Ktor, Room/DataStore, or UI frameworks.
4. No feature may import another feature's UI, data, or domain package.
5. Cross-feature navigation and coordination must use stable contracts/events exposed at the app composition boundary, not implementation classes.
6. The app module is the composition root. It wires feature repositories and navigation adapters.

## Own and supplier product separation

- Own products and supplier products require separate screens, state holders, domain contracts, and data implementations.
- Own-product operations must use an own-product repository and own-product database boundary.
- Supplier-product operations must use a supplier-product repository and supplier-product database boundary.
- Filtering one shared product list by `supplier_id` is not feature independence.
- The existing `public.products` table is currently referenced by order item history and own-inventory ledger functions. Do not split or rename it until all SQL functions, RLS policies, triggers, order snapshots, stock operations, and accounting queries have been mapped.
- A database migration must preserve product identifiers or provide a compatibility mapping, retain historical order item snapshots, and be reversible or safely additive.

## Migration sequence

1. Inventory all current product UI, ViewModels, repository calls, Supabase RPCs, SQL functions, policies, and consumers.
2. Introduce feature-owned domain contracts and use cases without changing current database behavior.
3. Move each data implementation behind its own contract and add repository tests.
4. Move UI and ViewModels into their owning modules; wire them only in the app composition root.
5. Add static dependency-boundary checks and feature-level tests.
6. Design and test own/supplier storage separation against a complete database dependency map. Apply additive migrations first; do not drop or rewrite historical data.
7. Verify the existing orders, stock, supplier settlement, and accounting flows before declaring Product complete.

## Acceptance checks

- Each feature has its own UI, state/ViewModel, domain, repository interface, data implementation, and data source.
- No forbidden cross-feature imports exist.
- Own and supplier product screens do not share feature implementation classes.
- Existing Supabase authentication and business calculations remain intact.
- Product CRUD, stock changes, order history, supplier settlement, and own-inventory accounting pass regression tests.
- CI verification must not invoke an APK-producing workflow unless explicitly authorized.

## Implemented own/supplier catalog boundary

- The Products hub opens two distinct destinations: `OwnProductsFragment` and `SupplierProductsFragment`.
- Each destination owns its ViewModel and loading/error state. The supplier catalog no longer borrows the broad supplier-management ViewModel.
- The own catalog consumes `OwnProductRepository`; the supplier catalog consumes `SupplierProductsRepository`. Their Supabase implementations call different RPCs and write to different cache keys (`own_products` and `supplier_products`).
- Migration `20261224120000_separate_own_supplier_product_read_rpcs.sql` adds permission-checked `admin_get_own_products()` and `admin_get_supplier_products()` endpoints. This migration is non-destructive and has been applied to the connected `mm-bazaar` project.
- Product IDs and the canonical `public.products` table remain the compatibility boundary for checkout, order-item history, own inventory ledgers, category review references, stock, supplier fulfillment and accounting. The live schema currently has foreign keys from own inventory and category-review tables into `public.products`, while order and dashboard RPCs also join that table. Therefore the physical storage table has deliberately not been split in this phase; doing so without first migrating those references and historical order snapshots would risk stock, history and financial calculations.
- The own/supplier catalog read paths are isolated now; physical table ownership remains a separate migration phase and is not claimed as complete.
- The two catalog surfaces now have separate Gradle module triplets:
  - `feature/own-products/own-products-domain`, `own-products-data`, `own-products-ui`.
  - `feature/supplier-products/supplier-products-domain`, `supplier-products-data`, `supplier-products-ui`.
- Their ViewModels, repository contracts, Supabase implementations and UI screens live in those modules. The shell composes their UI modules and routes via `AdminNavigator`; neither catalog feature imports the other feature's internals.
- The existing broad `catalog` and `supplier` modules remain responsible for the other catalog-management and supplier-settlement capabilities; these new modules isolate the two product catalog surfaces specifically.
