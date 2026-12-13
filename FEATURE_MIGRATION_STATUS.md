# Feature Migration Status

This file is the source of truth for the staged migration from the application-wide `AdminViewModel` and `AdminRepository` to feature-owned boundaries.

Status is recorded by verifiable deliverables, not guessed percentages. A feature is not considered migrated merely because it has a contract or a ViewModel: its state/query ownership, data implementation, screen wiring, and verification must also be complete.

## Status definitions

- **Done**: implemented and verified for the stated scope.
- **In progress**: a partial implementation exists, but at least one required responsibility remains.
- **Pending**: not yet migrated.
- **Not verified**: source changes exist, but compilation/tests have not established correctness.

## Feature-by-feature status

| Feature | Repository contract | Feature ViewModel | Commands routed through feature VM | Feature-owned state / queries | Independent data implementation | Screen migration |
|---|---|---|---|---|---|---|
| Dashboard / Finance | Done: `FinanceRepository` | In progress: `FinanceViewModel` | In progress: expense add/delete | Pending: dashboard stats, charts, orders/products/users and finance state | Pending: legacy adapter delegates to `AdminRepository` | In progress: dashboard remains coupled to shared state |
| Orders | Done: `OrdersRepository` | In progress: `OrdersViewModel`, `ManagementOrdersViewModel` | In progress: notes, status, refunds, delete, supplier fulfillment and courier dispatch | Pending: orders list, filters and supplier/product lookups | Pending: legacy adapter delegates to `AdminRepository` | In progress: screens still consume shared state |
| Catalog | Done: `CatalogRepository` | In progress: `CatalogViewModel`, `CatalogManagementViewModel` | In progress: product save/delete/stock, category operations and image upload | Pending: product/category lists, search and filter state | Pending: legacy adapter delegates to `AdminRepository` | In progress: screens still consume shared state |
| Supplier | Done: `SupplierRepository` | In progress: `SupplierViewModel` | In progress: supplier CRUD, settlement, COD, adjustment, remittance and sync commands | Pending: supplier/order/product state and sync selection | Pending: legacy adapter delegates to `AdminRepository` | In progress: supplier UI package exists; shared section wiring remains |
| Inventory | Done: `InventoryRepository` | In progress: `InventoryViewModel` | In progress: own inventory summary, purchases and stock adjustments | Pending: product selector state | Pending: legacy adapter delegates to `AdminRepository` | In progress: inventory UI package exists; shared state remains |
| Settings | Done: `SettingsRepository` | In progress: `SettingsViewModel` | In progress: store settings and feature-toggle saves | Pending: settings/toggle state and control-center data | Pending: legacy adapter delegates to `AdminRepository` | In progress: settings UI package exists; shared state remains |
| Marketing | Done: `MarketingRepository` | In progress: `MarketingViewModel` | In progress: banner, ad, coupon and bundle operations | Pending: marketing list state | Pending: legacy adapter delegates to `AdminRepository` | In progress: feature package exists; shared section/dialog wiring remains |
| Customers / Communications | Done: `CustomerRepository` | In progress: `CustomerViewModel` | In progress: customer block, reviews and chat commands | Pending: customer, review and chat list state | Pending: legacy adapter delegates to `AdminRepository` | In progress: feature package exists; shared section/dialog wiring remains |
| Staff / Operations | Done: `OperationsRepository` | In progress: `OperationsViewModel` | In progress: staff create/update and block/unblock | Pending: staff and activity list state | Pending: legacy adapter delegates to `AdminRepository` | In progress: feature package exists; shared section/dialog wiring remains |
| Authentication | Done: `AuthRepository` contract only | Pending: legacy auth flow remains | Pending: login/session flow migration | Pending: authentication/session ownership | Pending: legacy adapter delegates to `AdminRepository` | Pending: login screen migration |

## Cross-cutting migration status

| Workstream | Status | Evidence / remaining work |
|---|---|---|
| Feature repository contracts | Done | Contracts exist for Auth, Orders, Catalog, Supplier, Inventory, Finance, Customers, Marketing, Settings and Operations. |
| Compatibility adapters | In progress | `Legacy*Repository` adapters exist, but all still delegate to the monolithic `AdminRepository`. |
| Feature-owned ViewModels | In progress | Feature ViewModels exist for the listed command flows; they do not yet own all feature state and queries. |
| Management UI organization | In progress | Focused packages exist under `:feature:management-ui`; this is package separation, not independent Gradle UI modules. |
| Navigation boundary | In progress | `AdminNavigator` is the navigation interface; shared management section/dialog code remains. |
| Removal of legacy `AdminViewModel` | Pending | It still owns shared lists, filters, settings, session/role, refresh orchestration and realtime lifecycle. |
| Removal of legacy `AdminRepository` | Pending | It still contains the backend operations used by all compatibility adapters and shared state orchestration. |
| Automated verification | Not verified | No Gradle compilation or module tests have been run for the current PR head. |
| APK/device verification | Not run | No APK has been built; do not build one without explicit user authorization. |

## Required migration sequence

1. Map each screen's current state, query, command, refresh and realtime dependencies before moving code.
2. Extract one feature at a time: repository implementation, state/query ownership, ViewModel, then screen wiring.
3. Keep Supabase table names, RPC names/signatures, payload keys, serialization fields, cache behavior, role checks, settlement/accounting rules and user-visible behavior unchanged unless a separately reviewed bug fix is explicitly intended.
4. Remove each legacy adapter only after all call sites for that feature use its independent implementation.
5. Move remaining management section/dialog presentation into clear feature-owned packages or Gradle modules where the dependency graph supports it. Avoid creating modules solely for cosmetic separation.
6. Recheck module dependencies and imports after each extraction.
7. Run the repository's manual **Verify MM Bazaar Admin Modules** workflow, resolve failures, and record the actual run result here.
8. Only after successful verification and regression review should the PR be considered ready for review/merge.

## Compatibility and safety notes

- The current feature ViewModels are a staged command boundary, not proof of complete feature isolation.
- `Legacy*Repository` adapters deliberately preserve the existing backend implementation during migration. They are temporary and must not become the final architecture.
- `AdminViewModel` remains a compatibility owner until feature state, queries, refresh behavior and realtime subscriptions have been migrated safely.
- Do not change database schema, Supabase RPC contracts, RLS behavior, order status semantics, supplier settlement formulas, serialized model field names or cache keys as incidental refactoring.
- Keep the PR in Draft until source migration and automated verification are complete.
- Do not build an APK or merge the PR without explicit user authorization.

## Completion reporting

Do not publish a numeric completion percentage until the feature-level deliverables above have been audited and the verification status is known. Report completed, in-progress, pending and unverified work separately.


## Target feature architecture (accepted requirements)

The final structure is feature-first. ViewModels are source files inside their owning UI module, never loose Kotlin files beside Gradle modules.

```text
feature/
  dashboard/{dashboard-ui,dashboard-domain,dashboard-data}/
  orders/{orders-ui,orders-domain,orders-data}/
  catalog/{catalog-ui,catalog-domain,catalog-data}/
  supplier/{supplier-ui,supplier-domain,supplier-data}/
  inventory/{inventory-ui,inventory-domain,inventory-data}/
  finance/{finance-ui,finance-domain,finance-data}/
  customers/{customer-ui,customer-domain,customer-data}/
  settings/{settings-ui,settings-domain,settings-data}/
```

ViewModel source locations:
- `feature/dashboard/dashboard-ui/src/main/.../DashboardViewModel.kt`
- `feature/orders/orders-ui/src/main/.../OrdersViewModel.kt`
- `feature/catalog/catalog-ui/src/main/.../CatalogViewModel.kt`
- `feature/supplier/supplier-ui/src/main/.../SupplierViewModel.kt`
- `feature/inventory/inventory-ui/src/main/.../InventoryViewModel.kt`
- `feature/finance/finance-ui/src/main/.../FinanceViewModel.kt`
- `feature/customers/customer-ui/src/main/.../CustomerViewModel.kt`
- `feature/settings/settings-ui/src/main/.../SettingsViewModel.kt`

### Architecture acceptance criteria
1. Every ViewModel is compiled as part of its feature's `*-ui` Gradle module and lives in that module's source set/package. No standalone `.kt` files at a feature directory root.
2. Finance and Customers receive their own UI modules/packages. Their screens, cards, adapters and UI state must not remain hidden inside dashboard or generic management UI.
3. Cross-feature collaboration follows dependency inversion. A feature may depend on another feature's exported domain contract (or a stable event contract), but must never depend on or call another feature's data module/implementation.
4. Each feature's data module implements its own domain repository interfaces. UI depends on its own domain contracts; data implementations are wired at the composition root.
5. Gradle dependency direction is enforced: `*-ui -> own domain`, `*-data -> own domain`; cross-feature dependencies may target exported domain APIs only. No UI-to-data or data-to-other-feature-data edges.
6. Move existing modules/packages incrementally, updating `settings.gradle.kts`, Gradle project paths, namespaces, dependency injection/manual construction and imports together. Preserve public APIs and existing screen IDs during each move.
7. Do not create a duplicate feature implementation during migration. Retire `:feature:management-ui` only after its remaining screens are assigned to their owning feature UI modules and navigation is rewired.

### Current gap against target
The current repository still has flat modules such as `:feature:dashboard-ui` and a shared `:feature:management-ui`; it has no dedicated finance-ui or customer-ui module. The existing feature ViewModels are already inside UI source sets, but some remain in dashboard/management packages and are not yet fully feature-owned. Existing domain modules are unevenly named/located, and dedicated per-feature data modules have not been extracted. The compatibility adapters still delegate to `AdminRepository`.

These are target-state requirements, not claims that the migration is already complete. Apply them in small dependency-safe steps, then run module verification before changing the PR out of Draft.
