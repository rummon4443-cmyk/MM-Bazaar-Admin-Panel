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
- Dedicated `public.own_products` and `public.supplier_products` tables are now present. Own-product writes target only `own_products`; supplier-product writes target only `supplier_products`.
- `public.products` remains a temporary compatibility shadow for existing integrations. A guarded bidirectional trigger mirrors supplier rows between `supplier_products` and `products`; it is not the source of truth for new supplier-product writes.
- Existing historical product identifiers are retained. The legacy table must not be dropped until remaining SQL consumers and historical order/stock/accounting paths are migrated and verified.

## Migration sequence

1. Inventory all current product UI, ViewModels, repository calls, Supabase RPCs, SQL functions, policies, and consumers.
2. Introduce feature-owned domain contracts and use cases without changing current database behavior.
3. Move each data implementation behind its own contract and add repository tests.
4. Move UI and ViewModels into their owning modules; wire them only in the app composition root.
5. Add static dependency-boundary checks and feature-level tests.
6. Keep the additive own/supplier storage split synchronized with a compatibility shadow while remaining legacy SQL consumers are migrated.
7. Remove the legacy compatibility shadow only after every remaining consumer has been moved and regression-verified.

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
- Migration `20261224143000_split_own_and_supplier_product_storage.sql` creates `public.own_products` and `public.supplier_products`, applies RLS, copies the 514 existing supplier rows, and adds permission-checked `admin_get_own_products()` and `admin_get_supplier_products()` RPCs. The connected project currently reports 0 own rows and 514 supplier rows, with no missing supplier rows between the dedicated supplier table and its compatibility shadow.
- Migration `20261224150000_bidirectional_supplier_product_compatibility.sql` makes `supplier_products` the write target for new supplier-catalog mutations and mirrors supplier rows to/from legacy `public.products` using a recursion-depth guard. Existing supplier data and IDs are preserved. The legacy table is still present as a temporary compatibility shadow because other application/database consumers have not yet all been migrated.
- Own-product create/edit/delete and supplier-product stock/delete actions now use their respective feature repositories and dedicated tables. The own-products UI has its own editor; neither catalog page opens the broad catalog editor/details implementation.
- This does not yet mean the entire Product area is fully independent. Catalog list/editor/details remain in the broad `feature/catalog` module and still require extraction into their own module triplets. The legacy `products` compatibility shadow also remains to be retired after all consumers are migrated.
- The two catalog surfaces now have separate Gradle module triplets:
  - `feature/own-products/own-products-domain`, `own-products-data`, `own-products-ui`.
  - `feature/supplier-products/supplier-products-domain`, `supplier-products-data`, `supplier-products-ui`.
- Their ViewModels, repository contracts, Supabase implementations and UI screens live in those modules. The shell composes their UI modules and routes via `AdminNavigator`; neither catalog feature imports the other feature's internals.
- The existing broad `catalog` and `supplier` modules remain responsible for the other catalog-management and supplier-settlement capabilities; these new modules isolate the two product catalog surfaces specifically.

## Ownership hardening

- The combined stock-management screen and its cross-catalog stock mutation API have been removed. Stock changes now live in the own-product and supplier-product feature flows, each targeting its own table.

- Product notifications are now an independent domain/data/UI triplet. The alert summary counts own-stock, supplier-stock, and pending category reviews separately; its UI navigates to the corresponding own/supplier pages rather than a combined product list.

- Human category review is now an independent `category-review` domain/data/UI triplet. It reads the queue and approves categories through its own repository instead of the catalog repository.

- AI category auditing is now a separate `category-audit` domain/data/UI triplet. Its Edge Function calls no longer pass through `CatalogRepository` or the catalog data layer.

- Category management is now extracted into `feature/category-management/category-management-domain`, `category-management-data`, and `category-management-ui`; its ViewModel uses feature-owned use cases and its Supabase data source is the only category-management write path.

- The product hub exposes the own-product and supplier-product destinations separately; the old combined list/create/stock entry points are no longer presented as the primary product-management routes.
- Each catalog has domain use cases for reading, saving, deleting, and stock updates. The ViewModels call those use cases rather than invoking repository operations directly.
- Domain ownership policies normalize own products to `supplier_id = 'own'` and reject supplier-owned records. Supplier-product policies require a non-empty supplier ID and reject `own`.
- Migration `20261224162000_enforce_product_ownership_boundaries.sql` adds validated database CHECK constraints to both physical stores. The compatibility trigger also removes a stale supplier copy if a legacy writer changes a product's ownership to own.
- Supabase verification confirmed the constraints are validated, all 514 existing supplier rows remain present in both the dedicated supplier table and compatibility shadow, and the own-product table remains empty until own products are entered.
- A rollback-only database probe exercised supplier insert/delete mirroring and confirmed that invalid ownership writes are rejected by both tables.
