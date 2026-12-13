# MM Bazaar Admin Architecture

The Android app is split into application shell, shared core, data/repository, domain policies and independent presentation features. Existing navigation keys, screen behavior, model serialization and Supabase contracts are preserved during this refactor.

## Modules

- `:app`: thin Android application shell, manifest and application startup.
- `:core:model`: shared serializable data models, roles/access policies and common projections.
- `:core:data`: Supabase transport, authentication/session storage, cache and realtime client.
- `:core:state`: legacy AdminViewModel compatibility facade and shared app/session orchestration. Feature-owned ViewModels are introduced as each screen migrates; the monolith is not considered fully removed yet.
- `:core:ui`: shared Android resources, view bindings, AdminNavigator contract, UI utilities, invoice renderer and shared drawables.
- `:data:repository`: legacy AdminRepository implementation plus feature-scoped repository contracts under `contracts/`. The contracts are separated by feature boundary and `Legacy*Repository` adapters preserve the current backend implementation while screens migrate. Feature-owned implementations and ViewModels are the next extraction stage.
- `:feature:dashboard-domain`, `:feature:orders-domain`, `:feature:catalog-domain`, `:feature:supplier-domain`, `:feature:finance-domain`, `:feature:customer-domain`, `:feature:inventory-domain`: pure business rules and projections.
- `:feature:dashboard-ui`: dashboard screen and analytics presentation.
- `:feature:orders-ui`: order list, details and order workflow presentation.
- `:feature:catalog-ui`: product list, editor and image viewer presentation.
- `:feature:management-ui`: management section router and shared dialogs, with focused `ui.supplier`, `ui.inventory`, and `ui.settings` packages for their dedicated screens.
- `:feature:admin-shell-ui`: Login, Splash and MainActivity; wires feature screens to the shared navigation contract.

## Dependency direction

```text
:app
 └── :feature:admin-shell-ui
      ├── :feature:dashboard-ui
      ├── :feature:orders-ui
      ├── :feature:catalog-ui
      ├── :feature:management-ui
      └── :core:ui

:feature:dashboard-ui ──> :core:ui, :core:state, :data:repository, domain modules
:feature:orders-ui ─────> :core:ui, :core:state, :data:repository, order/supplier domains
:feature:catalog-ui ────> :core:ui, :core:state, :data:repository, catalog/inventory domains
:feature:management-ui ─> :core:ui, :core:state, :data:repository, domain modules
:feature:admin-shell-ui ─> screen modules + shared core modules
:core:ui ───────────────> :core:model + :feature:catalog-domain
:data:repository ───────> :core:model + :core:data + :feature:supplier-domain
:core:state ────────────> lifecycle + repository + domain policies
:core:data ─────────────> Android Context + OkHttp + Coroutines + Serialization
```

Repository boundary status: `AdminRepository` currently implements the feature-scoped interfaces as a compatibility implementation. This preserves every existing call path while allowing feature ViewModels to depend on only their own repository contract. The implementation is intentionally transitional; moving each feature's backend implementation into its own data module is a follow-up extraction, not yet claimed complete.

Management UI package boundaries now separate supplier, own-inventory, and settings/toggle screens from the general section router. These are package boundaries inside the existing UI module. Feature-owned ViewModels now route commands for Dashboard Finance, Orders, Catalog, Supplier, Inventory, Settings, Marketing, Customers, Staff and Management refunds through feature-scoped repository contracts. The legacy AdminViewModel still owns shared list/filter/session state and is a compatibility facade; extracting that state into each feature remains the next migration stage. Dedicated Gradle UI/data modules remain pending.

Screen modules do not instantiate other feature screens directly. They use `AdminNavigator` from `:core:ui`; the application shell owns navigation and injects the appropriate screen. This keeps feature code independently changeable and avoids circular UI dependencies.

## Safety rules

1. Preserve Supabase table names, RPC names/signatures/payloads, RLS policies, order statuses and settlement formulas.
2. Keep serialized model property names and existing database contracts unchanged.
3. Domain modules must remain independent of Android UI, Activities, Fragments and Supabase transport.
4. Feature UI modules may depend on shared core/data/domain APIs, but must not depend on another feature UI module.
5. Keep APK workflow manual-only. Run all module tests and Gradle verification before release; do not build an APK without explicit owner approval.
