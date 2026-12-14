# MM Bazaar Admin Architecture

This document describes the current feature-first implementation. The detailed migration checklist and per-feature completion evidence live in `FEATURE_MIGRATION_STATUS.md`; that file is the source of truth for progress.

## Current Gradle modules

- `:app`: application entry point and Application composition root; owns the launcher mipmap assets and FileProvider path configuration.
- `:core:model`: shared serializable models, roles, access policy and platform-independent policies.
- `:core:data`: Supabase transport, authentication/session storage, cache and realtime client.
- `:core:state`: shell-only `AdminSessionViewModel` for admin identity, role/access policy and global feedback. Feature lists, queries and commands must not be added here.
- `:core:ui`: shared Android resources, reusable UI utilities, AdminToast and the `AdminNavigator` navigation contract. Dashboard-exclusive header, analytics-period and stat-icon drawables now live in Dashboard UI; the dashboard filter drawable remains shared because section tiles also use it. The full-screen product image viewer and dialog layout remain shared in Core UI because both Orders and Catalog use them. Settings and feature-toggle/control-center layouts are owned by Settings UI; generic row/list layouts remain shared. MainActivity, Sections, navigation menu layouts, the custom message action layout, curved bottom-navigation drawable and shell-only navigation icons are owned by Shell UI; message/logout header icons, unread badge and invoice watermark remain shared in Core UI because Dashboard and InvoiceRenderer also use them.
- `:feature:shell:shell-ui`: nested application-shell UI module owning MainActivity and its manifest declaration, navigation implementation, section browser, app shell layout, reusable glass bottom-navigation component (`view_bottom_navigation.xml`) and navigation menus.
- `:feature:splash:splash-ui`: independent launcher SplashActivity and splash layout/animation; launches Login through the in-app action contract.
- `:feature:auth:auth-domain`, `:feature:auth:auth-data`, `:feature:auth:auth-ui`: authentication contract, Supabase implementation and LoginActivity/login-session UI.
- `:feature:dashboard:dashboard-domain`, `:feature:dashboard:dashboard-data`, `:feature:dashboard:dashboard-ui`: Dashboard-owned read models, data-source/repository contracts, display projections and presentation. Dashboard UI and Dashboard Data depend only on Dashboard Domain plus shared Core APIs/models; screen/stat-card layouts and Dashboard-only projections are feature-owned. Dashboard Recent Expenses and Recent Activity use page-specific repository contracts backed by Supabase PostgREST Range requests; their owning Finance/Operations full-list APIs remain available to their own screens.
- `:feature:orders:orders-domain`, `:feature:orders:orders-data`, `:feature:orders:orders-ui`: order workflow contract, data implementation and order/refund screens; Orders UI owns the primary Orders list, order-card layouts and its order-count/status pill drawables.
- `:feature:catalog:catalog-domain`, `:feature:catalog:catalog-data`, `:feature:catalog:catalog-ui`: product/category policies, data implementation and catalog screens; Catalog UI owns product list, product card and product form layouts. The full-screen product image viewer remains a shared Core UI component because both Orders and Catalog instantiate it.
- `:feature:supplier:supplier-domain`, `:feature:supplier:supplier-data`, `:feature:supplier:supplier-ui`: supplier ledger/sync contracts, data implementation and supplier screens.
- `:feature:finance:finance-domain`, `:feature:finance:finance-data`, `:feature:finance:finance-ui`: expense and dashboard-finance contracts, data implementation and finance screen.
- `:feature:customer:customer-domain`, `:feature:customer:customer-data`, `:feature:customer:customer-ui`: customer/review/chat contracts, data implementation and customer screens.
- `:feature:inventory:inventory-domain`, `:feature:inventory:inventory-data`, `:feature:inventory:inventory-ui`: own-inventory contracts, data implementation and inventory screen.
- `:feature:operations:operations-domain`, `:feature:operations:operations-data`, `:feature:operations:operations-ui`: staff/activity contracts, data implementation and operations screens.
- `:feature:marketing:marketing-domain`, `:feature:marketing:marketing-data`, `:feature:marketing:marketing-ui`: banners/ads/coupons/bundles contracts, data implementation and marketing screens.
- `:feature:settings:settings-domain`, `:feature:settings:settings-data`, `:feature:settings:settings-ui`: settings/control-center contracts, data implementation and settings screens; Settings UI owns its settings, toggles and control-center layouts.

The legacy `:data:repository` and generic `:feature:management-ui` modules have been retired. Feature ViewModels live in their owning UI module source sets. All feature groups (Dashboard, Orders, Catalog, Finance, Customer, Supplier, Inventory, Settings, Auth, Marketing and Operations) now live physically under `feature/<name>/<name>-<layer>`, with nested Gradle project paths `:feature:<name>:<name>-<layer>`. The application shell is nested at `feature/shell/shell-ui` with Gradle path `:feature:shell:shell-ui`.

## Dependency direction

```text
:app
 └── :feature:shell:shell-ui
      ├── feature UI modules
      ├── :core:state
      ├── :core:data
      └── :core:ui

feature:<name>-ui  ──> own domain + shared core APIs
feature:<name>-data ──> own domain + shared core data/model
feature:<name>-domain ──> platform-independent core model/policies
:core:ui ──> shared core model/UI dependencies only
```

Cross-feature collaboration must use exported domain contracts or stable shared contracts. A feature UI must not depend on another feature UI or data implementation. A feature data module must not depend on another feature's data implementation. The application composition root wires feature data implementations to repository provider contracts.

Dashboard Data depends only on its own `DashboardDataSources` contract. `MMBazaarAdminApp` adapts Orders, Catalog, Supplier, Customer, Finance and Operations repository contracts to that source boundary at the application composition root. Dashboard remains a read-only projection; authoritative financial formulas and ledger rules remain owned by Finance/Supplier/Inventory. Dashboard UI does not depend on `:core:state` or any other feature domain; shell identity, authorization, feedback and navigation are exposed through `AdminNavigator`. Dashboard-only inventory/customer summaries and expense-rate display ratios are pure Dashboard Domain projections, covered by unit tests; Finance remains authoritative for ledger and profit figures.

## Ownership boundaries

- `AdminSessionViewModel` owns only shell identity, role/access policy and global feedback.
- Each feature ViewModel owns its feature state, filters, refresh/query orchestration and commands.
- `AdminNavigator` is the feature-to-shell navigation contract. MainActivity implements it, owns destination creation, applies access checks and performs cross-feature navigation handoffs.
- `AdminToast` is the shared Snackbar-based feedback component. Feature ViewModels emit message/error pairs; screens must forward both values.
- Realtime transport lifecycle and table-event publication are owned by `:core:data` and MainActivity. Features consume stable event contracts exposed through their own domain API; Dashboard and Operations now both use feature-owned realtime contracts, and feature UI modules do not import the core data implementation.

## Compatibility and safety rules

1. Preserve Supabase table names, RPC names/signatures/payloads, RLS behavior, order statuses and supplier settlement/accounting formulas.
2. Preserve serialized model property names, existing database contracts, cache keys and user-visible navigation behavior.
3. Domain modules remain independent of Android UI, Activities, Fragments and Supabase transport.
4. Do not reintroduce the monolithic `AdminViewModel`, `AdminRepository`, global feature repository owner, compatibility adapters or generic management screen ownership.
5. Keep UI-to-data and cross-feature implementation dependencies out of the Gradle graph.
6. Keep the APK workflow manual-only. The module verification workflow compiles the app and runs available unit tests; it does not authorize APK packaging.
7. Trigger APK packaging or merge follow-up PRs only with explicit project-owner authorization. PR #43 has already been merged.

## Verification and remaining work

The latest cumulative main-branch verification is Run #49217924059 (Run #180) on commit `329a56b8bf11b256b7ffb47c071aec68c5315d9c`; the `verify` job completed successfully, including all configured module unit-test tasks and `:app:compileDebugKotlin`. This covers the nested Shell, Settings and Orders resource moves, Supplier navigation boundary, Operations realtime dependency inversion, app-owned launcher/provider resources and feature-owned Activity manifest declarations. It does not establish device/runtime, backend integration, physical installation or visual screenshot QA. This verifies the Dashboard realtime dependency inversion and the exact main commit, but does not establish device/runtime, backend integration or visual QA. The earlier owner-requested main-branch build Run #49206138110 on commit `2da4474028992dcc654490ee8d24a1bf713ebea5` also passed all configured module test tasks, `:app:compileDebugKotlin`, Debug APK assembly, rename and artifact upload. Artifact `MM-ADMIN` ID `16714528756` contains `MM-ADMIN.apk` (14,631,051 bytes). The temporary one-time trigger was removed after success; the regular APK workflow remains manual-only. This does not replace runtime/backend verification or visual comparison.

Still tracked in `FEATURE_MIGRATION_STATUS.md`:
- Complete the remaining shared drawable/resource call-site audit in Core UI and move only assets proven exclusive to a feature.
- Verify each feature's realtime refresh, role-specific permissions, edge cases and backend-dependent flows on a physical device/test account.
- Verify navigation/back-stack behavior and compare all grids, forms, dialogs, toasts and screens against `docs/design/primary-ui-reference.png`.
- Build/package a new APK only after explicit owner request; the latest module verification did not package an APK.
- PR #43 was merged into `main` on 2026-12-13 (merge commit `d3e38c82abbccfeed5b0ebb9f3bb4ac9ebf2cb11`). All follow-up implementation and documentation changes must be made directly on `main`; no side branches or PR-based implementation are permitted.


## App entry and authentication ownership

- `:feature:splash:splash-ui` owns the launcher SplashActivity and splash layout. It hands off to Login through the `com.mmbazaar.admin.action.LOGIN` activity contract.
- `:feature:auth:auth-ui` owns LoginActivity, its screen layout and AuthViewModel. It uses an explicit component-name handoff to the shell MainActivity to avoid an Auth -> Shell Gradle dependency.
- `:feature:shell:shell-ui` owns MainActivity, shell navigation, section composition and logout orchestration. Logout hands off to the Auth Login Activity by explicit component name.
- Shared palette, theme, drawable and feedback resources remain in `:core:ui` pending a dedicated design-system extraction.


## Architecture audit baseline — 2026-12-14

This section records the first bounded audit pass. It is an inventory and gap register, not a claim that runtime or all dependency checks are complete.

### ViewModel and state ownership inventory

- Feature UI source currently contains ViewModels for Auth, Catalog, Customer, Dashboard, Finance, Inventory, Marketing, Operations, Orders, Settings and Supplier. Shell session state is isolated in `:core:state`.
- Dashboard has its primary `DashboardViewModel`, an activity-log ViewModel, and 15 section ViewModel source files under the section-* modules. The 15 section Gradle modules are registered in `settings.gradle.kts`; Dashboard UI composes them with ConcatAdapter.
- Follow-up audit must trace each ViewModel's constructor dependencies, StateFlow ownership, command ownership, Fragment lifecycle collection and duplicate state/request paths. File presence alone does not prove full state isolation.

### Shared Core UI resource inventory

- Core UI currently contains the shared palette/theme/style resources, reusable row/list layouts, shared product image viewer, message/logout header assets, unread badge and invoice watermark.
- Earlier ownership moves already assigned Shell, Orders, Catalog, Settings and Dashboard-exclusive resources to their owning UI modules. Assets with multiple call sites must remain shared.
- A complete XML/Kotlin reference map for every remaining Core UI drawable, color, style and layout is still required before moving or deleting any resource.

### Gradle dependency baseline

- The repository registers app, core, shell, splash, business feature layers and Dashboard section modules.
- Inspected build scripts show the intended UI -> own domain/shared core and data -> own domain/core data/model direction. The app is the composition root; Shell depends on feature UI modules to host them.
- Known cross-domain contracts exist for Inventory -> Catalog, Marketing -> Catalog/Settings and Settings -> several feature domains. These are not automatically cycles, but their contract direction and transitive graph must be verified.
- No complete automated cycle report has yet been recorded. Do not treat a successful Kotlin compile as proof that the dependency graph is cycle-free or correctly layered.

### Test inventory baseline

- The current source tree contains 13 Kotlin unit-test files across app, Core Model and Catalog, Customer, Dashboard, Finance, Inventory, Orders and Supplier domain modules.
- Auth, Marketing, Operations, Settings, Shell, Splash, Core Data and several UI/data modules have no dedicated unit-test file in the current inventory. Some modules may legitimately have no pure logic; repository/mapper/state behavior still needs targeted tests where practical.

### Runtime-only verification

- Role-based permissions, realtime refresh behavior, Supabase integration and physical-device UI/navigation/screenshot QA cannot be established by source inspection or compile-only CI. Record these as pending until tested with an authorized test account and physical/emulated Android runtime.
