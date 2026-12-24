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
