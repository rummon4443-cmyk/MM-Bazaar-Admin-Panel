# Admin App Architecture

The app is being separated incrementally. Existing Android screens and Supabase contracts remain stable while pure business policies and infrastructure boundaries move into independently buildable modules.

## Gradle modules

- `:app`: Android application, navigation, screens, ViewModels and compatibility-facing repository facade.
- `:core:model`: shared serializable data models, admin roles/access policy and dashboard projection models.
- `:core:data`: Android-aware Supabase transport, authentication/session storage, cache and realtime client.
- `:core:state`: shared AdminViewModel and application state orchestration, independent of Activity/Fragment presentation.
- `:feature:admin-ui`: Android presentation library containing Activities, Fragments, management dialogs, adapters, UI utilities and the presentation resource set. It consumes state/data/domain modules; the app module is now a thin application/manifest shell.
- `:data:repository`: Admin data-access facade, pagination, RPC orchestration, storage uploads and backend operations. Preserves the existing repository package/API for current ViewModel and screen callers.
- `:feature:catalog-domain`: product filtering, Bengali/English search normalization and catalog search policy. Depends only on `:core:model`.
- `:feature:orders-domain`: order list filtering policy. Depends only on `:core:model`.
- `:feature:dashboard-domain`: dashboard statistics projection. Depends only on `:core:model`.
- `:feature:supplier-domain`: pure supplier balance calculations. Depends only on `:core:model`.
- `:feature:finance-domain`: pure finance metric calculations used by dashboard presentation. Depends only on `:core:model`.
- `:feature:customer-domain`: delivered-order customer insights projection. Depends only on `:core:model`.
- `:feature:inventory-domain`: stock and known-cost inventory summary projection. Depends only on `:core:model`.

## Dependency direction

```text
:app
 ├── :core:model
 ├── :core:data
 ├── :core:state ──> :core:model, :core:data, :data:repository, domain modules
 ├── :feature:admin-ui ──> :core:state, :data:repository, :core:data, :core:model, domain modules
 ├── :data:repository ──> :core:model, :core:data, :feature:supplier-domain
 ├── :feature:catalog-domain ──> :core:model
 ├── :feature:orders-domain  ──> :core:model
 ├── :feature:dashboard-domain ──> :core:model
 ├── :feature:supplier-domain ──> :core:model
 ├── :feature:finance-domain ──> :core:model
 ├── :feature:customer-domain ──> :core:model
 └── :feature:inventory-domain ──> :core:model

:core:data ──> Android Context, OkHttp, Coroutines, Kotlin Serialization
:data:repository ──> :core:model + :core:data + supplier domain policies
:core:state ──> lifecycle ViewModel + data/repository + domain policies
:feature:admin-ui ──> Android presentation + state/data/domain APIs
```

Domain modules must not depend on Android UI, Activities, Fragments, ViewModels, Supabase clients, or another feature module. Shared types belong in `:core:model`; feature-specific rules belong in their feature domain module.

## UI feature boundaries

Android presentation now lives under `feature/admin-ui/src/main/java/com/mmbazaar/admin/ui`:
- `dashboard`: dashboard presentation
- `orders`: order workflows and supplier handoff
- `products`: catalog and product workflows
- `sections`: supplier, own inventory, marketing, customers, communication, settings and feature controls

The presentation module contains focused screen packages for dashboard, orders, products and management sections. The former combined management screen implementation has been separated into focused files for list presentation, list adapter, dialog support, supplier dialogs, catalog/marketing dialogs, customer/communication dialogs, settings and toggles. These files share the existing `ManagementListFragment` host for backward compatibility; screen-by-screen Gradle module extraction remains a follow-up boundary task and must preserve navigation keys and view contracts.

## Change safety rules

1. Do not change Supabase table names, RPC signatures, RLS policies, order statuses, settlement calculations, or serialized model field names as part of UI refactors.
2. Keep feature-domain code pure and independently unit-testable.
3. A feature may depend on `:core:model`, but must not depend on another feature's implementation.
4. Keep the `:app` repository facade and existing Fragment navigation stable until a feature migration is complete.
5. Keep backend table names, RPC signatures and payloads unchanged while repository code is moved behind the data module boundary.
6. Run `gradle test` and `gradle assembleDebug` before releasing an APK. APK workflow remains manual-only and requires explicit owner approval.
