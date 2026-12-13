# Feature Migration Status

This document records the current strangler migration from the legacy application-wide `AdminViewModel` and `AdminRepository` to feature-owned boundaries.

| Feature | Repository contract | Feature ViewModel | Screen command migration | Remaining shared state |
|---|---|---|---|---|
| Dashboard / Finance | `FinanceRepository` | `FinanceViewModel` | Dashboard expense add/delete | Dashboard stats, orders, products, users, charts |
| Orders | `OrdersRepository` | `OrdersViewModel`, `ManagementOrdersViewModel` | Order notes, status, refunds, delete, supplier fulfillment, courier | Orders list, filters, supplier/product lookups |
| Catalog | `CatalogRepository` | `CatalogViewModel`, `CatalogManagementViewModel` | Product save/delete/stock, category review and category operations, image upload | Product/category lists and search/filter state |
| Supplier | `SupplierRepository` | `SupplierViewModel` | Supplier CRUD, settlement, COD, adjustment, remittance and sync commands | Supplier/order/product state and sync selection |
| Inventory | `InventoryRepository` | `InventoryViewModel` | Own inventory summary, purchases and stock adjustments | Product selector list |
| Settings | `SettingsRepository` | `SettingsViewModel` | Store settings and feature-toggle saves | Settings/toggle state and Settings Control Center data |
| Marketing | `MarketingRepository` | `MarketingViewModel` | Banner, ad, coupon and bundle operations | Marketing list state |
| Customers / Communications | `CustomerRepository` | `CustomerViewModel` | Customer block, reviews, chat read/messages | Customer, review and chat list state |
| Staff / Operations | `OperationsRepository` | `OperationsViewModel` | Staff create/update and block/unblock | Staff and activity list state |
| Authentication | `AuthRepository` | Legacy auth flow | Contract available; login screen migration pending | Session and role state |

## Compatibility design

- Each feature ViewModel depends on only its feature repository interface.
- `Legacy*Repository` adapters currently delegate to `AdminRepository` to preserve existing Supabase RPCs, payloads, cache behavior and accounting rules.
- The old `AdminViewModel` remains the shared state/session compatibility owner. Feature-owned state flows and independent data implementations are not yet complete.
- The next stage is to move each feature's query/state ownership into its ViewModel and extract each adapter's implementation into its own feature data module, then remove the compatibility facade incrementally.
- The management presentation module has focused `ui.catalog`, `ui.marketing`, `ui.customers`, `ui.staff`, `ui.orders`, `ui.supplier`, `ui.inventory` and `ui.settings` packages. The existing section/dialog package remains as the shared management shell while those screens are moved.
