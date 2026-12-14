# MAIN BRANCH ONLY — MANDATORY WORKFLOW POLICY

> **Binding rule for every contributor, developer, and AI assistant:** All implementation and maintenance work for this repository must be performed directly on the `main` branch. No feature, refactor, fix, migration, documentation, or verification work may be started or continued on a separate working branch, fork branch, or other non-main branch.

## Required workflow

1. Before making any change, confirm the checked-out/current target is the latest `main` branch.
2. Make every code, resource, Gradle, configuration, test, and documentation change directly on `main`.
3. Commit and push completed changes to `main`; keep this status file and `ARCHITECTURE.md` updated in the same work stage.
4. Run the relevant checks against the exact commit on `main`. Record the commit SHA and actual verification result here.
5. If an existing pull request or non-main branch contains unfinished work, do not continue implementing on that branch. First review its changes, safely transfer/reapply the required work onto the current `main`, verify it there, and then close or retire the obsolete branch/PR as appropriate. Never overwrite or discard unreviewed work.
6. Do not create a new working branch or pull request for routine project implementation. Do not merge from a side branch as the normal workflow.
7. If a change cannot safely be applied directly to `main`, stop and document the blocker before proceeding. Do not silently switch to a side branch.

**Source of truth:** `main` is the only active development branch. Any progress not committed to `main` is not considered completed project work. Every future contributor must read and follow this policy before changing the repository.

---

# Feature Migration Status

## 2026-12-14 — Dashboard server pagination and recycled list completion

- Added offset/range page methods to Finance and Operations repository contracts and their Supabase implementations. Existing full-list fetch methods, query ordering, tables, authentication and RLS behavior remain unchanged.
- Wired those page methods through Dashboard Data Sources and Dashboard Repository. Recent Expenses now fetch 5 rows per page; Recent Activity fetches 10 rows per page. A one-row lookahead determines whether the Load More control remains visible, avoiding a full-list download for the dashboard widgets.
- Replaced both dashboard list adapters with RecyclerView ListAdapter + DiffUtil. Load More now requests the next server page; refresh/realtime reloads the first page. Existing View IDs, row text, Finance navigation and Activity rendering remain intact.
- Dashboard's seven existing data-source jobs (orders, products, suppliers, users, chats, expenses and finance) remain independently caught and state-tracked; Recent Activity remains on its own ViewModel. One failing source does not cancel the sibling fetches.
- The Dashboard feature remains three Gradle modules (UI, Domain, Data) with 15 section layouts and independent ConcatAdapter entries. This step does not claim 15 separate Gradle modules or fully extracted per-section ViewModels; the shared DashboardFragment still coordinates section presentation and navigation.
- No Supabase schema, RPC, Edge Function, financial formula, auth, permission or business behavior was changed. No APK was built. Device screenshot comparison and live-account integration QA remain outstanding.
- A follow-up guard cancels an in-flight page request when refresh/realtime reload resets the list, preventing stale rows from being appended to a fresh page sequence (commit 4e4f01959cd52f676aa8d237c6a16b4707cf8ae4).
## 2026-12-14 — Dashboard premium dark/glass visual pass (stage 18; verified)

- Applied a deep-navy gradient background and dark card surfaces across Dashboard section layouts; adjusted card headings, secondary text, borders and analytics chart labels for contrast. Existing section IDs, values, actions and ViewModel bindings are retained.
- Dashboard section rendering continues to use the existing 15 section XML layouts with one DashboardSectionAdapter instance per section inside ConcatAdapter. Dashboard remains three Gradle modules (dashboard-ui, dashboard-domain, dashboard-data); these are not 15 separate Gradle feature modules.
- Existing Dashboard ViewModel runs orders, products, suppliers, users, chats, expenses and finance fetches as separate child jobs, catches each fetch failure independently, and exposes per-source loading/error state. Recent Activity is loaded by its own ActivityLogViewModel.
- Recent Activity and Recent Expenses are RecyclerView-backed ListAdapters with DiffUtil updates. Their first pages and subsequent pages now come from Supabase PostgREST Range requests through explicit Finance/Operations repository contracts; the dashboard requests 5 expenses and 10 activity rows per page with a one-row lookahead. Existing full-list Finance/Operations methods remain available to their owning screens.
- Extracted Shell's existing bottom navigation surface into view_bottom_navigation.xml; MainActivity now binds the included component. Preserved existing destination IDs, permission checks, fragment transactions, back-stack handling and click listeners. Restyled the surface to dark glass, selected tint to cyan, and center Dashboard action to a circular cyan/blue floating control. The center control still opens Dashboard; it was not changed into a new sales action.
- No Supabase/API, authentication, repository, business, financial or navigation behavior changes were intended. No APK was built. GitHub Actions verification and visual/device QA are pending for this set of commits.


## 2026-12-14 — Dashboard feature independence (CI fix submitted; verification pending)

- Removed Dashboard UI's direct dependency on `:core:state`; Dashboard no longer obtains shell identity, role, access checks or global feedback through `AdminSessionViewModel`. The shell exposes those operations through `AdminNavigator` and remains the authorization/navigation owner.
- Removed Dashboard UI's direct dependencies on Customer, Finance and Inventory domain modules. Dashboard-only customer insights, inventory summaries and expense-rate display calculations now live in Dashboard Domain with unit tests; authoritative finance/accounting figures remain supplied by Finance.
- Replaced Dashboard Data's six cross-feature domain Gradle dependencies with Dashboard-owned `DashboardDataSources`. `MMBazaarAdminApp` adapts the owning feature repositories to this contract at the composition root; Dashboard Data now depends only on Dashboard Domain and Core Model.
- Preserved dashboard repository calls, realtime table stream, refresh debounce, metrics, export, navigation destinations, shell access checks and backend contracts. No Supabase schema/RPC or financial calculation ownership changed.
- The first verification run (#176) caught missing Dashboard projection mapper source files and missing UI imports. Added the Dashboard-owned inventory/customer/expense-rate projection implementations and focused unit tests, and wired the UI imports. This follow-up commit is awaiting GitHub Actions module verification. Device/runtime/backend and visual QA remain outstanding. No APK was built.


## 2026-12-14 — Shared invoice watermark ownership correction (stage 16)

- CI for the Shell asset extraction (Runs #49217535063 and #49217596245) found that `InvoiceRenderer.kt` also loads `bg_mm_watermark` from Core UI.
- Restored the watermark asset to Core UI as a shared invoice/branding resource. Shell-only navigation capsule, navigation icons and logout/message assets remain feature-owned/shared according to their audited call sites.
- No invoice rendering, branding, menu or navigation behavior changed. Verification pending for the corrected main commit.

## 2026-12-14 — Activity manifest ownership (stage 15)

- Removed the duplicate LoginActivity declaration from the app manifest; `:feature:auth:auth-ui` already owns its LoginActivity declaration and LOGIN action filter.
- Moved MainActivity declaration from the app manifest into `:feature:shell:shell-ui`, matching Shell's ownership of the application shell and navigation implementation.
- The app manifest now retains application-level permissions, Application class, launcher icon/theme/label and FileProvider declaration. Splash remains launcher-owned by Splash UI.
- Activity class names, exported flags, intent action/category, theme, provider authority and login/logout handoff behavior are preserved.
- Verification: cumulative main-branch GitHub Actions Run #49217924059 completed successfully on commit `329a56b8bf11b256b7ffb47c071aec68c5315d9c`; all configured module unit tests and app compilation passed. Device/runtime/backend/visual QA remains pending.

## 2026-12-14 — Application-owned launcher and FileProvider resources (stage 14)

- Moved the five density-specific `ic_launcher.png` assets from Core UI into the Android application module's matching `mipmap-*` resource folders.
- Moved `file_paths.xml` into `:app` because the FileProvider is declared in the application manifest and its path configuration is application-owned.
- The app manifest's existing `@mipmap/ic_launcher` and `@xml/file_paths` references remain unchanged; PNG bytes and XML contents are unchanged.
- No provider authority, URI path, launcher icon artwork or user-facing behavior changed.
- Verification pending for the current main commit.

## 2026-12-14 — Orders-owned status/count assets and shared Dashboard header icons (stage 13)

- Moved `bg_order_count_pill.xml` and `bg_order_status_pill.xml` from Core UI into Orders UI because the Orders screen/card layouts own both resources.
- Resource audit found Dashboard also uses `ic_action_messages`, `ic_action_logout` and `bg_unread_badge` in its header. Restored those three assets to Core UI as genuinely shared Dashboard/Shell assets instead of incorrectly assigning them only to Shell.
- Shell-only navigation icons and navigation capsule remain in Shell UI. Shared palette and header resources remain in Core UI.
- All moved XML resource contents are unchanged. Verification pending for the current main commit.

## 2026-12-14 — Shell-owned navigation and message assets (stage 12)

- Moved the shell-only watermark, dashboard navigation capsule, unread badge and navigation/message/logout vector icons from Core UI into Shell UI.
- Their direct layout/menu call sites are Shell-owned `activity_main.xml`, `bottom_nav_menu.xml`, `top_admin_menu.xml` and `action_messages.xml`; shared palette/color resources remain in Core UI.
- Drawable/vector XML and raster image bytes were moved unchanged. Menu item IDs, icon assets, bottom navigation selection, unread badge and logout behavior are unchanged.
- Verification pending for the current main commit.

## 2026-12-14 — Shell navigation drawable ownership (stage 11)

- Repository-wide Kotlin source scan found `CurvedBottomNavDrawable` is referenced only by Shell MainActivity.
- Moved this drawable implementation from Core UI into Shell UI, preserving its package, public class/API, drawing path, colors supplied by the caller and dimensions.
- No resource or navigation behavior changed. `HeaderWaveDrawable` remains in Core UI pending a separate reference/ownership decision because no current call site was found.
- Verification pending for the current main commit.

## 2026-12-14 — Operations realtime dependency inversion (stage 10)

- Dependency-graph audit found the only remaining feature UI -> Core Data implementation edge: Operations UI imported the process-wide `RealtimeTableEvents` object directly.
- Added the Operations-owned domain contracts `OperationsRealtimeEvents` and `OperationsRealtimeEventsProvider`; the application composition root adapts the existing Core Data table-event stream to that contract.
- OperationsViewModel now consumes the Operations domain event provider, and `:feature:operations:operations-ui` no longer depends on `:core:data`.
- Existing table identifiers (`staff`, `activity_logs`), 200 ms debounce, refresh methods and OperationsRepository calls are unchanged. No backend contract or staff/activity behavior changed.
- Verification pending for the current main commit.

## 2026-12-14 — Supplier-to-shell navigation boundary repair (stage 9)

- CI after the Settings/Shell layout ownership changes exposed that SupplierManagementDialogs imported unused Settings ViewBinding classes and directly referenced the old Core UI `fragmentContainer` ID.
- Removed stale cross-feature Settings binding imports and replaced the direct FragmentTransaction/container dependency with a new `AdminNavigator.openSupplierDashboard(supplierId, backStackName)` contract.
- MainActivity implements the contract, applies the existing Dropship/Supplier role-access check, and opens the same SupplierDashboardFragment with the same back-stack name.
- Supplier UI no longer depends on a shell-owned view ID or constructs a shell transaction. Existing supplier dashboard behavior and fragment identity are retained.
- The first follow-up verification (Run #49216673637 / Run #166) identified two remaining references to shared Core UI drawables; those now use the explicit `CoreR` alias. Cumulative verification passed in Run #49217924059 on commit `329a56b8bf11b256b7ffb47c071aec68c5315d9c`.

## 2026-12-14 — Shell message action layout ownership (stage 8)

- Moved the custom `action_messages.xml` menu action layout from Core UI to Shell UI because it is referenced by the Shell-owned `top_admin_menu.xml` only.
- Preserved action view IDs, icon/badge structure, accessibility descriptions and visual attributes. Its shared icon, palette color and badge drawable remain in Core UI pending the complete shared-asset call-site audit.
- No message navigation, unread count or customer-chat behavior changed.
- Verification pending for the current main commit; device menu behavior remains pending.

## 2026-12-14 — Application shell UI resource ownership (stage 7)

- Moved `activity_main.xml`, `fragment_sections.xml`, `item_section_tile.xml`, `bottom_nav_menu.xml` and `top_admin_menu.xml` from `:core:ui` into `:feature:shell:shell-ui`.
- Enabled ViewBinding in Shell UI and updated MainActivity/SectionsFragment to use Shell UI generated bindings and ShellR for shell-owned menu/view IDs; shared palette colors continue to resolve from Core UI as CoreR.
- Preserved existing Activity/Fragment classes, component names, navigation destinations, menu item IDs, layout IDs, access checks, back-stack logic and visual XML contents.
- Core UI retains shared AdminNavigator, AdminToast, AdminUtils, shared palette/theme resources and generic row/list layouts.
- Verification pending for this exact commit. Runtime/device navigation and inset QA remain pending.

## 2026-12-14 — Settings UI resource ownership (stage 6)

- Moved `fragment_settings.xml`, `fragment_toggles.xml` and `section_settings_control_center.xml` from `:core:ui` into `:feature:settings:settings-ui`.
- Enabled ViewBinding for Settings UI and updated SettingsFragment, TogglesFragment and SettingsControlCenter resource/binding imports to the Settings UI namespace.
- Retained `ItemSimpleRowBinding` from Core UI because it is a reusable generic row, and retained `FragmentListWithFabBinding` in Core UI because it is not Settings-exclusive.
- Preserved XML contents, IDs, control definitions, click handlers, settings state ownership, persistence behavior and backend contracts.
- The first Settings layout extraction verification (Run #49216052167 / Run #160) exposed stale unused imports in Marketing UI; those imports were removed. A subsequent source scan also found the same stale imports in Supplier UI, which were removed during the Supplier navigation boundary repair. Cumulative verification passed in Run #49217924059 on commit `329a56b8bf11b256b7ffb47c071aec68c5315d9c`. Runtime/device and settings interaction QA remain pending.

## 2026-12-14 — Catalog image viewer ownership (stage 5)

- Audited `ProductImageViewer.kt` and `dialog_product_image.xml` as potential Catalog-owned resources, then attempted the move in commit `7a1717059dadffb924efb2a83684f4b2e6d7df25`.
- GitHub Actions Run #49215901026 (Run #159) exposed a real cross-feature dependency: `OrdersFragment` also instantiates `ProductImageViewer`, so moving it into Catalog UI breaks Orders UI compilation (`Unresolved reference ProductImageViewer`).
- Reverted that move in the current main commit and restored the viewer/layout to `:core:ui` as a shared UI component used by both Orders and Catalog. Removed the unnecessary Catalog-only OkHttp dependency.
- This is an intentional shared-component exception, not an incomplete feature extraction. Do not move the viewer into a single feature unless a stable shared image-viewer contract/module is introduced and both call sites are migrated.
- Verification of the corrective commit is pending. Image download/zoom device QA remains pending.

## 2026-12-14 — Nested application-shell migration

- Moved the application shell module from the feature root into `feature/shell/shell-ui`.
- Gradle project identity is now `:feature:shell:shell-ui`; the Android namespace and Kotlin packages remain unchanged to preserve generated resource/package references and component identities.
- Updated the app composition dependency, `settings.gradle.kts`, `ARCHITECTURE.md`, and this status document.
- This completes the nested directory convention for the application shell as well as the eleven business feature groups. `:app` remains the Android application/composition entry point; `:core:*` remains shared infrastructure, not a business feature.
- No runtime logic, Supabase contract, database schema, resource content, or navigation behavior was intentionally changed by this move.
- Verification: GitHub Actions Run #49215612962 (Run #158) completed successfully on main commit `324e19923f15dd7e595be44bbbf1707693b47253`; configured module tests and app compilation passed. The earlier Run #49215578335 failed because its workflow still invoked the old `:feature:admin-shell-ui` task; the workflow task path was corrected in the next commit and Run #158 passed. Device/backend behavior remains separately unverified.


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
| Dashboard | Done: DashboardRepository + DashboardDataSources are Dashboard-owned contracts | Done: DashboardViewModel and DashboardActivityLogViewModel own all Dashboard snapshots and refresh state | Done: Dashboard reads/refresh are isolated behind its own repository; navigation goes through AdminNavigator | Done: Dashboard stats, inventory/customer/financial display projections and realtime refresh are Dashboard-owned | Done: Dashboard data implementation depends only on Dashboard domain; app composition root adapts other feature contracts | Done at source/module boundary: Dashboard screen, stat cards and resources are feature-owned; CI and device/runtime/visual QA tracked separately |
| Finance | Done: `:feature:finance-domain` `FinanceRepository` | In progress: FinanceViewModel owns expense state | In progress: expense add/delete use FinanceRepository | In progress: expense list is feature-owned; dashboard finance summary remains a Dashboard concern | In progress: `SupabaseFinanceRepository` is directly composed in app; module test/compile tasks succeeded in main-branch Run #49206138110; runtime behavior remains unverified | Done for expense screen: FinanceFragment/FinanceViewModel live in `:feature:finance-ui`; dashboard finance summary remains shared |
| Orders | Done: `:feature:orders-domain` `OrdersRepository` | In progress: OrdersViewModel owns order state, filters and context | In progress: order status, notes, refund, delete, supplier fulfillment and courier commands use OrdersRepository | In progress: OrdersFragment and RefundManagementFragment use feature-owned order state; verify all realtime and role-specific edge cases | In progress: `SupabaseOrdersRepository` is directly composed in app; module verification passed in Run #49206138110; runtime behavior remains unverified | In progress: primary Orders and refund request screens now live in `:feature:orders-ui`; module test/compile tasks succeeded in main-branch Run #49206138110; device behavior remains unverified |
| Catalog | Done: `:feature:catalog-domain` `CatalogRepository` | In progress: CatalogViewModel owns product/category state, supplier context and product filters | In progress: product CRUD/stock/image/category-review and category CRUD commands route through CatalogRepository | In progress: product and category list/search state are feature-owned | In progress: `SupabaseCatalogRepository` composes `SupplierRepository` at the app boundary; Catalog UI has no Supplier domain dependency; module verification passed in Run #49206138110; runtime behavior remains unverified | In progress: ProductsFragment and the new CategoryManagementFragment are in `:feature:catalog-ui`; category route is rewired and module tests/app compile passed in Run #49206138110; device behavior remains unverified |
| Supplier | Done: `:feature:supplier-domain` `SupplierRepository` | In progress: SupplierViewModel owns supplier/product/order/sync run/event state | In progress: supplier CRUD, settlement, COD, adjustment, remittance and sync commands route through SupplierRepository | In progress: core supplier/sync state is feature-owned; confirm remaining route/realtime coverage | In progress: `SupabaseSupplierRepository` is directly composed in app; module verification passed in Run #49206138110; runtime behavior remains unverified | In progress: supplier UI module exists; shared navigation and management presentation need final audit |
| Inventory | Done: `:feature:inventory-domain` `InventoryRepository` | In progress: InventoryViewModel owns product selection state | In progress: own inventory summary, purchases and stock adjustments use InventoryRepository | In progress: product selector is sourced from CatalogRepository; refresh/realtime coverage needs final audit | In progress: `SupabaseInventoryRepository` composes `CatalogRepository` at the app boundary; Inventory UI has no Catalog domain dependency; module verification passed in Run #49206138110; runtime behavior remains unverified | In progress: OwnInventoryFragment is feature-owned; remaining route/device verification pending; module tests/app compile passed in Run #49206138110 |
| Settings | Done: `:feature:settings:settings-domain` `SettingsRepository` | In progress: `SettingsViewModel` owns settings/toggle StateFlows in `:feature:settings:settings-ui`; module test/compile tasks succeeded in main-branch Run #49206138110; runtime behavior remains unverified | In progress: writes use the feature repository; legacy task/refresh feedback remains | In progress: SettingsViewModel consumes a settings-owned control-center snapshot; cross-feature aggregation is composed in settings-data | In progress: direct `SupabaseSettingsRepository` added; module test/compile tasks succeeded in main-branch Run #49167308379; runtime behavior remains unverified | In progress: SettingsFragment, TogglesFragment and SettingsControlCenter now live in `:feature:settings:settings-ui`; source boundary moved and module test/compile tasks succeeded in main-branch Run #49167308379; runtime behavior remains unverified |
| Marketing | Done: `:feature:marketing-domain` `MarketingRepository` | In progress: MarketingViewModel in `:feature:marketing-ui` owns banner/ad/coupon/bundle and form-context state | In progress: campaign, coupon, bundle and home-offer commands use Marketing/Settings repositories | In progress: marketing list and form context are feature-owned | In progress: `:feature:marketing-data` implements Supabase access and composes Catalog/Settings contracts; Marketing UI depends only on Marketing domain; module verification passed in Run #49206138110; runtime behavior remains unverified | In progress: MarketingManagementFragment and forms now live in `:feature:marketing-ui`; module tests/app compile passed in Run #49206138110; device behavior remains unverified |
| Customers / Communications | Done: `:feature:customer-domain` `CustomerRepository` | In progress: CustomerViewModel owns customer, review, chat, order and product snapshots | In progress: block, review reply/delete, chat read/send and auto-welcome commands use CustomerRepository | In progress: customer/review/chat lists are feature-owned; verify all realtime and role-specific edge cases | In progress: `SupabaseCustomerRepository` is directly composed in app; module verification passed in Run #49206138110; runtime behavior remains unverified | In progress: CustomerListFragment is feature-owned in `:feature:customer-ui`; final route/device verification pending |
| Staff / Operations | Done: `:feature:operations-domain` `OperationsRepository` | In progress: `OperationsViewModel` in `:feature:operations-ui` owns Staff/Activity screen state; `DashboardActivityLogViewModel` in `:feature:dashboard-ui` owns the Dashboard recent-activity snapshot via DashboardRepository; module tests/app compile passed in Run #49206138110 | In progress: Staff create/edit/block/unblock now run through the Operations-owned screen and ViewModel | In progress: Staff/Activity UI and state live in `:feature:operations-ui`; Dashboard recent activity now uses its own ViewModel rather than `AdminViewModel.logs` | In progress: `:feature:operations-data` implements staff and activity-log access; module verification passed in Run #49206138110; runtime behavior remains unverified | Done: dedicated OperationsListFragment owns both routes; management-ui no longer owns Staff/Activity screens or depends on operations-ui |
| Authentication | Done: `:feature:auth-domain` `AuthRepository` | Done: `AuthViewModel` in `:feature:auth-ui` owns session verification and sign-out calls | Done: LoginActivity routes credential login and existing-session verification through AuthViewModel; MainActivity logout also uses AuthViewModel | Done: authentication verification is feature-owned; shell retains only navigation and display state | Done: `SupabaseAuthRepository` in `:feature:auth-data` directly implements the feature contract and is composed by `MMBazaarAdminApp` | Done: LoginActivity is wired to AuthViewModel; biometric and existing-session behavior retained |

## Cross-cutting migration status

| Workstream | Status | Evidence / remaining work |
|---|---|---|
| Feature repository contracts | Done at source level | Each feature domain exposes its own `*RepositoryProvider`; the global `FeatureRepositoryOwner` and `:core:feature-contracts` module are retired. `MMBazaarAdminApp` is the only composition root. `core:ui` no longer depends on Catalog domain. |
| Compatibility adapters | Done | `:data:repository` and its `LegacyFeatureRepositoryAdapters` were removed after feature ViewModels and screen commands moved to their owning repositories. |
| Feature-owned ViewModels | In progress | All feature ViewModels now resolve repositories through only their own domain provider interface; remaining work is route/state audit and UI verification. |
| Management UI organization | Done for all currently exposed sections | Orders/refunds, Catalog/products/categories, Marketing, Settings, Customer, Supplier, Inventory and Operations screens are routed to their owning feature UI modules. SectionsFragment is moved to `:feature:shell:shell-ui`; the generic management-ui module is retired. Dashboard data is feature-owned, with remaining auth/role/navigation state tracked separately. |
| Navigation boundary | Done at source level; runtime not verified | `AdminNavigator` is the single navigation contract; MainActivity is its only implementation and owns feature-fragment creation, search handoff and section access checks. SectionsFragment and Dashboard search delegate through the contract. Back-stack/device behavior remains unverified. |
| Removal of legacy `AdminViewModel` | Done | Replaced AdminViewModel with AdminSessionViewModel for shell identity/role, authorization and feedback only. Realtime transport is now started/stopped by MainActivity; feature lists, queries, repositories and refresh orchestration are all feature-owned. |
| Removal of legacy `AdminRepository` | Done | Removed the `:data:repository` module, monolithic AdminRepository, legacy adapters and duplicate data-layer contracts. App runtime modules now depend on feature-owned repository implementations. |
| Toast feedback | Done at source level | Shared AdminToast uses Material Snackbar and semantic success/error palette resources; all 11 identified native Toast call sites across Catalog, Customer, Finance, Marketing, Orders, Settings and Supplier now delegate to it. Runtime display is not device-verified. |
| Grid and form presentation | In progress / visual QA pending | Shared Material3 card, product/order/section tile, form field, dialog and section layouts already use the MM Bazaar palette; no reference-device screenshot review or full interaction QA has been performed. |
| Automated verification | Latest main-branch build and module verification successful; broader QA pending | One-time owner-requested build Run #49206138110 on commit `2da4474028992dcc654490ee8d24a1bf713ebea5` completed all configured module test tasks, `:app:compileDebugKotlin`, `assembleDebug`, APK rename and artifact upload. The new access-control tests passed. Modules with `NO-SOURCE` still have no unit tests. This is not proof of device/runtime, backend integration or visual QA. |
| APK/device verification | APK build done; device verification pending | `MM-ADMIN.apk` was successfully assembled and uploaded as artifact `16714528756` in Run #49206138110 (14,631,051 bytes inside the artifact ZIP). Physical-device install, runtime and screenshot QA remain outstanding. |

## Required migration sequence

1. Map each screen's current state, query, command, refresh and realtime dependencies before moving code.
2. Extract one feature at a time: repository implementation, state/query ownership, ViewModel, then screen wiring.
3. Keep Supabase table names, RPC names/signatures, payload keys, serialization fields, cache behavior, role checks, settlement/accounting rules and user-visible behavior unchanged unless a separately reviewed bug fix is explicitly intended.
4. Remove each legacy adapter only after all call sites for that feature use its independent implementation.
5. Move remaining management section/dialog presentation into clear feature-owned packages or Gradle modules where the dependency graph supports it. Avoid creating modules solely for cosmetic separation.
6. Recheck module dependencies and imports after each extraction.
7. Run the repository's manual **Verify MM Bazaar Admin Modules** workflow, resolve failures, and record the actual run result here.
8. After successful verification and regression review, commit the completed work directly to `main` and record the exact commit/run result here.

## Compatibility and safety notes

- The current feature ViewModels are a staged command boundary, not proof of complete feature isolation.
- The former `Legacy*Repository` adapters and monolithic `AdminRepository` have been removed from the active project graph. Preserve the feature-owned Supabase implementations as the source of truth.
- `AdminSessionViewModel` is the shell-only owner for admin identity/role, access policy and feedback; it must not regain feature data state or repository orchestration.
- Do not change database schema, Supabase RPC contracts, RLS behavior, order status semantics, supplier settlement formulas, serialized model field names or cache keys as incidental refactoring.
- PR #43 was merged into `main` on 2026-12-13 (merge commit `d3e38c82abbccfeed5b0ebb9f3bb4ac9ebf2cb11`). Follow-up fixes and migration work must be committed directly to `main`; do not create a side branch or PR.
- The regular APK workflow remains manual-only. The owner-requested one-time build Run #49206138110 completed successfully through a temporary workflow, which was removed from `main` after artifact upload.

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
  customer/{customer-ui,customer-domain,customer-data}/
  settings/{settings-ui,settings-domain,settings-data}/
  auth/{auth-ui,auth-domain,auth-data}/
  marketing/{marketing-ui,marketing-domain,marketing-data}/
  operations/{operations-ui,operations-domain,operations-data}/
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
The latest migration retires `:feature:management-ui` and `:data:repository`, removes the monolithic `AdminRepository` and `AdminViewModel`, and adds feature-owned Marketing and Authentication modules. All eleven feature groups now use nested feature directories and nested Gradle project paths. Feature UI modules own the currently exposed section screens, and the shell session ViewModel is limited to identity, role/access policy and feedback.

Remaining architecture gaps are narrower but still material: Dashboard remains a flat `:feature:dashboard-ui` module without a dedicated dashboard-data module; some cross-feature domain contracts are consumed by Dashboard for aggregate summaries; navigation still uses shared shell contracts; and several feature ViewModels are staged rather than fully audited for all realtime, role-specific and edge-case behavior. The nested feature directory layout is now reflected in Gradle project paths for all eleven feature groups. The shell is now nested at `:feature:shell:shell-ui`; UI-only is intentional because it coordinates navigation rather than owning a business domain.

These are target-state requirements, not claims that the migration is complete. Preserve the existing backend and UI behavior while closing the remaining boundaries.

## Mandatory handoff and continuity protocol (for every contributor / AI agent)

**This document is the single source of truth for continuing the migration.** Any person or AI agent joining later must read this file first, then inspect the current branch/PR and verify the repository state before changing code. A handoff message such as "Continue the MM-Bazaar feature migration; read `FEATURE_MIGRATION_STATUS.md` first" must be sufficient to resume without asking the previous contributor to repeat the plan.

### Non-negotiable rule: update this file before ending a work session

Every contributor MUST update `FEATURE_MIGRATION_STATUS.md` in the same branch/PR after making changes and before handing work over. This applies regardless of how many people or agents take turns. Never leave progress only in chat, commit messages, TODO comments, or memory.

For every work session, record:
- Date/time (UTC), contributor/agent label, branch, PR number and latest commit SHA.
- Exact files/modules changed and what changed in each.
- Completed work, in-progress work, pending work and anything deliberately not changed.
- Dependency/API decisions, including new interfaces, module edges, wiring and cross-feature contracts.
- Verification actually performed, exact commands/workflow run, result and relevant run/commit link. If not run, explicitly write **Not run**. Never imply compilation or tests passed without evidence.
- Known risks, blockers, unresolved questions and the precise next action.
- Any change to the target architecture or acceptance criteria, with the reason. Do not silently rewrite the plan.

### Required update format

Append a dated entry under **Work log / Handoff history** using this template:

```markdown
### YYYY-MM-DD | Contributor: <label>
- Branch / PR: <branch> / #<number>
- Starting commit: <sha>
- Ending commit: <sha> (or "no code commit")
- Scope: <feature/module>
- Changed files:
  - `path/to/file` — <specific change>
- Completed:
  - <verifiable result>
- In progress:
  - <partial work and remaining part>
- Pending / not changed:
  - <explicitly list>
- Architecture / dependency decisions:
  - <interfaces, module edges, event contracts, wiring>
- Verification:
  - <command/workflow and exact result, or "Not run">
- Risks / blockers:
  - <known issue, or "None identified">
- Next action:
  1. <single concrete next step>
- Handoff note:
  - <anything the next contributor must know before editing>
```

### Resume procedure for a new contributor

1. Read this entire document, especially target architecture, acceptance criteria, latest status tables and the last two work-log entries.
2. Inspect the repository's current branch, PR state and latest commit. Do not assume the branch or SHA in an old log entry is still current.
3. Compare the actual source tree with the documented status. If code and document disagree, verify the code and correct this document before proceeding.
4. Check the latest unfinished **Next action** and continue from that point. Do not redo completed work unless verification reveals a regression or the log is inaccurate.
5. Before changing a feature, inspect its current UI state/query/command/refresh/realtime flow and all affected Gradle dependencies. Make small, focused, reviewable changes.
6. After each coherent change, update the feature status table and append a work-log entry in this file, then commit the code and documentation together where practical.
7. If blocked, record the exact blocker, evidence gathered, attempted approaches and the smallest next action. Do not silently skip the task or restart the migration from scratch.

### Shared rules across contributor handoffs

- Preserve the accepted feature-first target structure and dependency inversion rules above.
- Never call another feature's data module from UI, domain or another feature's data implementation. Collaborate through exported domain contracts or stable event contracts.
- Preserve Supabase schemas, table/RPC names and signatures, payload keys, serialization, RLS/role checks, cache semantics, accounting and settlement behavior unless an explicitly reviewed change requires otherwise.
- Preserve existing screen behavior, IDs and navigation while moving ownership.
- Do not mark work Done until source changes and required verification are evidenced. Keep **Not verified** separate from **Done**.
- Do not report guessed percentages. Use feature-level deliverables and evidence.
- Keep PR #43 Draft until migration and verification criteria are satisfied. Do not merge or build an APK without explicit user authorization.
- If a contributor changes the architecture, scope, or safety constraints, document the rationale and impact here before continuing.

**Handoff completion condition:** A work session is not considered handed off until this file contains an accurate entry describing the ending repository state and the exact next action. The next contributor should be able to continue from this document and the repository alone, without relying on the previous chat.

## Work log / Handoff history

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43
- Starting commit: `2ed7e66ccd4efc8e05c0cf41669fc5d8ca4aac83`
- Ending commit: `8abfcf4680578dca496b8b7880f799b0e5250560`
- Scope: Architecture documentation and contributor handoff continuity.
- Changed files:
  - `FEATURE_MIGRATION_STATUS.md` — added the mandatory read-first rule, single-source-of-truth policy, per-session update requirement, standard work-log template, resume procedure, shared safety rules and handoff completion condition.
- Completed:
  - Documented that every new contributor/AI agent must read this file before work.
  - Required every contributor to record complete progress, changed files, decisions, verification, blockers and exact next action in this file before handing off.
  - Added a repeatable resume procedure so work continues from the latest verified state instead of restarting.
- In progress:
  - Actual source migration to the feature-first Gradle layout and independent feature data implementations.
- Pending / not changed:
  - No Kotlin source files or Gradle module definitions changed in this session.
  - No finance-ui/customer-ui modules created yet.
  - No cross-feature domain contracts or data-layer extraction implemented in this session.
- Architecture / dependency decisions:
  - Accepted feature-first target structure and domain-only cross-feature communication remain the governing requirements.
  - `FEATURE_MIGRATION_STATUS.md` is the canonical handoff record for all future contributors.
- Verification:
  - GitHub file update completed and the resulting file was fetched successfully.
  - Gradle compilation/tests: **Not run**.
  - APK build/device verification: **Not run**.
- Risks / blockers:
  - The source migration is still incomplete; existing compatibility adapters delegate to legacy `AdminRepository`.
  - The current repository layout still contains shared/flat UI modules. This entry records documentation work only, not code migration.
- Next action:
  1. Inspect current source dependencies and move the existing ViewModels into their owning feature UI module/package without changing behavior; update the status table and this work log with the exact files and evidence.
- Handoff note:
  - Resume by reading this document, checking the latest PR #43 head/branch state, then continue from the next action above. Do not repeat the documentation work or assume any unverified build status.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43
- Starting commit: `8abfcf4680578dca496b8b7880f799b0e5250560`
- Ending commit: <to be recorded by this documentation commit>
- Scope: Initial source/dependency audit for feature ViewModel ownership.
- Changed files:
  - `FEATURE_MIGRATION_STATUS.md` — corrected the previous handoff's ending SHA and recorded verified source/dependency findings.
- Completed:
  - Verified PR #43 is still open, Draft, and points to `8abfcf4680578dca496b8b7880f799b0e5250560`.
  - Re-read the migration plan and inspected `settings.gradle.kts`, Dashboard UI, Management UI, FinanceViewModel, CustomerViewModel, FinanceRepository, CustomerRepository and their domain Gradle scripts.
  - Confirmed FinanceViewModel is currently compiled in dashboard-ui and directly used by DashboardFragment through `activityViewModels()`; it constructs LegacyFinanceRepository/AdminRepository itself.
  - Confirmed CustomerViewModel is currently compiled in management-ui and also constructs LegacyCustomerRepository/AdminRepository itself.
  - Confirmed FinanceRepository and CustomerRepository contracts currently live under `data/repository`, not their feature domain modules. Their signatures also expose core model types, so moving them requires checking model ownership and all adapter/consumer edges.
  - Confirmed settings.gradle.kts still includes flat UI modules and no dedicated finance-ui/customer-ui modules.
- In progress:
  - Mapping screen construction, dependency injection/manual ViewModel factory paths, domain contract ownership and all consumers before module relocation.
- Pending / not changed:
  - No Kotlin source or Gradle files changed in this audit step.
  - No new UI/data modules created; no ViewModel moved.
  - No backend, Supabase, serialization, cache, accounting or UI behavior changed.
- Architecture / dependency decisions:
  - Do not add dashboard-ui -> finance-ui or management-ui -> customer-ui merely to make the ViewModel class visible; that would create cross-feature UI coupling contrary to the accepted dependency rules.
  - Relocation must be paired with a stable domain-level action contract and composition-root wiring, or a screen ownership move, after all call sites and lifecycle scopes are mapped.
  - Feature repository interfaces must move to their owning domain module only after confirming all referenced model types are available from core:model and adapters can implement the relocated interfaces without reverse dependencies.
- Verification:
  - GitHub PR metadata and branch head fetched successfully.
  - Source files and recursive repository tree fetched successfully.
  - Gradle compilation/tests: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - Existing ViewModels instantiate legacy repositories directly, and DashboardFragment/Management UI currently own their construction/lifecycle access. A naive file move would break module visibility or introduce forbidden cross-feature UI dependencies.
  - No compile/test evidence exists for the current PR head.
- Next action:
  1. Trace every construction/reference of FinanceViewModel and CustomerViewModel, then define feature-domain action contracts and composition-root wiring before moving either class.
- Handoff note:
  - This is an audit-only commit. Continue from the exact call-site/dependency trace; do not repeat the initial audit or perform a cosmetic module move.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43
- Starting commit: `648fb3c9c45e269ad1597a4610cb8fb6f976615f`
- Ending commit: <recorded by the final status-document commit>
- Scope: Establish Finance and Customer feature-owned domain repository contracts and bind compatibility adapters to them.
- Changed files:
  - `feature/finance-domain/src/main/kotlin/com/mmbazaar/admin/domain/finance/FinanceRepository.kt` — added feature-owned finance contract.
  - `feature/customer-domain/src/main/kotlin/com/mmbazaar/admin/domain/customer/CustomerRepository.kt` — added feature-owned customer/reviews/chat contract.
  - `data/repository/src/main/java/com/mmbazaar/admin/data/repository/LegacyFeatureRepositoryAdapters.kt` — legacy Finance and Customer adapters now implement the feature-owned contracts.
  - `data/repository/build.gradle.kts` — added dependencies on finance-domain and customer-domain.
  - `feature/dashboard-ui/src/main/java/com/mmbazaar/admin/ui/dashboard/FinanceViewModel.kt` — consumes the finance-domain contract type.
  - `feature/management-ui/src/main/java/com/mmbazaar/admin/ui/customers/CustomerViewModel.kt` — consumes the customer-domain contract type.
  - `FEATURE_MIGRATION_STATUS.md` — this work log.
- Completed:
  - FinanceRepository contract now has an owning package/module in finance-domain.
  - CustomerRepository contract now has an owning package/module in customer-domain.
  - Legacy adapters implement those domain-owned contracts; backend calls still delegate to the existing AdminRepository, preserving the current backend implementation.
  - FinanceViewModel and CustomerViewModel now type against feature-domain interfaces rather than data/repository contract interfaces.
  - Added the required Gradle project edges from data/repository to the two domain modules.
- In progress:
  - Remove direct AdminRepository construction from feature ViewModels by moving adapter construction into a composition root/factory.
  - Create dedicated Finance and Customer UI modules and relocate their screens/ViewModels only after wiring is ready.
  - Extract independent feature data implementations from the legacy AdminRepository.
- Pending / not changed:
  - The old compatibility interfaces under `data/repository/contracts` remain in place temporarily for source compatibility and other call sites; they are no longer the declared types of these two ViewModels or the legacy adapters.
  - FinanceViewModel remains in dashboard-ui and CustomerViewModel remains in management-ui pending screen ownership and lifecycle migration.
  - No Supabase query, table/RPC name, payload, serialization, cache, accounting, role-check, navigation or visible UI behavior was intentionally changed.
- Verification:
  - GitHub writes succeeded for all six source/build changes.
  - The resulting source and Gradle files were not compiled in this session.
  - Gradle tests/build: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - ViewModels still instantiate Legacy*Repository and AdminRepository directly; composition-root injection remains necessary before the data implementation can be independently replaced.
  - Finance/customer domain contracts currently reference data model classes from `:core:model`; this is consistent with the existing domain modules' current core:model dependency but the model package naming is legacy and can be cleaned only as a separate safe migration.
- Next action:
  1. Trace the app's ViewModel construction/factory and dependency wiring, then inject feature repositories from the composition root so feature ViewModels no longer construct AdminRepository/SupabaseClient.
  2. Keep Finance and Customer UI modules as a separate follow-on step; do not create cross-feature UI dependencies to shortcut the move.
- Handoff note:
  - Continue from commit `7462b24a12d1e6695e8d5fbb047d9acb927de1b6` plus this status update. The contract ownership step is implemented, but compilation remains unverified.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43
- Starting commit: `5e32008e745dacbd328c18af35cd63e9eced7f3c`
- Ending commit: <recorded by this status-document commit>
- Scope: Trace current ViewModel construction and app composition wiring after domain-contract extraction.
- Changed files:  - `FEATURE_MIGRATION_STATUS.md` — recorded the verified construction/lifecycle findings and refined the next migration step.- Completed:
  - Inspected `feature/admin-shell-ui/.../MainActivity.kt`, `feature/admin-shell-ui/build.gradle.kts`, and `core/state/.../AdminViewModel.kt`.
  - Confirmed the app currently uses Android's default `by viewModels()` factory for AdminViewModel and `activityViewModels()` in feature fragments for FinanceViewModel/CustomerViewModel.
  - Confirmed no custom ViewModelFactory or dependency injection/composition provider exists in the app shell.
  - Confirmed MainActivity owns AdminViewModel, starts the shared sync/realtime lifecycle, and feature ViewModels independently instantiate SupabaseClient + AdminRepository.
  - Confirmed admin-shell-ui already depends on feature UI modules and data/repository, while dashboard-ui and management-ui also depend directly on data/repository. Moving factories into admin-shell-ui would create a reverse dependency from feature UI to shell, so that is not a valid composition location.
- In progress:
  - Select a composition root accessible without introducing a feature-to-shell dependency; then inject repositories into feature ViewModels and preserve activity-scoped lifecycle behavior.
- Pending:
  - No additional Kotlin/Gradle files changed in this trace step.
  - No custom factory/provider has been implemented yet.
- Verification:
  - MainActivity, AdminViewModel, and module dependency files fetched and inspected from the current branch.
  - Gradle compilation/tests: **Not run**.
  - APK/device verification: **Not run**.
- Architecture decision:
  - Do not place feature repository construction in admin-shell-ui if feature fragments need to call it; that creates a dependency cycle.
  - The composition boundary must be a lower-level shared module or an application-level provider passed through a stable factory contract. Keep feature UI unaware of another feature's data implementation.
- Next action:
  1. Inspect `core/state/build.gradle.kts`, `core/state` package boundaries, and existing application class/manifest to choose the lowest safe composition module.
  2. Add repository provider/factory wiring there, then remove direct SupabaseClient/AdminRepository construction from FinanceViewModel and CustomerViewModel without changing their activity scope.
- Handoff note:
  - Continue from the verified default-factory/no-DI finding. Do not re-audit MainActivity or invent a shell-to-feature dependency.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43
- Starting commit: `1eae0456551ab1a3725f9cde22bfbf83a363f723`
- Ending commit: <recorded by this status-document commit>
- Scope: Add application composition-root injection for Finance and Customer feature repositories.
- Changed files:
  - `core/state/src/main/java/com/mmbazaar/admin/ui/FeatureRepositoryOwner.kt` — added the shared application-to-feature repository contract.
  - `core/state/build.gradle.kts` — added Finance and Customer domain dependencies for the contract types.
  - `app/build.gradle.kts` — added direct composition-root dependencies.
  - `app/src/main/java/com/mmbazaar/admin/MMBazaarAdminApp.kt` — application now lazily provides feature repositories backed by the existing legacy adapters.
  - `feature/dashboard-ui/src/main/java/com/mmbazaar/admin/ui/dashboard/FinanceViewModel.kt` — now receives FinanceRepository from the Application contract.
  - `feature/management-ui/src/main/java/com/mmbazaar/admin/ui/customers/CustomerViewModel.kt` — now receives CustomerRepository from the Application contract.
  - `FEATURE_MIGRATION_STATUS.md` — this work log.
- Completed:
  - Added an application composition contract in core/state, below feature UI and app shell, avoiding a feature-ui -> admin-shell-ui dependency.
  - MMBazaarAdminApp implements the contract and lazily creates Finance and Customer legacy adapters.
  - FinanceViewModel and CustomerViewModel no longer construct SupabaseClient, AdminRepository, or Legacy*Repository directly.
  - Existing Android activityViewModels()/default ViewModel lifecycle remains unchanged.
  - Separate AdminRepository/SupabaseClient instances are retained for Finance and Customer, matching the prior per-ViewModel construction pattern and avoiding unintended shared repository state.
- In progress:
  - Move Finance and Customer screens/ViewModels into dedicated feature UI modules once module wiring and resource ownership are mapped.
  - Replace legacy adapters with independent feature data implementations in later slices.
- Pending / not changed:
  - LegacyFinanceRepository and LegacyCustomerRepository still delegate to AdminRepository; this step changes construction ownership, not backend implementation.
  - No Finance/Customer UI module has been created yet.
  - No Supabase query, table/RPC name, payload, serialization, cache, accounting, role-check, navigation or visible UI behavior was intentionally changed.
- Verification:
  - GitHub source and Gradle file writes succeeded.
  - App manifest was inspected and confirms `MMBazaarAdminApp` is the configured Application class.
  - Gradle compilation/tests: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - The new dependency and Kotlin source wiring has not yet been compile-verified. Verify before continuing with further module moves.
  - Any alternate test Application must implement FeatureRepositoryOwner when instantiating these ViewModels.
- Next action:
  1. Inspect and map Finance/Customer screen resource and navigation ownership, then create dedicated `:feature:finance-ui` and `:feature:customer-ui` modules and relocate the respective ViewModels/screens with minimal import/resource changes.
  2. Keep the current legacy adapters as compatibility implementations until dedicated feature data modules are ready.
- Handoff note:
  - Continue from the application composition-root implementation at commit `051a090a83133cea8074819bc1ae44cdae70b041`. Compile verification is still pending and must not be claimed.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43
- Starting commit: `1ccc6c94a56cb70e4845f5b9b48402020fcb1454`
- Ending commit: recorded by this status update.
- Scope: Create dedicated Finance and Customer UI modules and relocate their ViewModels.
- Changed files:
  - `feature/finance-ui/build.gradle.kts` and `FinanceViewModel.kt` — created the Finance UI module and moved FinanceViewModel into its owning package.
  - `feature/customer-ui/build.gradle.kts` and `CustomerViewModel.kt` — created the Customer UI module and moved CustomerViewModel into its owning package.
  - `settings.gradle.kts` — registered both modules.
  - `feature/dashboard-ui/build.gradle.kts` and `DashboardFragment.kt` — wired Finance UI module and updated the ViewModel import.
  - `feature/management-ui/build.gradle.kts` — wired Customer UI module; existing package reference remains source-compatible.
  - Removed the former ViewModel source files from dashboard-ui and management-ui.
- Completed:
  - Dedicated `:feature:finance-ui` and `:feature:customer-ui` Gradle modules now exist.
  - FinanceViewModel and CustomerViewModel source ownership is now in the corresponding feature UI modules.
  - Existing Application-provided repository contracts and activity-scoped ViewModel usage are preserved.
- In progress:
  - Extract Customer screen/dialog ownership from the mixed ManagementListFragment and split Dashboard finance presentation responsibilities from dashboard-owned analytics.
- Pending / not changed:
  - The customer management list and communication dialogs remain in management-ui; only the CustomerViewModel has moved.
  - Finance expense controls remain embedded in DashboardFragment; only FinanceViewModel has moved.
  - Legacy adapters still delegate to AdminRepository.
- Architecture / dependency decisions:
  - dashboard-ui and management-ui temporarily depend on their feature-owned UI module to retain the existing activityViewModels() call sites without changing behavior. This is an interim migration edge, not the final feature-isolated screen composition.
- Verification:
  - GitHub source/build file writes and old-file deletions completed.
  - Gradle compilation/tests: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - New Gradle modules and dependency edges remain uncompiled; Android Gradle Plugin/module configuration must be verified.
- Next action:
  1. Extract customer-owned screens/dialogs out of ManagementListFragment and move the actual customer UI into customer-ui, then remove management-ui -> customer-ui dependency.
- Handoff note:
  - Continue from the current branch head. Do not claim build success until Gradle verification has actually run.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `3820bbe5bd1d70c332be8fcca2bf372cd307e8eb`
- Ending commit: recorded by this status-document commit.
- Scope: Customer screen ownership and navigation/dependency audit following the dedicated UI module handoff.
- Changed files:
  - `FEATURE_MIGRATION_STATUS.md` — recorded the verified current branch/PR state, corrected the actual scope of the previous UI-module step, and documented the concrete screen extraction boundary and blockers below.
- Completed:
  - Re-read this entire handoff document before editing and verified the live branch ref points to `3820bbe5bd1d70c332be8fcca2bf372cd307e8eb`.
  - Verified PR #43 is open, Draft, targets `main`, and uses `refactor/supplier-domain` as its head branch.
  - Verified `:feature:customer-ui` and `:feature:finance-ui` already exist and are registered in `settings.gradle.kts`; their ViewModels are already in their respective source sets. The prior handoff's “create modules and move ViewModels” work is therefore complete as a source change, but remains uncompiled.
  - Traced Customer screen ownership: `SectionsFragment` opens section keys through `AdminNavigator.openSection(key)`; `ManagementListFragment` is the generic list screen for customer keys `users`, `reviews`, and `chats`, as well as refunds, supplier, catalog/marketing and staff sections.
  - Confirmed customer rows currently combine `AdminViewModel` state flows (`users`, `orders`, `reviews`, `chats`, `products`) with `CustomerViewModel` commands. Guest customer rows are synthesized from orders; review labels join product data; customer-order details use the shared orders flow; chat polling uses CustomerViewModel.
  - Confirmed `CustomerCommunicationDialogs.kt` is not a customer-only file: it also contains the staff creation dialog and calls generic ManagementListFragment helper methods. Moving it wholesale would incorrectly move staff UI into Customer.
  - Confirmed `:feature:management-ui` currently depends on `:feature:customer-ui` solely to resolve CustomerViewModel, while Customer UI module currently contains only that ViewModel. This is an interim UI-to-UI dependency and does not meet the final dependency rule.
  - Confirmed customer screen layout and generated binding imports currently come from the shared presentation resource module (`com.mmbazaar.admin.presentation.R`, `FragmentListWithFabBinding`, `ItemSimpleRowBinding`), so moving the fragment requires an explicit resource ownership/wiring decision rather than a Kotlin file move alone.
- In progress:
  - Customer UI screen extraction. The feature-owned ViewModel is in customer-ui, but the actual users/reviews/chats screen, list adapter, dialogs and navigation are still in generic management-ui.
- Pending / not changed:
  - No Kotlin source, Gradle dependency or navigation code was changed in this audit slice; no behavior or backend contract was altered.
  - Finance expense presentation remains in DashboardFragment; Finance UI module currently contains only FinanceViewModel.
  - Independent Customer/Finance data modules and removal of legacy AdminRepository delegation remain pending.
- Architecture / dependency decisions:
  - Do not move `ManagementListFragment` or `CustomerCommunicationDialogs.kt` wholesale: both contain non-customer responsibilities.
  - Do not add a customer-ui -> management-ui or customer-ui -> admin-shell-ui edge. Customer UI must own its screen and adapter, and request navigation through the existing stable navigation boundary.
  - Before extracting the customer screen, introduce a customer-specific list/query boundary for the customer-owned state currently read from AdminViewModel, or explicitly retain only a domain-level shared read contract. Do not let customer-ui depend on another feature's UI module or data implementation.
  - Preserve the existing generic ManagementListFragment route for refunds, dropship, bundles, categories, banners, ads, coupons, activity and staff while routing only users/reviews/chats to the customer-owned screen.
- Verification:
  - Read the complete `FEATURE_MIGRATION_STATUS.md`, fetched the current branch ref, PR #43 metadata, recursive source tree, and the relevant Kotlin/Gradle/navigation files from the live branch.
  - GitHub source reads succeeded.
  - Gradle compilation/tests: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - Customer UI module currently lacks the actual screen and has only a ViewModel; management-ui -> customer-ui is an interim dependency that must be removed.
  - Customer list rendering is coupled to AdminViewModel-owned shared state and presentation resources. Moving it without first defining a query/state boundary would either preserve an invalid dependency or silently change refresh/data behavior.
  - Finance UI has the same incomplete screen-ownership issue: only FinanceViewModel moved; expense controls remain in DashboardFragment.
- Next action:
  1. Inspect `AdminViewModel` customer state/query/refresh/realtime ownership and the presentation module's resource ownership; then add a customer-domain read contract plus application composition implementation for customer list data, and extract only the users/reviews/chats screen, adapter and customer dialogs into `:feature:customer-ui`. Rewire `AdminNavigator`/MainActivity to route those three keys to the customer fragment, preserve all other generic management keys, and remove `:feature:management-ui -> :feature:customer-ui`.
- Handoff note:
  - The live branch head at session start was `3820bbe5bd1d70c332be8fcca2bf372cd307e8eb`. Do not redo the Finance/Customer ViewModel module moves. Continue from customer query/state and resource ownership, not from a cosmetic fragment relocation. Keep PR #43 Draft; do not build APK or merge without explicit authorization.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `e2e85b44d255a7272378f308fb61e0ce8723819e`
- Ending commit: recorded by this handoff-document commit.
- Scope: Move Customer-owned list state loading behind the Customer feature ViewModel, reducing its dependency on the legacy AdminViewModel before screen extraction.
- Changed files:
  - `feature/customer-ui/src/main/java/com/mmbazaar/admin/ui/customers/CustomerViewModel.kt` — added feature-owned StateFlows for users, reviews and chats; added parallel refresh and individual refresh operations; retained existing customer commands.
  - `feature/customer-ui/build.gradle.kts` — added the Android coroutines dependency required by the ViewModel's parallel loading.
  - `FEATURE_MIGRATION_STATUS.md` — documented this implementation slice and next handoff.
- Completed:
  - CustomerViewModel now owns observable state for customer users, reviews and chats, and can load these datasets through CustomerRepository without reading AdminViewModel.
  - `refreshCustomerData()` requests users, reviews and chats concurrently; individual refresh methods are also available for pull-to-refresh and post-action refresh.
  - Existing command methods and repository composition contract remain unchanged.
- In progress:
  - Customer screen extraction remains pending. The generic ManagementListFragment still renders the three customer routes and currently collects legacy AdminViewModel flows.
- Pending / not changed:
  - Guest-customer synthesis still needs orders data from the shared orders feature/domain boundary.
  - Review product-title lookup still needs catalog-owned product summary data through an exported domain contract.
  - Customer chat auto-welcome currently relies on GlobalSettings supplied by the existing shared settings state; the customer UI migration must preserve this behavior or introduce a domain-level settings read contract.
  - No navigation, layout resource, backend schema, RPC, serialization, cache, or role-policy changes were made.
- Architecture / dependency decisions:
  - Customer-owned users/reviews/chats state must be read from CustomerViewModel in the extracted screen, not from AdminViewModel.
  - Orders and product summaries must cross feature boundaries through stable domain contracts/events, not by depending on another feature's UI or data implementation.
  - Keep generic ManagementListFragment for non-customer sections until each section is independently migrated.
- Verification:
  - Re-read complete status file and verified current branch, PR #43 (open/Draft), and live branch head before changes.
  - Inspected CustomerRepository, its legacy adapter, CustomerViewModel, AdminViewModel and Customer UI Gradle configuration.
  - Source edits were committed through GitHub Contents API.
  - Gradle compilation/tests: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - `refreshCustomerData()` uses concurrent repository calls; verify exception handling and loading/error state in the eventual screen before relying on it for UX. Current method propagates a failed child request through the launched coroutine, matching the repository's suspend failure behavior.
  - The Customer UI module still has no extracted Fragment/layout resources; its screen remains in management-ui.
- Next action:
  1. Create the Customer-owned Fragment and adapter in `:feature:customer-ui`, consume `CustomerViewModel.users/reviews/chats`, and wire it through the shell's existing navigation boundary. First add domain-level query contracts for order summaries and product summaries needed by the existing UI (and preserve chat settings behavior); then route only `users`, `reviews`, and `chats` away from ManagementListFragment and remove `:feature:management-ui -> :feature:customer-ui`.
- Handoff note:
  - Continue from this commit. Do not repeat the ViewModel move or its state-flow additions. Do not move the mixed staff/customer dialogs file wholesale. Keep PR #43 Draft; do not merge or build APK without explicit authorization.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `e38abe1f36d623f8963a207b5db8684b817f6441`
- Ending commit: recorded by this status-document commit.
- Scope: Extract the users/reviews/chats list screen from generic management-ui into customer-ui and route those three section keys through the application shell.
- Changed files:
  - `feature/customer-domain/src/main/kotlin/com/mmbazaar/admin/domain/customer/CustomerRepository.kt` — added customer-owned query boundary methods for customer order context, product summaries and global settings.
  - `data/repository/src/main/java/com/mmbazaar/admin/data/repository/LegacyFeatureRepositoryAdapters.kt` — implemented the context queries through existing AdminRepository fetch methods; no backend query/RPC contract changed.
  - `feature/customer-ui/src/main/java/com/mmbazaar/admin/ui/customers/CustomerViewModel.kt` — added customer-owned order/product/settings state and refresh flows; retained customer commands and chat auto-welcome behavior.
  - `feature/customer-ui/src/main/java/com/mmbazaar/admin/ui/customers/CustomerListFragment.kt` — created customer-owned users/reviews/chats screen, row adapter, customer order dialog, review reply/delete actions and chat polling/send dialog using shared presentation bindings.
  - `feature/customer-ui/build.gradle.kts` — added core presentation, Fragment, RecyclerView, Material, lifecycle and Coil dependencies required by the extracted screen.
  - `feature/management-ui/src/main/java/com/mmbazaar/admin/ui/sections/ManagementFragments.kt` — removed CustomerViewModel ownership and customer list rendering branches; non-customer management sections remain.
  - `feature/management-ui/src/main/java/com/mmbazaar/admin/ui/sections/CustomerCommunicationDialogs.kt` — retained the staff dialog while removing customer order/chat dialogs from management-ui.
  - `feature/management-ui/build.gradle.kts` — removed the interim management-ui -> customer-ui dependency.
  - `feature/admin-shell-ui/src/main/java/com/mmbazaar/admin/ui/MainActivity.kt` — routes only `users`, `reviews`, and `chats` to CustomerListFragment.
  - `feature/admin-shell-ui/build.gradle.kts` — added the shell -> customer-ui composition dependency.
  - `FEATURE_MIGRATION_STATUS.md` — recorded this implementation and the remaining verification/handoff.
- Completed:
  - Customer UI now owns the users, reviews and chats screen and its list adapter/dialog behavior.
  - Customer screen state is loaded through CustomerViewModel and the customer-domain contract, not AdminViewModel.
  - Guest customer synthesis continues to match order user IDs and phone numbers; review product titles continue to resolve from products; chat auto-welcome continues to use GlobalSettings.
  - Generic ManagementListFragment remains responsible for refunds, suppliers, catalog/marketing, activity and staff.
  - management-ui no longer depends on customer-ui; admin-shell-ui composes the customer feature at the navigation boundary.
  - Shared presentation layout and row binding remain in core:ui; no duplicate layout resources were introduced.
- Pending / not changed:
  - Customer repository implementation is still a legacy adapter backed by AdminRepository; independent customer-data module remains pending.
  - Finance expense presentation remains in DashboardFragment; Finance screen extraction remains pending.
  - No backend tables, RPC names/signatures, payload keys, serialization formats, cache policy, role checks or settlement semantics were changed.
- Verification:
  - Re-read relevant screen, dialog, navigation, repository and Gradle ownership files before editing.
  - GitHub source writes completed; the resulting branch tree was fetched to verify all 10 code/build changes exist.
  - Gradle compilation/tests: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - The extracted fragment and dependency graph have not been compiled. Verify Kotlin compilation, Android resource visibility, view binding generation and lifecycle behavior with Gradle before claiming build success.
  - Initial refresh failures leave existing state untouched; explicit refresh reports failures. A dedicated loading/error state can be added if needed without changing backend behavior.
- Next action:
  1. Inspect the new customer feature source/dependency graph for compile issues and stale CustomerViewModel/customer-dialog references. Then continue Finance screen ownership extraction and independent feature data modules. Do not merge PR #43.
- Handoff note:
  - Customer screen extraction is implemented. Continue from the current branch head; do not restore the management-ui -> customer-ui dependency or customer list ownership in AdminViewModel. Keep PR #43 Draft; no merge or APK generation without explicit authorization.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Scope: Harden CustomerViewModel refresh behavior after screen extraction.
- Changed files:
  - `feature/customer-ui/src/main/java/com/mmbazaar/admin/ui/customers/CustomerViewModel.kt` — isolate repository fetch failures per dataset and rethrow coroutine cancellation rather than swallowing it.
  - `FEATURE_MIGRATION_STATUS.md` — record the reliability follow-up.
- Completed:
  - Customer list refreshes no longer allow an ordinary backend/network exception in one dataset request to cancel all sibling requests or escape the ViewModel refresh coroutine.
  - CancellationException is explicitly rethrown so lifecycle cancellation remains effective.
  - Successful dataset results continue updating their own StateFlows independently; failed requests leave their last known state intact.
- Verification:
  - Confirmed the source edit exists on the branch.
  - Gradle compilation/tests: **Not run**.
  - APK/device verification: **Not run**.
- Next action:
  1. Continue Finance screen ownership extraction. Do not merge PR #43.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Scope: Extract Finance expense management from DashboardFragment into the Finance UI feature.
- Changed files:
  - `core/ui/src/main/java/com/mmbazaar/admin/ui/AdminNavigator.kt` — added the shell-owned `openFinance(backStackName)` navigation contract.
  - `feature/finance-ui/src/main/java/com/mmbazaar/admin/ui/finance/FinanceViewModel.kt` — added Finance-owned expenses StateFlow, refresh operation and mutation refresh behavior through FinanceRepository.
  - `feature/finance-ui/src/main/java/com/mmbazaar/admin/ui/finance/FinanceFragment.kt` — added the Finance-owned expense list, search, refresh, add dialog and delete action using shared presentation bindings.
  - `feature/finance-ui/build.gradle.kts` — added core presentation/model, Fragment, RecyclerView, Material and lifecycle dependencies required by the Finance screen.
  - `feature/dashboard-ui/src/main/java/com/mmbazaar/admin/ui/dashboard/DashboardFragment.kt` — removed FinanceViewModel dependency and expense mutation controls; dashboard keeps its read-only recent-expense summary and routes “View All” to Finance.
  - `core/ui/src/main/res/layout/fragment_dashboard.xml` — removed inline expense entry fields/button while retaining the expense summary and recent list.
  - `feature/dashboard-ui/build.gradle.kts` — removed the interim dashboard-ui -> finance-ui dependency.
  - `feature/admin-shell-ui/src/main/java/com/mmbazaar/admin/ui/MainActivity.kt` — implemented the Finance navigation destination.
  - `feature/admin-shell-ui/build.gradle.kts` — added the shell -> finance-ui composition dependency.
  - `FEATURE_MIGRATION_STATUS.md` — recorded this extraction and verification state.
- Completed:
  - Finance UI now owns expense list state, refresh, add and delete operations.
  - Dashboard retains read-only expense totals/recent items and opens Finance for full expense management.
  - Dashboard UI no longer imports or depends on Finance UI; the application shell composes Finance through AdminNavigator.
  - Existing FinanceRepository contract and AdminRepository-backed legacy adapter are retained; backend tables/RPCs/payloads are unchanged.
- Pending / not changed:
  - Finance data implementation remains the legacy adapter; independent `:feature:finance-data` module extraction is pending.
  - Dashboard financial summary and analytics remain dashboard-owned; only expense management moved.
  - No finance accounting formulas, settlement behavior, cache policy, role checks or backend semantics were changed.
- Verification:
  - Fetched and checked the resulting DashboardFragment, dashboard layout, FinanceFragment, FinanceViewModel, navigation contract and all three affected Gradle files.
  - Confirmed DashboardFragment no longer references FinanceViewModel or the removed expense input IDs; dashboard layout retains the read-only summary and recent-expense list.
  - Confirmed dashboard-ui no longer depends on finance-ui and admin-shell-ui now composes finance-ui.
  - Gradle compilation/tests: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - FinanceFragment and the new shell dependency have not been compiled. Verify view binding/resource visibility, navigation and lifecycle behavior with Gradle.
  - The Dashboard recent-expense list is intentionally read-only; add/delete controls now live only in FinanceFragment.
- Next action:
  1. Audit the remaining feature dependency graph and extract independent Finance data implementation without changing the existing repository's backend behavior. Continue with other feature data/domain ownership gaps; do not merge PR #43.
- Handoff note:
  - Finance expense screen extraction is implemented. Keep PR #43 Draft and do not merge or build APK without explicit authorization.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Scope: Move FinanceRepository implementation out of the monolithic legacy repository and remove feature UI dependencies on core state/data composition.
- Changed files:
  - `core/feature-contracts/build.gradle.kts` and `core/feature-contracts/src/main/kotlin/com/mmbazaar/admin/ui/FeatureRepositoryOwner.kt` — introduced a small JVM composition-contract module for Finance/Customer repository ownership.
  - `core/state/src/main/java/com/mmbazaar/admin/ui/FeatureRepositoryOwner.kt` — removed the former contract location.
  - `core/state/build.gradle.kts` — removed Finance/Customer domain dependencies that were needed only by the moved composition contract.
  - `feature/finance-data/build.gradle.kts`, `feature/finance-data/src/main/AndroidManifest.xml`, and `feature/finance-data/src/main/java/com/mmbazaar/admin/data/finance/SupabaseFinanceRepository.kt` — added a dedicated Android finance-data module and Supabase implementation of FinanceRepository.
  - `feature/finance-ui/build.gradle.kts` and `feature/customer-ui/build.gradle.kts` — replaced core:state dependency with core:feature-contracts; both UI features now depend on their own domain and shared UI/model foundations without pulling core state/repository through that composition contract.
  - `data/repository/src/main/java/com/mmbazaar/admin/data/repository/LegacyFeatureRepositoryAdapters.kt` — removed LegacyFinanceRepository adapter and its domain import.
  - `data/repository/build.gradle.kts` — removed finance-domain dependency.
  - `app/build.gradle.kts` and `app/src/main/java/com/mmbazaar/admin/MMBazaarAdminApp.kt` — registered finance-data and compose SupabaseFinanceRepository for FinanceRepository.
  - `settings.gradle.kts` — registered core:feature-contracts and feature:finance-data.
  - `FEATURE_MIGRATION_STATUS.md` — recorded the independent finance data implementation and dependency cleanup.
- Completed:
  - FinanceRepository is now implemented by `:feature:finance-data`, not by the monolithic data/repository adapter.
  - Finance query pagination (500-row Range pages), expenses table path/order, `admin_get_dashboard_financial_summary` RPC, expense insert payload keys, UTC timestamp format and best-effort activity log side effect were carried over from AdminRepository.
  - Finance UI receives its repository through FeatureRepositoryOwner in core:feature-contracts; Finance UI no longer depends on core:state.  - Customer UI also no longer depends on core:state; it receives FeatureRepositoryOwner from core:feature-contracts.
  - The old LegacyFinanceRepository adapter and its data:repository -> finance-domain edge were removed.- Pending / not changed:
  - CustomerRepository still uses LegacyCustomerRepository backed by AdminRepository; a dedicated customer-data module remains pending.
  - Other feature repositories/adapters remain in data/repository until their respective data modules are extracted.
  - Dashboard still uses legacy AdminViewModel for dashboard summary/state; Finance screen owns expense management only.
  - No Supabase schema, RPC names/signatures, payload keys, cache behavior, authorization checks or accounting formulas were changed.
- Verification:
  - Verified module registration, application composition, UI module dependencies, removal of the old FeatureRepositoryOwner file, and removal of LegacyFinanceRepository from the adapter.
  - Gradle compilation/tests: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - New finance-data and core:feature-contracts modules plus the revised dependency graph have not been compiled. Confirm Kotlin serialization decoding, Android library configuration and module wiring with Gradle.
  - FinanceDataRepository intentionally duplicates the former small Finance-specific Supabase operations rather than depending on AdminRepository; keep both paths semantically aligned only while the dashboard legacy state still requires the old finance summary calls.
- Next action:
  1. Extract CustomerRepository into an independent customer-data module, preserving users/reviews/chats query paths, RPCs, auto-welcome behavior and settings payload semantics. Then continue remaining feature data modules and eliminate monolithic AdminRepository coupling.
- Handoff note:
  - Finance data/UI ownership is now split into finance-domain, finance-data and finance-ui. FeatureRepositoryOwner lives in core:feature-contracts. Keep PR #43 Draft; do not merge or build APK without explicit authorization.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Scope: Extract CustomerRepository from the monolithic data/repository module into an independent customer-data feature module.
- Changed files:
  - `feature/customer-data/build.gradle.kts`, `feature/customer-data/src/main/AndroidManifest.xml`, and `feature/customer-data/src/main/java/com/mmbazaar/admin/data/customer/SupabaseCustomerRepository.kt` — created the customer-data module and implemented all CustomerRepository operations.
  - `settings.gradle.kts` — registered `:feature:customer-data`.
  - `app/build.gradle.kts` and `app/src/main/java/com/mmbazaar/admin/MMBazaarAdminApp.kt` — added the module dependency and compose SupabaseCustomerRepository for the Customer feature.
  - `data/repository/src/main/java/com/mmbazaar/admin/data/repository/LegacyFeatureRepositoryAdapters.kt` — removed LegacyCustomerRepository and its customer-domain alias import.
  - `data/repository/build.gradle.kts` — removed the customer-domain dependency.
  - `FEATURE_MIGRATION_STATUS.md` — documented the customer-data extraction and handoff.
- Completed:
  - All CustomerRepository methods now have a dedicated Supabase implementation in `:feature:customer-data`: customer contextual orders/products/settings, users, block/unblock, reviews, review reply/delete and rating recalculation, chats, message reads/sends, and auto-welcome.
  - Existing REST table paths, filters, ordering, 500-row pagination, `admin_get_orders`, `admin_get_products`, `admin_get_settings`, `admin_set_user_blocked`, request parameter names, payload keys and response decoding were preserved.
  - Orders/products continue writing the same shared cache keys; chat read/send and auto-welcome retain their prior patch/post sequence and conditional message insertion.
  - Application composition now provides SupabaseCustomerRepository directly; LegacyCustomerRepository and LegacyFinanceRepository are both retired from data/repository.
  - data/repository no longer depends on customer-domain or finance-domain.
- Pending / not changed:
  - The monolithic AdminRepository remains in place for legacy AdminViewModel and other not-yet-extracted features; customer/finance operations still exist there until all legacy consumers are migrated.
  - Independent data modules for orders, catalog, supplier, inventory, dashboard and remaining settings/operations are pending.
  - No Supabase tables, RPC names/signatures, query filters, payload keys, serialization models, cache key names, role policies or accounting semantics were intentionally changed.
- Verification:
  - Confirmed every method declared by CustomerRepository has a corresponding override in SupabaseCustomerRepository.
  - Confirmed app composition uses SupabaseCustomerRepository and SupabaseFinanceRepository, settings.gradle registers both data modules, and data/repository no longer references customer/finance domain adapters.
  - Gradle compilation/tests: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - The new customer-data Android module and copied Supabase operations have not been compiled or integration-tested against the backend. Verify JSON decoding for SettingRow/Review, RPC availability and the exact REST response behavior before deployment.
  - Keep legacy AdminRepository methods until all legacy consumers stop depending on AdminViewModel; deleting them now would break dashboard/shared screens.
- Next action:
  1. Continue the remaining feature repository/data extraction, beginning with orders/catalog boundaries and reducing AdminViewModel ownership. Keep all legacy operations until each consumer is migrated.
- Handoff note:
  - Finance and Customer now have dedicated domain/data/UI modules. FeatureRepositoryOwner is in core:feature-contracts. Keep PR #43 Draft; do not merge or build APK without explicit authorization.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Scope: Establish the Orders domain contract and feature-owned data boundary; remove direct legacy repository construction from OrdersViewModel.
- Changed files:
  - `feature/orders-domain/src/main/kotlin/com/mmbazaar/admin/domain/orders/OrdersRepository.kt` — added the feature-owned orders query/command contract.
  - `feature/orders-data/build.gradle.kts`, `feature/orders-data/src/main/AndroidManifest.xml`, and `feature/orders-data/src/main/java/com/mmbazaar/admin/data/orders/LegacyOrdersDataRepository.kt` — created the orders-data module and a transitional implementation of the new domain contract.
  - `core/feature-contracts/build.gradle.kts` and `core/feature-contracts/src/main/kotlin/com/mmbazaar/admin/ui/FeatureRepositoryOwner.kt` — exposed OrdersRepository through the application composition boundary.
  - `feature/orders-domain/build.gradle.kts` — added serialization JSON for the JsonObject contract type.
  - `feature/orders-ui/src/main/java/com/mmbazaar/admin/ui/orders/OrdersViewModel.kt` — now receives OrdersRepository from FeatureRepositoryOwner rather than constructing SupabaseClient/AdminRepository itself.
  - `feature/orders-ui/build.gradle.kts` — removed direct core:data and data:repository dependencies and added core:feature-contracts.
  - `app/build.gradle.kts`, `app/src/main/java/com/mmbazaar/admin/MMBazaarAdminApp.kt`, and `settings.gradle.kts` — registered and composed the orders-data module.
  - `FEATURE_MIGRATION_STATUS.md` — recorded the Orders boundary and remaining legacy coupling.
- Completed:
  - Orders now has an explicit feature-domain repository contract covering cache reads, order fetch/status/refund/delete/note operations and supplier fulfillment/courier operations.
  - OrdersViewModel no longer constructs SupabaseClient or AdminRepository; it consumes the app-provided OrdersRepository.
  - Orders UI no longer declares direct dependencies on core:data or data:repository; the legacy app-wide AdminViewModel remains in OrdersFragment for list/filter state and is a known interim dependency.
  - Application composition exposes OrdersRepository through core:feature-contracts.
- Pending / not changed:
  - `:feature:orders-data` currently delegates to the existing LegacyOrdersRepository/AdminRepository implementation. It is a feature-owned adapter boundary, not yet a fully independent Supabase implementation.
  - OrdersFragment still consumes AdminViewModel for shared order list/filter/settings state; extracting that state and refresh ownership remains pending.
  - Existing data/repository OrdersRepository contract/adapter remains for management-ui's legacy order operations and should be retired only after those consumers migrate.
  - No order status semantics, refund handling, supplier fulfillment payloads, courier behavior, cache keys, RPCs or backend paths were changed.
- Verification:
  - Verified OrdersRepository contract methods are represented by the adapter, OrdersViewModel injects FeatureRepositoryOwner, and module/app registration and dependency edits exist on the branch.
  - Gradle compilation/tests: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - Orders data adapter and new module dependency graph have not been compiled.
  - The adapter still depends on the shared data/repository module; replace the delegate with direct feature-owned Supabase operations before treating Orders data isolation as complete.
- Next action:
  1. Extract Orders list state/refresh away from AdminViewModel, then replace the transitional orders-data adapter with direct Supabase operations while preserving all current order/refund/fulfillment semantics.
- Handoff note:
  - Orders domain and feature data boundary are now established, but implementation is transitional. Keep PR #43 Draft; do not merge or build APK without explicit authorization.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Scope: Replace the transitional Orders data adapter with a direct feature-owned Supabase implementation.
- Changed files:
  - `feature/orders-data/src/main/java/com/mmbazaar/admin/data/orders/SupabaseOrdersRepository.kt` — implemented all OrdersRepository operations directly on SupabaseClient.
  - `feature/orders-data/src/main/java/com/mmbazaar/admin/data/orders/LegacyOrdersDataRepository.kt` — removed the transitional wrapper around LegacyOrdersRepository/AdminRepository.
  - `feature/orders-data/build.gradle.kts` — removed data:repository dependency and retained the direct serialization dependency.
  - `app/src/main/java/com/mmbazaar/admin/MMBazaarAdminApp.kt` — composes SupabaseOrdersRepository directly.
  - `app/build.gradle.kts` — exposes orders-domain directly to the application composition source.
  - `FEATURE_MIGRATION_STATUS.md` — recorded the direct Orders implementation.
- Completed:
  - Orders data no longer depends on the monolithic data/repository module.
  - Direct implementation preserves `admin_get_orders`, 500-row Range pagination, the `orders` cache key, and the prior cache decode fallback.
  - Preserved RPC names and parameter keys for order status, refunds, order deletion, notes, supplier fulfillment and courier dispatch.
  - Preserved the same best-effort activity log writes and UTC timestamp format for operations that previously logged activity.
  - OrdersViewModel consumes the application-provided OrdersRepository; the feature data module implements the domain contract directly.
- Pending / not changed:
  - OrdersFragment still reads shared order list/filter/settings state from AdminViewModel; the screen's list/query state migration is pending.
  - Management-ui still has its legacy order operations adapter for refund and other management flows; retire it only after those screens migrate.
  - No RPC names/signatures, payload keys, cache key names, order status/refund semantics, supplier fulfillment fields or courier behavior were changed.
- Verification:
  - Confirmed all nine OrdersRepository methods are implemented by SupabaseOrdersRepository.
  - Confirmed orders-data no longer declares data:repository dependency, OrdersViewModel no longer constructs AdminRepository, and application composition uses SupabaseOrdersRepository.
  - Gradle compilation/tests: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - Direct Supabase implementation and revised dependency graph have not been compiled or integration-tested against the backend.
  - Orders UI still uses AdminViewModel for list state, so the feature's full UI/data isolation is not complete.
- Next action:
  1. Extract the OrdersFragment list/query/refresh state into OrdersViewModel and an orders-owned UI state flow. Then continue Catalog and Supplier repository boundaries.
- Handoff note:
  - Orders now has a direct feature-owned data implementation. Keep PR #43 Draft; do not merge or build APK without explicit authorization.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Scope: Establish a Supplier domain repository contract and application-composed supplier-data boundary.
- Changed files:
  - `feature/supplier-domain/src/main/kotlin/com/mmbazaar/admin/domain/supplier/SupplierRepository.kt` — added supplier, settlement, remittance, COD, adjustment and Resellhat sync contracts.
  - `feature/supplier-domain/build.gradle.kts` — added serialization JSON for JsonObject boundary types.
  - `feature/supplier-data/build.gradle.kts`, `feature/supplier-data/src/main/AndroidManifest.xml`, and `feature/supplier-data/src/main/java/com/mmbazaar/admin/data/supplier/LegacySupplierDataRepository.kt` — created the supplier-data feature module and transitional adapter.
  - `core/feature-contracts/build.gradle.kts` and `core/feature-contracts/src/main/kotlin/com/mmbazaar/admin/ui/FeatureRepositoryOwner.kt` — exposed SupplierRepository through the application composition contract.
  - `feature/management-ui/src/main/java/com/mmbazaar/admin/ui/supplier/SupplierViewModel.kt` — now receives SupplierRepository through FeatureRepositoryOwner instead of constructing AdminRepository.
  - `feature/management-ui/build.gradle.kts` — added the feature-contracts dependency required by SupplierViewModel.
  - `app/build.gradle.kts`, `app/src/main/java/com/mmbazaar/admin/MMBazaarAdminApp.kt`, and `settings.gradle.kts` — registered and composed the supplier-data module.
  - `FEATURE_MIGRATION_STATUS.md` — recorded supplier boundary and current transitional implementation.
- Completed:
  - Supplier now has a domain contract covering supplier CRUD, settlement reads, COD, adjustments, remittance/payment/reset, Resellhat sync runs/events, sync trigger and image backfill.
  - SupplierViewModel no longer constructs SupabaseClient/AdminRepository directly; it receives the app-composed SupplierRepository.
  - Application composition exposes SupplierRepository through core:feature-contracts.
- Pending / not changed:
  - Supplier data adapter currently delegates to LegacySupplierRepository/AdminRepository; direct supplier Supabase implementation remains pending.
  - SupplierViewModel and SupplierDashboardFragment remain in management-ui; dedicated supplier-ui extraction and navigation ownership remain pending.
  - Settlement, COD, remittance, balance, Resellhat sync and image backfill backend semantics are unchanged.
- Verification:
  - Confirmed SupplierRepository interface methods are forwarded by the adapter and SupplierViewModel now consumes FeatureRepositoryOwner.
  - Confirmed app composition and module registration/dependency changes exist.
  - Gradle compilation/tests: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - Supplier domain/data modules and updated management-ui dependency graph have not been compiled.
  - The transitional adapter still relies on the monolithic AdminRepository; do not remove legacy supplier methods until direct implementation and all consumer migrations are complete.
- Next action:
  1. Replace the transitional supplier-data adapter with direct Supabase operations, preserving supplier settlement/accounting calculations and all existing RPC contracts. Then extract Supplier UI out of management-ui.
- Handoff note:
  - Supplier now has a domain contract and feature-owned adapter boundary. Keep PR #43 Draft; do not merge or build APK without explicit authorization.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Scope: Replace the transitional Supplier data adapter with a direct feature-owned Supabase implementation.
- Changed files:
  - `feature/supplier-data/src/main/java/com/mmbazaar/admin/data/supplier/SupabaseSupplierRepository.kt` — implemented all SupplierRepository operations directly with SupabaseClient.
  - `feature/supplier-data/src/main/java/com/mmbazaar/admin/data/supplier/LegacySupplierDataRepository.kt` — removed the transitional LegacySupplierRepository wrapper.
  - `feature/supplier-data/build.gradle.kts` — removed data:repository dependency.
  - `app/src/main/java/com/mmbazaar/admin/MMBazaarAdminApp.kt` — composes SupabaseSupplierRepository directly.
  - `FEATURE_MIGRATION_STATUS.md` — recorded the direct Supplier implementation.
- Completed:
  - All 13 SupplierRepository methods now have direct implementations in supplier-data.
  - Preserved supplier table CRUD paths, `admin_detach_supplier_products`, settlement/COD/adjustment/remittance RPC names and parameter keys, payment history serialization, balance guard policy, reset payload, Resellhat sync function names/payloads and backfill limit clamping.
  - Preserved existing best-effort activity log side effects and UTC timestamp format for COD, adjustment, remittance, payment and supplier sync-related operations.
  - supplier-data no longer depends on data/repository; SupplierViewModel receives the app-composed domain repository.
- Pending / not changed:
  - SupplierViewModel and SupplierDashboardFragment remain in management-ui; dedicated supplier-ui extraction and navigation ownership remain pending.
  - LegacySupplierRepository remains in data/repository for any legacy management consumers; remove only after those are migrated.
  - No supplier settlement/accounting formulas, RPC signatures, payload keys, table names or Resellhat function contracts were intentionally changed.
- Verification:
  - Confirmed every SupplierRepository method has a direct override in SupabaseSupplierRepository.
  - Confirmed supplier-data no longer declares data:repository dependency, SupplierViewModel uses FeatureRepositoryOwner, and app composition uses SupabaseSupplierRepository.
  - Gradle compilation/tests: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - Direct supplier implementation and dependency graph have not been compiled or integration-tested against Supabase.
  - Supplier screen still lives in management-ui and depends on shared management state; feature UI extraction remains necessary.
- Next action:
  1. Create supplier-ui and move SupplierViewModel/SupplierDashboardFragment ownership into it, then route supplier sections through the shell while preserving the mixed management screen's other responsibilities.
- Handoff note:
  - Supplier now has supplier-domain, supplier-data and a repository-injected ViewModel; supplier screen ownership is still pending. Keep PR #43 Draft; do not merge or build APK without explicit authorization.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Scope: Create supplier-ui and move the SupplierViewModel and Resellhat supplier dashboard into the feature-owned UI module.
- Changed files:
  - `feature/supplier-ui/build.gradle.kts` and `feature/supplier-ui/src/main/AndroidManifest.xml` — created the supplier UI module with its presentation, lifecycle, chart and domain dependencies.
  - `feature/supplier-ui/src/main/java/com/mmbazaar/admin/ui/supplier/SupplierViewModel.kt` — moved the repository-injected SupplierViewModel into supplier-ui.
  - `feature/supplier-ui/src/main/java/com/mmbazaar/admin/ui/supplier/SupplierDashboardFragment.kt` — moved the Resellhat supplier reporting dashboard into supplier-ui.
  - Removed the former SupplierViewModel and SupplierDashboardFragment source files from management-ui.
  - `feature/management-ui/build.gradle.kts` — added supplier-ui dependency as an interim composition edge for the still-management-owned supplier list and dialogs.
  - `feature/management-ui/src/main/java/com/mmbazaar/admin/ui/sections/SupplierManagementDialogs.kt` — corrected the Resellhat dashboard destination package to the supplier feature package.
  - `settings.gradle.kts` — registered supplier-ui.
  - `FEATURE_MIGRATION_STATUS.md` — recorded the partial supplier UI extraction.
- Completed:
  - SupplierViewModel and SupplierDashboardFragment source ownership now lives in supplier-ui.
  - SupplierViewModel continues to receive SupplierRepository through FeatureRepositoryOwner.
  - Existing Resellhat dashboard refresh, product/order summary, sync history/events, chart, full-sync and image-backfill behaviors remain in the moved fragment.
- Pending / not changed:
  - The supplier list branch, supplier CRUD/settlement dialogs and their shared helpers still live in ManagementListFragment/SupplierManagementDialogs.kt.
  - management-ui -> supplier-ui is an interim dependency until the supplier list and dialogs are extracted and MainActivity routes the supplier key directly to SupplierListFragment.
  - SupplierDashboardFragment still consumes AdminViewModel for shared suppliers/products/orders/sync state; feature-owned supplier state extraction remains pending.
- Verification:
  - Confirmed source files moved to supplier-ui, former management-ui files were deleted, module registration/dependency exists, and the dashboard package reference was updated.
  - Gradle compilation/tests: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - supplier-ui and management-ui dependency changes have not been compiled.
  - Do not remove management-ui -> supplier-ui until no management source references SupplierViewModel or SupplierDashboardFragment.
- Next action:
  1. Extract the supplier list and supplier-only dialogs into SupplierListFragment, route `dropship` through the shell to supplier-ui, and then remove management-ui -> supplier-ui.
- Handoff note:
  - Supplier data is direct Supabase-backed; SupplierViewModel and Resellhat dashboard now live in supplier-ui. Supplier list extraction is the next pending step. Keep PR #43 Draft; no merge or APK without explicit authorization.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Scope: Complete Supplier list/dialog ownership in supplier-ui and remove the interim management-ui -> supplier-ui dependency.
- Changed files:
  - `feature/supplier-ui/src/main/java/com/mmbazaar/admin/ui/supplier/SupplierListFragment.kt` — added supplier-owned list, search, refresh, supplier action rows and Resellhat dashboard entry.
  - `feature/supplier-ui/src/main/java/com/mmbazaar/admin/ui/supplier/SupplierManagementDialogs.kt` — moved supplier create/edit, ledger, COD, adjustment, remittance and reset dialogs from management-ui.
  - `feature/supplier-ui/src/main/java/com/mmbazaar/admin/ui/supplier/SupplierDialogSupport.kt` — added supplier-owned form and confirmation helpers.
  - `feature/management-ui/src/main/java/com/mmbazaar/admin/ui/sections/ManagementFragments.kt` — removed supplier ViewModel ownership, dropship list branch and supplier FAB/refresh routing from the generic management screen.
  - Removed `feature/management-ui/src/main/java/com/mmbazaar/admin/ui/sections/SupplierManagementDialogs.kt`.
  - `feature/management-ui/build.gradle.kts` — removed supplier-domain and supplier-ui dependencies.
  - `feature/admin-shell-ui/src/main/java/com/mmbazaar/admin/ui/MainActivity.kt` — routes `dropship` to SupplierListFragment.
  - `feature/admin-shell-ui/build.gradle.kts` — added direct supplier-ui composition dependency.
  - `FEATURE_MIGRATION_STATUS.md` — recorded Supplier screen ownership completion.
- Completed:
  - Supplier list, supplier-specific actions and supplier dialogs now live in supplier-ui.
  - SupplierViewModel and SupplierDashboardFragment already live in supplier-ui; all supplier screen pieces are now owned by the feature.
  - MainActivity routes the supplier section directly to SupplierListFragment.
  - management-ui no longer references SupplierViewModel, SupplierDashboardFragment or supplier dialog helpers and no longer depends on supplier-ui or supplier-domain.
  - The interim management-ui -> supplier-ui dependency has been removed; admin-shell-ui composes supplier-ui directly.
  - Other generic management sections remain in ManagementListFragment.
- Pending / not changed:
  - SupplierListFragment and SupplierDashboardFragment still consume AdminViewModel for shared supplier/product/order/sync state and legacy refresh/toast behavior. Replace these reads with supplier-owned query/state contracts before removing core:state dependency from supplier-ui.
  - Supplier dialogs still use the existing validated form behavior and repository command semantics; no backend/accounting logic was changed.
- Verification:
  - Confirmed no supplier ViewModel/dialog/dropship branch references remain in ManagementFragments, management-ui has no supplier-ui/domain dependency, old supplier files are removed, and shell routes dropship to SupplierListFragment.
  - Gradle compilation/tests: **Not run**.
  - APK/device verification: **Not run**.- Risks / blockers:
  - supplier-ui has not been compiled after moving the dialogs and list; verify binding IDs, extension helper visibility and chart dependencies with Gradle.
  - Supplier screens still read shared AdminViewModel state and are not yet fully isolated from core:state.- Next action:
  1. Add supplier-owned state/query flows for suppliers, related product summaries, orders and sync runs/events, then remove Supplier UI's core:state dependency. Continue remaining feature ownership migrations.
- Handoff note:
  - Supplier screen ownership is now in supplier-ui and management-ui no longer depends on supplier feature UI. Keep PR #43 Draft; do not merge or build APK without explicit authorization.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Scope: Move supplier dashboard/list query state and refresh ownership out of AdminViewModel and remove supplier-ui -> core:state dependency.
- Changed files:
  - `feature/supplier-domain/src/main/kotlin/com/mmbazaar/admin/domain/supplier/SupplierRepository.kt` — added supplier-owned read contracts for related product and order summaries.
  - `feature/supplier-data/src/main/java/com/mmbazaar/admin/data/supplier/SupabaseSupplierRepository.kt` — implemented product/order summary queries through the existing admin RPCs and preserved shared cache keys.
  - `feature/supplier-ui/src/main/java/com/mmbazaar/admin/ui/supplier/SupplierViewModel.kt` — added StateFlows for suppliers, products, orders, sync runs/events and selected run; added refresh, toast and task handling.
  - `feature/supplier-ui/src/main/java/com/mmbazaar/admin/ui/supplier/SupplierListFragment.kt` — switched list rendering/refresh to SupplierViewModel.
  - `feature/supplier-ui/src/main/java/com/mmbazaar/admin/ui/supplier/SupplierDashboardFragment.kt` — replaced AdminViewModel state and refresh usage with supplier-owned state and commands.
  - `feature/supplier-ui/src/main/java/com/mmbazaar/admin/ui/supplier/SupplierManagementDialogs.kt` — uses the SupplierViewModel-backed fragment helpers and no longer imports AdminViewModel.
  - `feature/supplier-ui/build.gradle.kts` — removed core:state dependency.
  - `FEATURE_MIGRATION_STATUS.md` — documented supplier state isolation.
- Completed:
  - Supplier list and dashboard now consume supplier-owned StateFlows rather than AdminViewModel.
  - Supplier data provides related product/order summaries through SupplierRepository, using the same `admin_get_products` and `admin_get_orders` RPCs and `products`/`orders` cache keys.
  - Supplier dashboard sync runs/events and selected-run state are feature-owned.
  - Supplier dialogs use SupplierViewModel's task/feedback boundary.
  - supplier-ui no longer depends on core:state and supplier presentation source no longer references AdminViewModel.
- Pending / not changed:
  - Supplier repository's own domain/data implementation is direct Supabase; contextual product/order queries intentionally use the existing shared RPCs and cache keys.
  - Legacy AdminViewModel still refreshes shared supplier/products/orders for dashboard and other legacy screens; those paths remain until all consumers migrate.
  - No backend schema, RPC names/signatures, payload keys, cache keys, settlement formulas or sync function semantics changed.
- Verification:
  - Confirmed supplier-ui source files contain no AdminViewModel references, supplier-ui build no longer declares core:state, and domain/data implementations include both contextual query methods.
  - Gradle compilation/tests: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - Supplier state changes and removal of core:state dependency have not been compiled or integration-tested.
  - SupplierListFragment currently treats refresh failures as a non-fatal stale-state refresh; consider exposing an explicit feature error state after compile verification.
- Next action:
  1. Continue isolating Orders and Catalog UI state from AdminViewModel and establish their complete domain/data boundaries; then retire the legacy shared repository only after all consumers migrate.
- Handoff note:
  - Supplier UI is now feature-owned and independent of core:state. Keep PR #43 Draft; do not merge or build APK without explicit authorization.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Scope: Move Orders screen query/filter/context state into OrdersViewModel and remove Orders UI's core:state dependency.
- Changed files:
  - `feature/orders-domain/src/main/kotlin/com/mmbazaar/admin/domain/orders/OrdersRepository.kt` — added feature-owned read contracts for product summaries, supplier summaries and invoice settings.
  - `feature/orders-data/src/main/java/com/mmbazaar/admin/data/orders/SupabaseOrdersRepository.kt` — implemented the contextual reads using the existing products/orders RPCs, suppliers table query and settings RPC; preserved shared cache keys.
  - `feature/orders-ui/src/main/java/com/mmbazaar/admin/ui/orders/OrdersViewModel.kt` — added orders/products/suppliers/settings StateFlows, search/status filtering, refresh, toast and task orchestration.
  - `feature/orders-ui/src/main/java/com/mmbazaar/admin/ui/orders/OrdersFragment.kt` — switched list/filter, invoice phone, supplier/product lookups, feedback and refresh/actions to OrdersViewModel.
  - `feature/orders-ui/build.gradle.kts` — removed core:state dependency.
  - `FEATURE_MIGRATION_STATUS.md` — documented the Orders UI isolation step.
- Completed:
  - OrdersFragment no longer imports or references AdminViewModel.
  - OrdersViewModel owns cached/remote order list state, search query, status filter and filteredOrders flow.
  - OrdersViewModel also owns the contextual products, suppliers and GlobalSettings values required by the screen.
  - Order commands refresh feature-owned order state; bulk updates suppress per-command refresh and perform one consolidated refresh after the batch.
  - Orders UI no longer depends on core:state, core:data or data:repository; it consumes OrdersRepository through core:feature-contracts.
  - Existing admin RPCs, 500-row pagination, orders/products cache keys, settings RPC, supplier query, invoice phone source and action payloads remain unchanged.
- Pending / not changed:
  - Legacy AdminViewModel still refreshes orders/products/suppliers for dashboard and other generic management consumers; those paths remain until their screens migrate.
  - Management-ui retains its own legacy order/refund interactions and may use OrdersViewModel command APIs; remove those only after all management consumers are migrated.
  - No backend schema, order/refund status semantics, supplier fulfillment payloads or courier behavior changed.
- Verification:
  - Confirmed OrdersFragment has no AdminViewModel references, orders-ui no longer depends on core:state, and every new OrdersRepository context method has a data implementation.
  - Gradle compilation/tests: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - Orders UI and contextual Supabase queries have not been compiled or integration-tested.
  - If settings/products/suppliers reads fail, the ViewModel retains its last successful state; initial settings may remain default until a successful refresh.
- Next action:
  1. Establish CatalogRepository domain/data boundaries and remove CatalogViewModel's direct LegacyCatalogRepository/AdminRepository construction. Then migrate Catalog UI state away from AdminViewModel.
- Handoff note:
  - Orders now has feature-owned domain/data/UI boundaries and no core:state dependency. Keep PR #43 Draft; no merge or APK without explicit authorization.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Scope: Establish Catalog domain/data modules and remove direct legacy repository construction from CatalogViewModel.
- Changed files:
  - `feature/catalog-domain/src/main/kotlin/com/mmbazaar/admin/domain/catalog/CatalogRepository.kt` — added the CatalogRepository domain contract; image uploads cross the boundary as JPEG bytes rather than Android Bitmap.
  - `feature/catalog-domain/build.gradle.kts` — added serialization JSON for JsonObject contracts.
  - `feature/catalog-data/build.gradle.kts`, `feature/catalog-data/src/main/AndroidManifest.xml`, and `feature/catalog-data/src/main/java/com/mmbazaar/admin/data/catalog/SupabaseCatalogRepository.kt` — created direct Supabase catalog data implementation.
  - `core/feature-contracts/build.gradle.kts` and `core/feature-contracts/src/main/kotlin/com/mmbazaar/admin/ui/FeatureRepositoryOwner.kt` — exposed CatalogRepository through application composition.
  - `feature/catalog-ui/src/main/java/com/mmbazaar/admin/ui/products/CatalogViewModel.kt` — injects CatalogRepository through FeatureRepositoryOwner and converts the existing scaled JPEG bitmap to bytes at the UI boundary.
  - `feature/catalog-ui/build.gradle.kts` — removed direct core:data/data:repository dependencies and added core:feature-contracts.
  - `app/build.gradle.kts`, `app/src/main/java/com/mmbazaar/admin/MMBazaarAdminApp.kt`, and `settings.gradle.kts` — registered and composed catalog-data.
  - `FEATURE_MIGRATION_STATUS.md` — documented the Catalog repository boundary.
- Completed:
  - Catalog has explicit domain and data modules; SupabaseCatalogRepository implements product/category reads, cache access, search, stock updates, product CRUD, category review/approval, category CRUD and image upload.
  - Preserved existing `admin_get_products`, `mmb_search_products`, and `admin_review_product_category` RPC names/parameters, category-audit and image-upload function names, product/review/category table paths, pagination, cache keys and activity-log side effects.
  - Preserved the existing image scale limit (800px), JPEG format and quality (78) before the image bytes cross the domain boundary.
  - CatalogViewModel no longer constructs SupabaseClient/AdminRepository; it receives CatalogRepository from app composition.
  - catalog-ui no longer has direct core:data or data:repository dependencies.
- Pending / not changed:
  - ProductsFragment still consumes AdminViewModel for product/category list, filter and refresh state; full Catalog UI state isolation and removal of catalog-ui -> core:state remain pending.
  - Management-ui may still use LegacyCatalogRepository for category/marketing management; retain the legacy adapter until those consumers migrate.
  - No backend table/RPC names, payload keys, category locking, stock adjustment or image-upload semantics were intentionally changed.
- Verification:
  - Confirmed every CatalogRepository method has a direct SupabaseCatalogRepository override, CatalogViewModel uses FeatureRepositoryOwner, and app/module registration is present.
  - Gradle compilation/tests: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - Direct catalog operations and image upload byte-boundary changes have not been compiled or integration-tested against Supabase/Storage.
  - ProductsFragment still depends on AdminViewModel for shared state.
- Next action:
  1. Move product/category list, search/filter and refresh state into CatalogViewModel; then remove catalog-ui -> core:state. Continue extracting remaining feature repositories.
- Handoff note:
  - Catalog now has catalog-domain, catalog-data and repository-injected CatalogViewModel. Keep PR #43 Draft; no merge or APK without explicit authorization.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Scope: Move Catalog product/category/supplier context, filtering, refresh and feedback state into CatalogViewModel; remove catalog-ui -> core:state.
- Changed files:
  - `feature/catalog-ui/src/main/java/com/mmbazaar/admin/ui/products/CatalogViewModel.kt` — added products/categories/suppliers StateFlows, search/filter state, filteredProducts flow, refresh/task orchestration and feedback events.
  - `feature/catalog-ui/src/main/java/com/mmbazaar/admin/ui/products/ProductsFragment.kt` — switched product list, filters, category review context, refresh and task feedback to CatalogViewModel.
  - `feature/catalog-ui/src/main/java/com/mmbazaar/admin/ui/products/ProductFormBottomSheet.kt` — switched product form, category/supplier choices, image upload feedback and save orchestration away from AdminViewModel.
  - `feature/catalog-ui/build.gradle.kts` — removed core:state dependency and added supplier-domain for the product form's supplier lookup contract.
  - `FEATURE_MIGRATION_STATUS.md` — documented Catalog UI state isolation.
- Completed:
  - ProductsFragment and ProductFormBottomSheet no longer import or reference AdminViewModel.
  - CatalogViewModel owns cached/remote products and categories, supplier choices, search query, filter selection and filtered product results.
  - Product filtering continues using ProductFilterPolicy and ranked searchProductIds results.
  - Product form retains the existing image scaling/JPEG compression boundary and uses the catalog-owned image upload command.
  - Catalog UI no longer depends on core:state, core:data or data:repository; it consumes CatalogRepository and SupplierRepository through exported domain contracts.
- Pending / not changed:
  - Legacy AdminViewModel continues to load products/categories for dashboard and generic management consumers; remove those legacy reads only after those screens migrate.
  - Management-ui still retains LegacyCatalogRepository for any remaining catalog/marketing management operations.
  - No backend RPC/table paths, product/category payload keys, category locking, stock adjustment, image upload or category-audit behavior changed.
- Verification:
  - Confirmed ProductsFragment and ProductFormBottomSheet contain no AdminViewModel references, catalog-ui no longer declares core:state, and CatalogViewModel owns all list/filter state used by those screens.
  - Confirmed initial catalog refresh and toast event collection are installed at screen creation; category AI audit refresh remains intact.
  - Gradle compilation/tests: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - Catalog screen state migration and new dependency graph have not been compiled or integration-tested.
  - CatalogViewModel depends on SupplierRepository for supplier choices; this is an explicit domain-contract dependency, not a supplier UI/data dependency.
- Next action:
  1. Continue the remaining feature-domain/data/UI boundaries, especially Inventory and Settings, then remove remaining legacy shared state/repository coupling in management-ui.
- Handoff note:
  - Catalog now has domain/data/UI modules and its UI no longer depends on core:state. Keep PR #43 Draft; no merge or APK without explicit authorization.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Scope: Create Inventory domain/data/UI modules and move own-inventory screen ownership out of management-ui.
- Changed files:
  - `feature/inventory-domain/src/main/kotlin/com/mmbazaar/admin/domain/inventory/InventoryRepository.kt` and `feature/inventory-domain/build.gradle.kts` — added the inventory ledger repository contract and serialization dependency.
  - `feature/inventory-data/build.gradle.kts`, `feature/inventory-data/src/main/AndroidManifest.xml`, and `feature/inventory-data/src/main/java/com/mmbazaar/admin/data/inventory/SupabaseInventoryRepository.kt` — created the direct Supabase inventory data module.
  - `feature/inventory-ui/build.gradle.kts`, `feature/inventory-ui/src/main/AndroidManifest.xml`, `feature/inventory-ui/src/main/java/com/mmbazaar/admin/ui/inventory/InventoryViewModel.kt`, and `OwnInventoryFragment.kt` — created inventory-ui and moved the own-inventory screen/ViewModel.
  - `core/feature-contracts/build.gradle.kts` and `core/feature-contracts/src/main/kotlin/com/mmbazaar/admin/ui/FeatureRepositoryOwner.kt` — exposed InventoryRepository through application composition.
  - `core/ui/src/main/java/com/mmbazaar/admin/ui/AdminNavigator.kt` and `feature/admin-shell-ui/src/main/java/com/mmbazaar/admin/ui/MainActivity.kt` — added a shell navigation method for the own-products catalog destination.
  - `feature/admin-shell-ui/build.gradle.kts` — added inventory-ui composition.
  - `feature/management-ui/build.gradle.kts` — removed inventory-domain dependency.
  - `app/build.gradle.kts`, `app/src/main/java/com/mmbazaar/admin/MMBazaarAdminApp.kt`, and `settings.gradle.kts` — registered and composed inventory-data/inventory-ui.
  - Removed the former InventoryViewModel and OwnInventoryFragment source files from management-ui.
  - `FEATURE_MIGRATION_STATUS.md` — documented inventory module ownership and handoff.
- Completed:
  - InventoryRepository directly implements `admin_get_own_inventory_summary`, `admin_record_own_product_purchase` and `admin_adjust_own_product_stock` with the existing parameter names and trimming behavior.
  - OwnInventoryFragment and InventoryViewModel now live in inventory-ui.
  - InventoryViewModel owns its product selection state through CatalogRepository; OwnInventoryFragment no longer reads AdminViewModel.
  - Own-products catalog navigation now crosses AdminNavigator rather than inventory-ui constructing ProductsFragment directly.
  - inventory-ui no longer depends on core:state or catalog-ui; it consumes InventoryRepository and CatalogRepository domain contracts.
  - admin-shell-ui composes inventory-ui directly; management-ui no longer owns inventory source files or depends on inventory-domain.
- Pending / not changed:
  - AdminViewModel still loads products for dashboard and other legacy consumers; this remains until those screens migrate.
  - LegacyInventoryRepository remains in data/repository for compatibility until all references are audited and retired.
  - No own-inventory RPC names/signatures, payload keys, ledger calculations or purchase/stock adjustment semantics were changed.
- Verification:
  - Confirmed own-inventory screen has no AdminViewModel references, inventory-ui has no core:state dependency, shell navigation exposes openOwnProducts, and app composition provides SupabaseInventoryRepository.
  - Confirmed old management-ui inventory source files are removed.
  - Gradle compilation/tests: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - New inventory modules and shell navigation dependency have not been compiled or tested against the inventory ledger backend.
  - Inventory product choices are loaded via the exported CatalogRepository contract; failed catalog refresh retains cached/last-known products.
- Next action:
  1. Establish Settings domain/data/UI modules and move SettingsViewModel/SettingsFragment ownership out of management-ui. Then continue remaining legacy AdminViewModel/repository cleanup.
- Handoff note:
  - Inventory now has inventory-domain, inventory-data and inventory-ui modules; own-inventory screen is feature-owned. Keep PR #43 Draft; no merge or APK without explicit authorization.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `59a5ace42ab4b71b7009a40441f6644a3a68da8b`
- Ending commit: `adeb13dc232ec51062e694449c55b672d21ee02e` (the audit handoff documentation commit; a follow-up documentation-only commit records this SHA and reconciles the branch-head handoff).
- Scope: Resume audit for the Settings feature extraction; no production source code changed in this session.
- Changed files:
  - `FEATURE_MIGRATION_STATUS.md` — appended the current branch/PR/commit verification, Settings ownership audit, verified blockers and a precise next action. No architecture requirements, dependency rules or safety rules were changed.
- Completed:
  - Verified repository `rummon4443-cmyk/MM-Bazaar-Admin-Panel`, default branch `main`, and migration branch `refactor/supplier-domain`.
  - Verified PR #43 was open and Draft, targeted `main`, and pointed to `59a5ace42ab4b71b7009a40441f6644a3a68da8b` before this session's documentation update. The documentation commit `adeb13dc232ec51062e694449c55b672d21ee02e` then advanced the same PR head; the PR head is the active migration work branch, not the repository default branch.
  - Verified the starting PR-head commit was the Inventory extraction handoff. The latest main-branch commit is separate and does not replace the PR branch state.
  - Verified the PR-head commit has no reported combined status checks at the time of inspection; this is not evidence of a passing build.
  - Re-read the complete migration status document, including the accepted feature-first target architecture, dependency inversion criteria, safety requirements, mandatory handoff protocol and latest Inventory handoff entry.
  - Inspected `settings.gradle.kts`, `feature/management-ui/build.gradle.kts`, `SettingsViewModel.kt`, `SettingsFragment.kt`, `SettingsControlCenter.kt`, `SettingsRepository.kt`, `FeatureRepositoryOwner.kt`, `MMBazaarAdminApp.kt`, `app/build.gradle.kts`, `feature/admin-shell-ui/build.gradle.kts` and `MainActivity.kt`.
  - Confirmed Settings currently has only a command ViewModel in `:feature:management-ui`; it constructs `LegacySettingsRepository(AdminRepository(SupabaseClient(app)))` directly. The fragment still reads settings and shared operational state from `AdminViewModel`.
  - Confirmed the existing `SettingsRepository` contract is under `:data:repository`, not a feature-owned Settings domain module, and Settings is not yet registered in `settings.gradle.kts` or exposed by `FeatureRepositoryOwner`.
  - Confirmed `SettingsControlCenter` is not a settings-only UI helper: it reads dashboard statistics, products, orders, users, activity logs, categories, refresh state and settings from `AdminViewModel`. Moving only `SettingsFragment` into a new isolated UI module would either retain a forbidden legacy dependency or create an inappropriate dependency on `:feature:management-ui`.
- In progress:
  - Settings feature extraction remains pending beyond the existing legacy command boundary. The source audit has identified the state/query dependencies that must be moved or explicitly contracted before the fragment can be moved safely.
- Pending / not changed:
  - No Kotlin, XML, Gradle, navigation, Supabase or backend files were changed.
  - No Settings domain/data/UI modules were created in this session.
  - No ViewModel or Fragment was moved.
  - No Supabase table/RPC names, signatures, payload keys, RLS/role checks, serialization fields, cache keys or settings behavior were changed.
  - No build, unit test, APK build or device test was run.
- Architecture / dependency decisions:
  - The accepted target remains `:feature:settings/settings-domain`, `:feature:settings/settings-data` and `:feature:settings/settings-ui` with UI depending on its own domain and data implementing its own domain contract.
  - Do not make settings-ui depend on management-ui or core:state to reuse SettingsControlCenter. Extract the settings-only controls from shared AdminViewModel, or introduce narrowly scoped exported domain/state contracts for the actual data they consume.
  - Keep legacy AdminViewModel as a compatibility owner until every Settings screen/control-center read, write, refresh and feedback path is migrated. Do not delete its shared settings state prematurely.
  - Keep SettingsRepository out of `:data:repository` once its feature-owned implementation is established; retain the legacy adapter only for unmigrated callers.
- Verification:
  - GitHub repository, branch list, PR metadata, branch head commit, commit diff and combined status were inspected successfully.
  - Settings source and Gradle dependency declarations were fetched and reviewed.
  - PR head combined status returned an empty status list; no CI pass is claimed.
  - Gradle compilation/tests: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - `SettingsControlCenter` currently couples Settings UI to multiple shared state collections; moving the fragment before addressing these dependencies would violate the accepted module dependency direction or create duplicate feature implementations.
  - The existing legacy Settings repository implementation path was not fully located in this audit; locate its exact source and inspect the settings read/write RPCs and payloads before implementing the feature-owned data module.
  - PR #43 remains Draft and the branch has no verified Gradle build result.
- Next action:
  1. Locate and inspect the exact `LegacySettingsRepository` implementation and the `TogglesFragment`/feature-toggle command flow; then define the Settings domain contract from the existing settings read/write behavior without changing RPCs, payloads or serialization.
- Handoff note:
  - Resume on `refactor/supplier-domain`; the latest verified PR #43 head at the end of this audit was `adeb13dc232ec51062e694449c55b672d21ee02e`. Recheck the PR head before editing because this SHA annotation is a follow-up documentation-only commit. Do not restart the Catalog, Supplier or Inventory work. Do not move SettingsFragment alone: first map and isolate the shared-state inputs used by SettingsControlCenter. Keep PR #43 Draft; do not merge or build an APK without explicit user authorization.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `2719e5330ec64373ee644a9e5f4174b9c1dce6db`
- Ending commit: `1d77c1d31a4df0bc6ebb785a13044b6fdcb31521` (last implementation / verification-workflow commit; this handoff record is a documentation-only follow-up commit).
- Scope: Establish the feature-owned Settings domain and direct Supabase data boundary; inject it into the existing Settings command ViewModel.
- Changed files:
  - `feature/settings/settings-domain/build.gradle.kts` — created the Kotlin/JVM Settings domain module.
  - `feature/settings/settings-domain/src/main/kotlin/com/mmbazaar/admin/domain/settings/SettingsRepository.kt` — added the feature-owned settings repository contract.
  - `feature/settings/settings-data/build.gradle.kts` and `feature/settings/settings-data/src/main/AndroidManifest.xml` — created the Android Settings data module with dependencies on core data/model and its own domain.
  - `feature/settings/settings-data/src/main/java/com/mmbazaar/admin/data/settings/SupabaseSettingsRepository.kt` — added direct Supabase reads/writes for global settings and storefront feature toggles.
  - `settings.gradle.kts` — registered `:feature:settings:settings-domain` and `:feature:settings:settings-data`.
  - `core/feature-contracts/build.gradle.kts` and `core/feature-contracts/src/main/kotlin/com/mmbazaar/admin/ui/FeatureRepositoryOwner.kt` — exposed the Settings domain contract at the composition boundary.
  - `app/build.gradle.kts` and `app/src/main/java/com/mmbazaar/admin/MMBazaarAdminApp.kt` — added the Settings data dependency and composed `SupabaseSettingsRepository`.
  - `feature/management-ui/build.gradle.kts` — added only the exported Settings domain dependency for the transitional SettingsViewModel.
  - `feature/management-ui/src/main/java/com/mmbazaar/admin/ui/settings/SettingsViewModel.kt` — replaced direct construction of `LegacySettingsRepository(AdminRepository(SupabaseClient(app)))` with injection from `FeatureRepositoryOwner.settingsRepository`.
  - `.github/workflows/verify-modules.yml` — added Settings domain and data module test tasks to the manual verification workflow.
  - `FEATURE_MIGRATION_STATUS.md` — updated the Settings status row and recorded this handoff.
- Completed:
  - Settings now has a feature-owned domain contract and an independent data implementation module.
  - App composition constructs `SupabaseSettingsRepository` and exposes it through `FeatureRepositoryOwner`.
  - SettingsViewModel no longer constructs `SupabaseClient`, `AdminRepository` or `LegacySettingsRepository` directly.
  - The new data implementation preserves `admin_get_settings`, `admin_save_settings`, the `global_config` and `feature_toggles` IDs, `p_id`/`p_data` payload keys, serialization through existing model classes, and the best-effort global-settings activity log side effect.
  - The manual verification workflow now includes `:feature:settings:settings-domain:test` and `:feature:settings:settings-data:testDebugUnitTest`.
- In progress:
  - SettingsViewModel is still physically located in `:feature:management-ui`; it is a transitional command boundary only.
  - SettingsFragment and TogglesFragment still read/write screen state and task feedback through `AdminViewModel`.
  - SettingsControlCenter still reads dashboard, order, product, customer, activity and sync state from `AdminViewModel`; it must be isolated before Settings UI can be moved into a dependency-safe `:feature:settings:settings-ui`.
- Pending / not changed:
  - No `:feature:settings:settings-ui` module was created and no Settings Fragment/layout/resource was moved.
  - `LegacySettingsRepository` and the old `:data:repository` SettingsRepository compatibility contract remain in place pending a complete call-site audit and screen migration.
  - Shared Settings state, feature-toggle state, refresh orchestration and feedback still remain in `AdminViewModel`.
  - No Supabase schema, RPC name/signature, setting ID, payload key, serialized model field, RLS/role check or cache behavior was changed.
  - No Kotlin unit tests, Gradle compilation, APK build or device test was run.
- Architecture / dependency decisions:
  - The new modules follow the accepted feature-first path: `:feature:settings:settings-domain` and `:feature:settings:settings-data`.
  - `settings-data -> settings-domain`; `settings-data -> core:data/core:model`; `settings-domain -> core:model`.
  - The app composition root owns the concrete Supabase implementation. Feature UI consumes only the Settings domain contract through the application owner; it must not depend on the Settings data module.
  - The transitional `:feature:management-ui` dependency on Settings domain is an exported-contract dependency, not a dependency on another feature's implementation. Remove it when SettingsViewModel moves to settings-ui.
  - Do not move SettingsControlCenter unchanged into settings-ui: it is currently coupled to cross-feature shared state. Extract narrow read contracts or migrate the required operational data owners before moving the helper.
- Verification:
  - Re-fetched and inspected the current branch, PR #43, commit and exact source files before editing.
  - Verified the new module registration, app composition, repository interface implementation and transitional ViewModel injection by reading the committed source files.
  - Confirmed the verification workflow is **manual-only** (`workflow_dispatch`) and explicitly does not build/upload an APK.
  - The available GitHub connection exposes workflow-run reads but no workflow-dispatch action; therefore the manual verification workflow could not be triggered from this session.
  - GitHub Actions run for this new commit: **Not run / no run found**.
  - Gradle compilation and unit tests: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - New Kotlin and Gradle changes are not compile-verified. In particular, the Settings data module must be included in the manual workflow and its tasks must pass before the implementation can be marked Done.
  - The existing Settings screens still depend on shared AdminViewModel state; moving them prematurely would violate the module dependency rules.
  - PR #43 remains Draft. Do not merge or build an APK without explicit user authorization.
- Next action:
  1. Extract Settings state/query ownership from `AdminViewModel` into SettingsViewModel using the new SettingsRepository plus narrow exported contracts for any cross-feature data needed by SettingsControlCenter; then create `:feature:settings:settings-ui` and move SettingsFragment/TogglesFragment only after their dependencies are feature-safe.
- Handoff note:
  - Continue on `refactor/supplier-domain` / PR #43 from the live PR head after this documentation-only handoff commit. Settings now has domain/data modules and app composition, but Settings UI ownership is not migrated. Keep the PR Draft, do not alter the accepted architecture/safety rules, and do not repeat Catalog, Supplier or Inventory work.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `db4f501eb897f1f279ddf1482990fd923d72b460`
- Ending commit: `425d3efcd4e25a5ab3d34136039f166b0f05cc6b` (last implementation commit; this handoff record is a documentation-only follow-up).
- Scope: Move Settings and storefront feature-toggle state reads into the feature-owned SettingsViewModel while preserving existing shared task feedback and refresh behavior.
- Changed files:
  - `feature/management-ui/src/main/java/com/mmbazaar/admin/ui/settings/SettingsViewModel.kt` — added StateFlows for GlobalSettings and FeatureToggles, repository-backed refresh, guarded load-error state, and state updates after successful writes.
  - `feature/management-ui/src/main/java/com/mmbazaar/admin/ui/settings/SettingsFragment.kt` — observes settings from SettingsViewModel, triggers feature-owned refresh and surfaces load errors through the existing admin feedback path.
  - `feature/management-ui/src/main/java/com/mmbazaar/admin/ui/settings/TogglesFragment.kt` — observes feature toggles from SettingsViewModel, triggers repository refresh and surfaces load errors.
  - `FEATURE_MIGRATION_STATUS.md` — updated the Settings state ownership status and appended this handoff.
- Completed:
  - SettingsViewModel now owns the screen's GlobalSettings and FeatureToggles StateFlows.
  - Both SettingsFragment and TogglesFragment render their primary settings/toggle state from SettingsViewModel rather than collecting those two state flows from AdminViewModel.
  - Refresh failures are caught and exposed through `loadError`; the existing admin feedback UI displays the error instead of allowing a repository exception to escape the ViewModel coroutine.
  - Successful saves update the feature-owned state only after the repository write succeeds.
  - Existing `AdminViewModel.runTask` remains in use for the current save feedback and shared settings refresh, preserving the legacy compatibility state for other screens.
- In progress:
  - SettingsControlCenter still reads cross-feature dashboard/order/product/customer/activity/sync data from AdminViewModel.
  - SettingsFragment and TogglesFragment still use AdminViewModel for task feedback and legacy refresh orchestration.
  - SettingsViewModel remains under `:feature:management-ui`; the dedicated settings-ui module has not yet been created.
- Pending / not changed:
  - No cross-feature data contracts or SettingsControlCenter snapshot were introduced.
  - No SettingsFragment/TogglesFragment source, resources or navigation destination was moved into a new Gradle UI module.
  - No legacy AdminViewModel settings/toggle fields were removed because other screens and the control center may still consume them.
  - No Supabase RPCs, payload keys, serialization fields, cache semantics or role checks were changed.
  - Gradle compilation, unit tests, APK build and device tests: **Not run**.
- Architecture / dependency decisions:
  - Settings state now has a feature-owned owner, but the shared AdminViewModel remains a compatibility source for the control center and task orchestration.
  - Do not remove `:feature:management-ui -> core:state` until all remaining management consumers, including SettingsControlCenter, are moved or their dependencies are represented by stable exported contracts.
  - Keep cross-feature collaboration at domain/API boundaries; do not make settings-ui depend on another feature's data or UI module.
- Verification:
  - Re-read the updated SettingsViewModel, SettingsFragment and TogglesFragment after commits.
  - Confirmed the two screen collectors now observe SettingsViewModel state and call its refresh method.
  - Confirmed load failures are captured and routed to existing feedback.
  - Gradle/workflow verification: **Not run**; the repository's verification workflow is manual-only and no dispatch action is available through the connected GitHub tools.
- Risks / blockers:
  - New state wiring is not compile-verified.
  - The control center remains the largest Settings UI dependency blocker; moving the screens before isolating it would preserve a forbidden dependency.
  - PR #43 remains Draft; no merge or APK build without explicit user authorization.
- Next action:
  1. Replace SettingsControlCenter's direct AdminViewModel access with a narrow SettingsControlCenterData contract and injected actions, sourcing required data through exported feature-domain contracts; then move SettingsViewModel, SettingsFragment, TogglesFragment, control-center helper and their resources into `:feature:settings:settings-ui`.
- Handoff note:
  - Continue from the live PR #43 head after this documentation-only commit. Settings now has domain/data modules and feature-owned settings/toggle StateFlows, but UI module ownership and control-center state isolation remain incomplete. Keep the PR Draft and preserve all existing backend and safety contracts.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `33c2337c070bdb0ccec4f36aa194da10624b65ca`
- Ending commit: `7af6eedd22082eeff84fe9d760f0bbdccfd5b939` (Settings ViewModel module extraction; this handoff entry is a documentation-only follow-up).
- Scope: Move SettingsViewModel into its own feature UI Gradle module without moving screens that still depend on the legacy shared control-center state.
- Changed files:
  - `feature/settings/settings-ui/build.gradle.kts` — created the Android Settings UI module with dependencies on Settings domain, shared models, feature composition contract and lifecycle APIs.
  - `feature/settings/settings-ui/src/main/AndroidManifest.xml` — added the module manifest.
  - `feature/settings/settings-ui/src/main/java/com/mmbazaar/admin/ui/settings/SettingsViewModel.kt` — moved the existing SettingsViewModel source unchanged into the Settings UI source set.
  - `feature/management-ui/src/main/java/com/mmbazaar/admin/ui/settings/SettingsViewModel.kt` — removed the old source location to avoid duplicate ViewModel classes.
  - `feature/management-ui/build.gradle.kts` — replaced the direct Settings domain dependency with the Settings UI module dependency so existing Settings fragments can consume the feature-owned ViewModel.
  - `settings.gradle.kts` — registered `:feature:settings:settings-ui`.
  - `.github/workflows/verify-modules.yml` — added the Settings UI unit-test task to manual verification.
  - `FEATURE_MIGRATION_STATUS.md` — updated Settings ViewModel ownership and appended this handoff.
- Completed:
  - SettingsViewModel is now compiled from the dedicated `:feature:settings:settings-ui` source set, not from generic management-ui.
  - The ViewModel package and class name are preserved, so current Fragment call sites keep their existing imports and IDs.
  - management-ui consumes the Settings UI module only as a transitional screen host; it does not depend on Settings data.
- In progress:
  - SettingsFragment, TogglesFragment and SettingsControlCenter remain in management-ui.
  - SettingsControlCenter still reads dashboard/order/product/customer/activity/sync values from AdminViewModel, and its SEO save path still uses the legacy repository.
  - Fragment task feedback still uses AdminViewModel.runTask/showMsg.
- Pending / not changed:
  - No screen, layout, navigation key, backend RPC, payload, serialization field, cache behavior, role check or accounting rule was changed.
  - No AdminViewModel shared state was removed.
  - No new cross-feature data contract was introduced; control-center isolation remains the prerequisite for moving the screens.
  - Gradle compilation/tests, APK build and device verification: **Not run**.
- Architecture / dependency decisions:
  - `:feature:settings:settings-ui -> :feature:settings:settings-domain`, `:core:model` and `:core:feature-contracts`; management-ui depends on settings-ui only to host the existing Settings fragments.
  - Settings UI does not depend on another feature's data or UI implementation.
  - The accepted feature-first structure is unchanged; this is a staged source ownership move, not completion of Settings migration.
- Verification:
  - Verified the old source blob existed on the live PR head and moved that exact source blob into the new module path.
  - Verified module registration and dependency declarations through the resulting Git tree.
  - Manual workflow remains `workflow_dispatch`; no workflow dispatch action is exposed in the connected GitHub tools.
  - Gradle compilation/unit tests: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - The new module and dependency graph are not compile-verified.
  - The Settings screens cannot yet move safely because the control center still reaches through AdminViewModel for several feature-owned datasets and a legacy save path.
  - PR #43 remains Draft; do not merge or build an APK without explicit authorization.
- Next action:
  1. Replace SettingsControlCenter's AdminViewModel constructor dependency with a narrow immutable snapshot/action contract; populate it at the composition boundary through exported feature-domain repositories, then move the helper and screens only after all direct legacy references are removed.
- Handoff note:
  - Continue from the resulting PR head, re-read this status file first, and keep the Settings screens in management-ui until their cross-feature data and task-feedback dependencies are isolated. Keep PR #43 Draft.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `57d65dbb4c10815707fe5eed411b97717b516eb3`
- Ending commit: `59b67fba089618bfc52c9525401ec6e8c955bb25` (implementation commit; this documentation-only follow-up records the final handoff SHA).
- Scope: Remove the SettingsControlCenter helper's direct dependency on the application-wide AdminViewModel by introducing an immutable read model and an explicit save action.
- Changed files:
  - `feature/management-ui/src/main/java/com/mmbazaar/admin/ui/settings/SettingsControlCenter.kt` — added `SettingsControlCenterData` containing the exact settings, dashboard, product, order, customer, category, activity and refresh values used by the helper; changed the helper to read through a snapshot provider and call an injected settings-save action; removed its AdminViewModel import and all direct AdminViewModel/repository accesses.
  - `feature/management-ui/src/main/java/com/mmbazaar/admin/ui/settings/SettingsFragment.kt` — assembles the immutable snapshot from current transitional state owners and injects SEO save through `SettingsViewModel.saveSettings`, preserving the existing AdminViewModel task-feedback behavior.
  - `FEATURE_MIGRATION_STATUS.md` — updated the Settings status row and appended this handoff.
- Completed:
  - `SettingsControlCenter` no longer knows about `AdminViewModel` or `AdminRepository`.
  - The helper receives a point-in-time immutable data contract and one explicit write callback; the SEO write now routes through the feature-owned SettingsRepository via SettingsViewModel instead of calling the legacy repository directly.
  - Existing dialog text, CSV/export content, search results, invoice selection, settings calculations, navigation keys and local preference behavior are preserved.
- In progress:
  - `SettingsFragment` still assembles the snapshot from AdminViewModel compatibility state for cross-feature data and continues to use AdminViewModel for task feedback.
  - `SettingsFragment` and `TogglesFragment` remain in `:feature:management-ui`; moving them requires a dedicated screen-host and resource/navigation dependency review.
- Pending / not changed:
  - No feature-domain API or cross-feature data module dependency was introduced.
  - No Supabase schema/RPC/payload, serialization field, cache key, role check, accounting behavior, layout, screen ID or navigation key changed.
  - No legacy AdminViewModel state or AdminRepository method was deleted.
  - Gradle compilation, unit tests, APK build and device verification: **Not run**.
- Architecture / dependency decisions:
  - `SettingsControlCenterData` is a read-only UI projection owned by the Settings presentation package; its callback is the only write action.
  - The current fragment is the temporary composition boundary. It reads compatibility state and passes values to the helper; the helper itself has no cross-feature state owner dependency.
  - The SEO save action now uses `:feature:settings:settings-ui` ViewModel and its exported SettingsRepository boundary.
  - Do not move the screen helper to a separate module until its Android resource/FileProvider and navigation dependencies are audited.
- Verification:
  - Source-level audit confirmed every former helper access to settings/dashboardStats/products/orders/users/categories/logs/isRefreshing is represented in `SettingsControlCenterData`.
  - Source-level audit confirmed `SettingsControlCenter.kt` contains no `AdminViewModel`, `viewModel` or `AdminRepository` reference.
  - Gradle compilation/unit tests: **Not run**; manual GitHub workflow is `workflow_dispatch` and connected GitHub actions expose no workflow dispatch operation.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - The fragment still owns transitional snapshot assembly from AdminViewModel. A later extraction must provide these datasets through exported domain contracts or a stable cross-feature read model without adding UI-to-data or feature-data-to-feature-data dependencies.
  - The code changes are not compile-verified.
  - PR #43 remains Draft; no APK build or merge was performed.
- Next action:
  1. Inspect available exported Orders/Catalog/Customer/Finance/Operations domain APIs and current app composition. Introduce only the smallest stable Settings control-center read contract that can be populated at the composition boundary without depending on another feature's data module; then remove the remaining AdminViewModel dependency from SettingsFragment/TogglesFragment task feedback/refresh in a separate safe step.
- Handoff note:
  - Continue from the resulting PR head after this status update. The helper no longer depends on AdminViewModel, but its snapshot provider is still temporarily backed by AdminViewModel state in SettingsFragment. Keep the PR Draft and do not claim build/test success.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `2d55ae6d0a234aa8b69a182ee9c22d5a3b166582`
- Ending commit: `eac5767d43fdf90809ce91a5fe27f41b2427f68c` (source implementation; this entry is committed in a documentation-only follow-up).
- Scope: Extract the Staff / Operations repository boundary into its own feature domain and data modules.
- Changed files:
  - `feature/operations-domain/build.gradle.kts` — added a Kotlin/JVM domain module depending on `:core:model`.
  - `feature/operations-domain/src/main/kotlin/com/mmbazaar/admin/domain/operations/OperationsRepository.kt` — moved the OperationsRepository contract out of the legacy data/repository contracts package; retained staff and activity-log method signatures.
  - `feature/operations-data/build.gradle.kts` — added an Android library module depending only on core data/model and its own domain.
  - `feature/operations-data/src/main/java/com/mmbazaar/admin/data/operations/SupabaseOperationsRepository.kt` — added the independent Supabase implementation for staff CRUD/blocking and activity-log fetch/write, preserving existing REST paths, payload keys, ordering, limit and UTC audit timestamp behavior.
  - `core/feature-contracts/src/main/kotlin/com/mmbazaar/admin/ui/FeatureRepositoryOwner.kt` — exposed OperationsRepository at the app composition boundary.
  - `app/src/main/java/com/mmbazaar/admin/MMBazaarAdminApp.kt` — wired SupabaseOperationsRepository as the Operations implementation.
  - `feature/management-ui/src/main/java/com/mmbazaar/admin/ui/staff/OperationsViewModel.kt` — removed direct construction of SupabaseClient/AdminRepository/LegacyOperationsRepository and now resolves OperationsRepository from FeatureRepositoryOwner.
  - `data/repository/src/main/java/com/mmbazaar/admin/data/repository/LegacyFeatureRepositoryAdapters.kt` — removed LegacyOperationsRepository.
  - `data/repository/src/main/java/com/mmbazaar/admin/data/repository/contracts/OperationsRepository.kt` — deleted the obsolete contract after moving it to the feature domain.
  - `settings.gradle.kts` — registered operations-domain and operations-data.
  - `app/build.gradle.kts` — added operations domain/data composition dependencies.
  - `.github/workflows/verify-modules.yml` — added operations-domain tests and operations-data unit-test task to the manual verification workflow.
  - `FEATURE_MIGRATION_STATUS.md` — updated Staff / Operations status and this handoff.
- Completed:
  - Operations now has its own domain contract and independent data implementation; the implementation no longer delegates to AdminRepository.
  - The application composition root provides OperationsRepository, and OperationsViewModel consumes that injected boundary.
  - The legacy Operations adapter and duplicate contract were removed.
  - Existing staff REST paths, create/update behavior, activation payload, activity_logs ordering/limit, best-effort audit write, action/by/at keys and UTC timestamp format were preserved.
- In progress:
  - OperationsViewModel currently exposes the two staff write commands used by the transitional screen path; the staff/activity list state and screen wiring still remain in the shared AdminViewModel/management UI.
  - Other AdminRepository operations and compatibility adapters remain until their call sites are migrated.
- Pending / not changed:
  - No database schema, RPC, RLS, staff role semantics, serialized model fields, navigation IDs or screen behavior intentionally changed.
  - No other feature's data module is referenced by Operations domain or data.
  - Gradle compilation, unit tests, APK build and device verification: **Not run**.
- Architecture / dependency decisions:
  - `:feature:operations-domain` depends on `:core:model`; `:feature:operations-data` depends on `:core:data`, `:core:model` and its own domain only.
  - App composition owns the concrete SupabaseOperationsRepository instance through FeatureRepositoryOwner.
  - The old data/repository Operations contract and adapter were retired; AdminRepository's underlying methods remain temporarily for other shared state/callers and were not deleted.
- Verification:
  - Static source review confirmed the new Operations implementation contains direct Supabase operations and no AdminRepository dependency.
  - Static source review confirmed OperationsViewModel resolves the repository through FeatureRepositoryOwner.
  - Gradle compilation/unit tests: **Not run**. The verification workflow remains manual-only; no workflow run was triggered.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - This source change is not compile-verified. Check Android library module configuration and SupabaseClient API compatibility in the manual workflow before considering the boundary Done.
  - Shared staff and activity-log state still depends on AdminViewModel/AdminRepository; this extraction does not claim complete Operations screen migration.
  - PR #43 remains Draft; no APK build or merge was performed.
- Next action:
  1. Move staff and activity-log list/query ownership into OperationsViewModel using the new OperationsRepository, then replace the shared AdminViewModel staff/log reads at the Operations screen boundary without changing refresh behavior.
- Handoff note:
  - Continue from the actual branch head after this documentation update. The Operations repository implementation is independent, but shared list state is still transitional. Keep PR #43 Draft and do not claim build/test success.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `97a0e2191df92ea29f4c42996a07beb863e4e54c`
- Ending commit: `f717d84b3a4a63e8f7815bc2465c679d4b55ee66` (source implementation including the realtime refresh isolation follow-up; this handoff is committed in a documentation-only follow-up).
- Scope: Move Staff / Operations list-query and state ownership from the shared AdminViewModel to OperationsViewModel.
- Changed files:
  - `feature/management-ui/src/main/java/com/mmbazaar/admin/ui/staff/OperationsViewModel.kt` — added staff/activity StateFlows, lazy initial loads, explicit refresh methods, independent per-table realtime collectors and staff task feedback/refresh.
  - `feature/management-ui/src/main/java/com/mmbazaar/admin/ui/sections/ManagementFragments.kt` — Staff and Activity screens now collect OperationsViewModel state; manual refresh routes through OperationsRepository-backed feature methods; staff block action uses the feature task boundary.
  - `feature/management-ui/src/main/java/com/mmbazaar/admin/ui/sections/CustomerCommunicationDialogs.kt` — staff create/update now uses OperationsViewModel task handling and refresh.
  - `core/data/src/main/java/com/mmbazaar/admin/data/remote/RealtimeTableEvents.kt` — added a generic process-wide table-change event stream for feature-owned refresh subscribers.
  - `core/data/src/main/java/com/mmbazaar/admin/data/remote/SupabaseClient.kt` — publishes realtime table identifiers while preserving the existing callback used by AdminViewModel.
  - `FEATURE_MIGRATION_STATUS.md` — updated the Staff / Operations and cross-cutting ViewModel status and recorded this handoff.
- Completed:
  - OperationsViewModel now owns staff and activity-log list state and fetches both through OperationsRepository.
  - Staff and Activity list rendering no longer reads `AdminViewModel.staff` or `AdminViewModel.logs`.
  - Manual list refresh, initial load, staff create/update/block and realtime table changes refresh the Operations-owned state.
  - Existing AdminViewModel realtime callback remains intact; the generic event stream allows Operations to refresh independently without a dependency on another feature's data module.
- In progress:
  - Legacy `AdminViewModel` staff/log StateFlows and refresh cases remain as transitional compatibility paths; remove them only after auditing all remaining callers.
  - Staff and Activity UI, dialogs and OperationsViewModel still reside in `:feature:management-ui`; a dedicated `:feature:operations-ui` extraction remains pending.
- Pending / not changed:
  - No database schema, RPC, RLS, staff role semantics, serialized model fields, navigation keys or visible screen behavior intentionally changed.
  - No other feature's data module is referenced by Operations domain or data.
  - Gradle compilation, unit tests, APK build and device verification: **Not run**.
- Architecture / dependency decisions:
  - Added a generic realtime table event contract in `:core:data`; SupabaseClient publishes table identifiers and OperationsViewModel refreshes through its own OperationsRepository.
  - Operations UI still depends on its own domain contract through the existing app-composed repository boundary; no UI-to-data dependency was added.
  - Legacy AdminViewModel fields remain temporarily to avoid removing potentially active compatibility consumers before a complete call-site audit.
- Verification:
  - Static review of the source commit diffs confirmed the Staff and Activity collectors now use OperationsViewModel and feature repository refresh paths; separate realtime collectors prevent an unrelated table event from cancelling another table's refresh.
  - Verified the source branch advanced through `5cae40c844665a38d6aaab413e4ec762d7849bfe` and `f717d84b3a4a63e8f7815bc2465c679d4b55ee66`; PR #43 remains open, Draft and unmerged.
  - Gradle compilation/unit tests: **Not run**. No workflow was triggered.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - Source changes are not compile-verified.
  - The generic realtime event stream is process-wide and best-effort (`tryEmit`); its bounded buffer may drop events under unusually heavy event pressure.
  - Staff and Activity screen code is still packaged in management-ui and must be extracted before the Operations UI boundary is complete.
- Next action:
  1. Inspect section routing, navigation contracts, shared layout/resource ownership and Gradle dependencies, then extract Staff and Activity presentation into a dedicated `:feature:operations-ui` module without changing existing navigation keys or screen behavior.
- Handoff note:
  - Continue from the actual branch head after this documentation update. Operations list state is feature-owned at the screen boundary, but legacy AdminViewModel copies and the shared management-ui screen package remain transitional. Keep PR #43 Draft and do not claim build/test success.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `711e2a872176a201186240d9965ef5ffb2fe3cc7`
- Ending commit: `17966492351b73c7524907461e36dbdf2f09d830` (Settings state isolation source implementation; this handoff is a documentation-only follow-up).
- Scope: Remove SettingsFragment and TogglesFragment dependence on the application-wide AdminViewModel and move control-center snapshot ownership into SettingsViewModel.
- Changed files:
  - `feature/settings/settings-ui/src/main/java/com/mmbazaar/admin/ui/settings/SettingsViewModel.kt` — added the immutable SettingsControlCenterData state, feature-scoped cross-domain reads, cancellation-safe best-effort refresh, and Settings-owned message/task feedback.
  - `feature/settings/settings-ui/build.gradle.kts` — added direct dependencies on the exported Dashboard, Orders, Catalog, Customer, Finance and Operations domain APIs used by the Settings presentation aggregator.
  - `feature/management-ui/src/main/java/com/mmbazaar/admin/ui/settings/SettingsFragment.kt` — reads the control-center snapshot from SettingsViewModel and routes settings/SEO save feedback through its task boundary; removed AdminViewModel access.
  - `feature/management-ui/src/main/java/com/mmbazaar/admin/ui/settings/TogglesFragment.kt` — routes toggle save/no-change/error feedback through SettingsViewModel; removed AdminViewModel access.
  - `feature/management-ui/src/main/java/com/mmbazaar/admin/ui/settings/SettingsControlCenter.kt` — removed the read-model declaration now owned by the Settings UI module; helper remains presentation-only.
  - `FEATURE_MIGRATION_STATUS.md` — updated Settings ownership status and recorded this handoff.
- Completed:
  - SettingsFragment and TogglesFragment no longer import, instantiate or call AdminViewModel.
  - SettingsControlCenter no longer reads shared application state; it consumes the immutable snapshot supplied by SettingsViewModel.
  - The snapshot is assembled through exported feature repository contracts from FeatureRepositoryOwner. No feature data module is referenced by Settings UI.
  - Settings and toggle save actions now use SettingsViewModel task/message handling, including success and failure feedback.
  - Control-center refresh retains the last known state when individual feature reads fail and rethrows coroutine cancellation instead of swallowing it.
- In progress:
  - Settings screens and helper still reside in `:feature:management-ui`; moving them to the dedicated Settings UI module remains pending.
  - Legacy AdminViewModel settings/toggle state and refresh paths remain as transitional compatibility code until remaining callers are audited.
- Pending / not changed:
  - No screen layout, IDs, navigation key, Supabase table/RPC contract, serialization field, role check, or persisted setting/toggle behavior intentionally changed.
  - No AdminViewModel or AdminRepository fields/methods were deleted.
  - Gradle compilation/unit tests, APK build and device verification: **Not run**.
- Architecture / dependency decisions:
  - Settings UI depends on exported domain APIs only: Dashboard, Orders, Catalog, Customer, Finance and Operations; it does not depend on their UI or data modules.
  - SettingsViewModel is the temporary aggregation boundary for the Settings control-center snapshot; the SettingsControlCenter helper remains unaware of repositories and shared ViewModels.
  - Existing FeatureRepositoryOwner app composition remains the source of concrete repositories.
- Verification:
  - Fetched the committed source files from the live branch and statically confirmed SettingsFragment, TogglesFragment and SettingsControlCenter contain no AdminViewModel/AdminRepository references.
  - Confirmed both fragments subscribe to SettingsViewModel messages before starting refresh and that the settings-ui Gradle file declares each referenced domain module.
  - Confirmed PR #43 remains open, Draft and unmerged at source commit `17966492351b73c7524907461e36dbdf2f09d830`.
  - Gradle compilation/unit tests: **Not run**; no manual workflow dispatch was available through the connected GitHub actions.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - The new settings-ui cross-domain dependency graph and Kotlin source are not compile-verified.
  - Settings refresh now performs its own feature repository reads while legacy AdminViewModel refresh remains active, so duplicate network requests may occur until the compatibility refresh path is retired.
  - The message event carries an error flag, but the current fragments use Toast presentation for both success and failure; visual feedback styling may differ from the legacy toast event.
- Next action:
  1. Inspect section routing, navigation contracts, shared layout/resource ownership and Gradle dependencies, then extract Staff and Activity presentation into a dedicated `:feature:operations-ui` module without changing existing navigation keys or screen behavior.
- Handoff note:
  - This work addresses the Settings control-center dependency blocker in parallel with the latest Operations handoff. Continue from the live PR #43 head, preserve the Settings UI's exported-domain-only dependency direction, keep PR #43 Draft, and do not claim build/test success.

### 2026-12-13 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `2bb489a07823c3ded5f1b5614d64cbe7abee0f88`
- Ending commit: `b531faa0ec7eed9fbaaca498a8396469a73c86cf` (source implementation; this handoff is committed in a documentation-only follow-up).
- Scope: Establish the dedicated Operations UI module boundary as the first dependency-safe extraction step.
- Changed files:
  - `feature/operations-ui/build.gradle.kts` — added an Android library UI module depending on core model/data, feature contracts and its own Operations domain only.
  - `feature/operations-ui/src/main/java/com/mmbazaar/admin/ui/staff/OperationsViewModel.kt` — moved OperationsViewModel unchanged from management-ui into the dedicated module, preserving its package and state/query/command behavior.
  - `feature/management-ui/build.gradle.kts` — added a dependency on the new operations-ui module so existing Staff/Activity screen code can continue using OperationsViewModel.
  - `settings.gradle.kts` — registered `:feature:operations-ui`.
  - `FEATURE_MIGRATION_STATUS.md` — updated Operations and management UI status and recorded this handoff.
- Completed:
  - OperationsViewModel is now compiled from the dedicated Operations UI module source set rather than management-ui.
  - The existing Kotlin package and public ViewModel API remain unchanged, avoiding screen call-site and navigation-key changes in this step.
  - The new module depends on the Operations domain contract and shared core APIs; it has no dependency on management-ui or another feature's data module.
- In progress:
  - Staff and Activity list fragments, dialogs, adapters and presentation still live in `:feature:management-ui`; the UI extraction is not complete.
  - Existing management-ui continues to depend on the new operations-ui module as a temporary host integration.
- Pending / not changed:
  - No navigation key, screen ID, layout, user-visible text, Supabase table/RPC contract, payload, role behavior or business rule was intentionally changed.
  - Legacy AdminViewModel staff/log compatibility state and refresh paths remain pending a full call-site audit.
  - Gradle compilation, unit tests, APK build and device verification: **Not run**.
- Architecture / dependency decisions:
  - Added `:feature:operations-ui -> :feature:operations-domain`, `:feature:operations-ui -> :core:data/:core:model/:core:feature-contracts`, and temporary `:feature:management-ui -> :feature:operations-ui`.
  - Kept the ViewModel package name stable to avoid changing existing references; package relocation can be considered only after the full UI module extraction and import audit.
- Verification:
  - Inspected the latest PR #43 head, AGENTS.md, ARCHITECTURE.md, FEATURE_MIGRATION_STATUS.md, OperationsViewModel, management section routing/presentation, AdminNavigator, and relevant Gradle files.
  - Confirmed the branch ref update succeeded to source commit `b531faa0ec7eed9fbaaca498a8396469a73c86cf`.
  - Gradle compilation/unit tests: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - New Gradle module and transitive dependency resolution are not compile-verified.
  - Staff/Activity screen implementation remains in the shared ManagementFragments and dialog files; this step only relocates the feature ViewModel.
- Next action:
  1. Extract Staff and Activity screen fragments plus their dedicated presentation adapter/dialog dependencies into `:feature:operations-ui`, then rewire the existing management section route through the current navigation contract without changing the existing keys or screen behavior.
- Handoff note:
  - Continue from source commit `b531faa0ec7eed9fbaaca498a8396469a73c86cf`. Do not move generic management dialogs or shared list adapters unless they are made Operations-specific; preserve shared functionality for the other management sections. Keep PR #43 Draft and do not claim build/test success.

### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `018b30ee0aa9bc77e8196bf3cbd119f9a87d91e4`
- Ending commit: `b994edeadd043a289b06dcd0d02ce4b6e812e406` (source implementation; this handoff is a documentation-only follow-up).
- Scope: Move Staff and Activity screen entry points into the dedicated Operations UI module.
- Changed files:
  - `feature/operations-ui/src/main/java/com/mmbazaar/admin/ui/staff/OperationsListFragment.kt` — added a feature-owned Staff/Activity screen using OperationsViewModel, shared list layout, search, refresh, staff create/edit/block/unblock and activity-log rendering.
  - `feature/operations-ui/build.gradle.kts` — added dependencies on core UI resources, Material, Fragment, RecyclerView, SwipeRefresh and lifecycle APIs needed by the new screen.
  - `feature/admin-shell-ui/src/main/java/com/mmbazaar/admin/ui/MainActivity.kt` — routes existing `staff` and `activity` keys to OperationsListFragment; keys remain unchanged.
  - `feature/admin-shell-ui/build.gradle.kts` — added the direct Operations UI dependency required by shell navigation.
  - `.github/workflows/verify-modules.yml` — added `:feature:operations-ui:testDebugUnitTest` to the manual verification command.
  - `FEATURE_MIGRATION_STATUS.md` — updated Operations screen ownership and this handoff.
- Completed:
  - MainActivity now opens the Operations feature screen for the existing Staff and Activity keys.
  - The new screen reads and refreshes OperationsViewModel state; it does not access AdminViewModel or another feature's data implementation.
  - Staff create/edit validation, existing role choices, block/unblock confirmation, search, manual refresh and Activity Log rendering are implemented in Operations UI.
  - Existing shared list layout and item row bindings are reused from core UI; no duplicate layout resource was introduced.
- In progress:
  - Old Staff/Activity branches and the Staff dialog extension remain in ManagementFragments/CustomerCommunicationDialogs as unreachable compatibility code; remove them only after auditing helper references and remaining call sites.
- Pending / not changed:
  - No database schema, Supabase REST/RPC contract, RLS, role semantics, model serialization, existing navigation keys or backend behavior intentionally changed.
  - No legacy AdminViewModel staff/log compatibility state was deleted.
- Architecture / dependency decisions:
  - `:feature:admin-shell-ui` depends on `:feature:operations-ui` and performs navigation through the existing shell boundary.
  - `:feature:operations-ui` depends on `:core:ui`, its own Operations domain and shared core contracts; it does not depend on `:feature:management-ui` or any feature data module.
  - The existing `fragment_list_with_fab` and `item_simple_row` bindings are reused from `:core:ui`.
- Verification:
  - Confirmed the source files, Gradle dependencies, navigation route and workflow change are present on the live branch after commit.
  - Gradle compilation/unit tests: **Not run**.
  - Manual GitHub verification workflow: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - New fragment and dependency graph have not been compile-verified.
  - Old ManagementListFragment Staff/Activity branches remain in source but are no longer selected by MainActivity.
- Next action:
  1. Audit Staff/Activity helper references, remove the now-dead branches and Staff-only dialog extension from management-ui, then remove its temporary Operations UI dependency if no remaining references exist.
- Handoff note:
  - Continue from source commit `b994edeadd043a289b06dcd0d02ce4b6e812e406`. Keep PR #43 Draft; do not build an APK or merge without explicit approval.

### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `70797e93ef69bad805d411bd26d4aa7f62a7def9`
- Ending commit: `3995d36817daefd26db0c6e7b54ec354c13c87f4` (source and status update committed together).
- Scope: Remove obsolete Staff and Activity presentation code from the generic Management UI after the dedicated Operations routes were verified.
- Changed files:
  - `feature/management-ui/src/main/java/com/mmbazaar/admin/ui/sections/ManagementFragments.kt` — removed Staff/Activity empty states, titles/descriptions, FAB action, refresh branches, StateFlow collectors and OperationsViewModel dependency. Generic management screens continue to use their existing AdminViewModel and feature-specific presentation ViewModels.
  - `feature/management-ui/src/main/java/com/mmbazaar/admin/ui/sections/CustomerCommunicationDialogs.kt` — deleted; audit confirmed this file contained only the Staff create/edit dialog extension and its call site was removed with the legacy Staff branch.
  - `feature/management-ui/build.gradle.kts` — removed the now-unneeded `:feature:operations-ui` dependency.
  - `FEATURE_MIGRATION_STATUS.md` — updated Operations status and recorded this cleanup.
- Completed:
  - MainActivity remains the sole section-level routing point for the existing `staff` and `activity` keys, both routed to `OperationsListFragment`.
  - ManagementListFragment no longer imports or instantiates OperationsViewModel and has no Staff/Activity-specific rendering, refresh or mutation branch.
  - Staff dialog code is no longer duplicated in management-ui; the dedicated Operations screen owns its form and actions.
  - management-ui no longer depends on operations-ui, removing the temporary feature-to-feature UI dependency.
- Pending / not changed:
  - Legacy AdminViewModel staff/activity StateFlows, refresh cases and realtime callback remain transitional compatibility paths; they were not deleted because the full repository-wide caller audit and build verification are still pending.
  - No database schema, Supabase contract, RLS, staff role semantics, model serialization or navigation key was intentionally changed.
- Verification:
  - Static source audit confirmed no OperationsViewModel or Staff dialog references remain in ManagementFragments and management-ui Gradle dependencies.
  - Gradle compilation/unit tests: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - The new Operations fragment and module dependency graph remain unverified by Gradle; do not treat static source review as a successful build.
- Next action:
  1. Run repository-wide references for legacy AdminViewModel staff/activity state and refresh APIs, remove only proven-dead compatibility code after checking app composition and realtime callers, then compile/test the affected module graph.
- Handoff note:
  - Continue from the cleanup source commit and this status update. Keep PR #43 Draft; do not build an APK or merge without explicit approval.

### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `21973943ccc58749fac039c5e96d950a587aaf54`
- Ending commit: `2b73ed14ecc7d12ac2a60116df30e52c1b46c620`
- Scope: Remove the unused legacy Staff state/query path after the repository-wide screen call-site audit.
- Changed files:
  - `core/state/src/main/java/com/mmbazaar/admin/ui/AdminViewModel.kt` — removed the obsolete `staff` StateFlow, removed Staff from the legacy startup refresh list, and removed the legacy `staff` refresh branch. Staff screen reads and refreshes are owned by `:feature:operations-ui` / `OperationsViewModel`.
  - `FEATURE_MIGRATION_STATUS.md` — clarified that legacy activity-log state remains because Dashboard still consumes it, and recorded this audit and cleanup.
- Completed:
  - Audited the relevant screen and feature source files for legacy Staff/Activity state and refresh references, including app composition, shell navigation, dashboard, management screens, and Operations UI. This was a targeted call-site audit, not a complete scan of every repository file.
  - Confirmed Dashboard still collects `AdminViewModel.logs`; therefore the legacy activity-log StateFlow, refresh branch, and realtime path were deliberately retained.
  - Confirmed the new Operations screen loads Staff through `OperationsRepository` and its own ViewModel, so the old AdminViewModel Staff list/query was redundant.
  - Removed only the legacy Staff state and its startup refresh path. The generic Supabase realtime callback remains intact for other legacy tables; `RealtimeTableEvents` continues to notify OperationsViewModel about Staff and Activity Log changes.
- In progress:
  - Dashboard activity-log query/state still needs a feature-owned read path before the legacy `logs` state and `activity_logs` refresh case can be removed.
- Pending / not changed:
  - No changes to AdminRepository's backend methods, Supabase table names, realtime subscription, database schema, role checks, serialized models, navigation keys, or Staff create/edit/block behavior.
  - Gradle compilation/unit tests and the manual module verification workflow: **Not run**.
  - APK build/device verification: **Not run**.
- Architecture / dependency decisions:
  - Operations UI remains the sole owner of Staff screen state; no Dashboard-to-Operations UI dependency was introduced.
  - Legacy Activity Log state remains temporarily available to Dashboard until a domain-contract-based feature read path is wired.
- Verification:
  - Static source inspection of the relevant screen call sites confirmed Dashboard still reads `logs`, while the Staff screen uses OperationsViewModel; a full repository-wide reference scan remains outstanding.
  - Confirmed the branch head before editing was `21973943ccc58749fac039c5e96d950a587aaf54`.
  - Gradle compilation/tests: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - The full module graph remains uncompiled; this source-only cleanup must be verified by the repository's manual module workflow later.
- Next action:
  1. Move Dashboard's recent Activity Log query/state off AdminViewModel through an exported repository/domain contract, then remove the remaining legacy activity-log compatibility path only after all callers are migrated.
- Handoff note:
  - Keep PR #43 Draft. Do not build an APK or merge without explicit user authorization. Do not remove `logs` until Dashboard's collector is migrated.

### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `02585d68d79249f2b0b356da364c471a22c8c1db`
- Source implementation commit: `9fe35e8b1bcfa9858069757364e5cdef2caa9688`
- Scope: Move Dashboard's recent Activity Log read state off the application-wide AdminViewModel.
- Changed files:
  - `feature/dashboard-ui/src/main/java/com/mmbazaar/admin/ui/dashboard/DashboardActivityLogViewModel.kt` — added a Dashboard-owned ViewModel that reads through the exported `OperationsRepository` domain contract, owns the recent activity snapshot, loads lazily, and refreshes on the existing shared `activity_logs` realtime event.
  - `feature/dashboard-ui/src/main/java/com/mmbazaar/admin/ui/dashboard/DashboardFragment.kt` — Dashboard recent-activity widget now collects the Dashboard-owned state; initial load and pull-to-refresh include Activity Logs.
  - `core/state/src/main/java/com/mmbazaar/admin/ui/AdminViewModel.kt` — removed the legacy `logs` StateFlow, `activity_logs` refresh-list entry and legacy query branch. Other shared state and realtime handling remain unchanged.
  - `feature/dashboard-ui/build.gradle.kts` — added the exported feature repository contract and Operations domain API dependencies needed by the Dashboard-owned reader.
  - `core/feature-contracts/build.gradle.kts` — declared the Operations domain dependency required by its existing `FeatureRepositoryOwner.operationsRepository` contract.
  - `FEATURE_MIGRATION_STATUS.md` — updated the feature status and handoff.
- Completed:
  - Dashboard's recent Activity Log presentation no longer reads `AdminViewModel.logs`.
  - Activity Log data is fetched through the Operations domain repository contract; Dashboard UI does not depend on Operations UI or Operations data implementation.
  - Existing table identifier, realtime event publication, repository query ordering/limit, and visible Activity Log formatting are preserved.
  - Dashboard pull-to-refresh explicitly refreshes both its legacy dashboard data and its feature-owned recent Activity Log snapshot.
- In progress:
  - Dashboard still consumes the legacy AdminViewModel for its other shared dashboard datasets, search/filter state, role checks and refresh orchestration.
  - Operations screen continues to own its own Activity Log list; Dashboard uses a separate small snapshot for its widget.
- Pending / not changed:
  - No Supabase schema, table, query semantics, serialization, role checks, navigation, accounting or business logic were intentionally changed.
  - No broad removal of AdminRepository or other feature state was attempted.
- Verification:
  - Static source changes were committed to the existing branch after checking the current branch head.
  - Gradle compilation/unit tests: **Not run**.
  - Full repository-wide search for every remaining `AdminViewModel.logs` reference: **Not run**; the Dashboard's known collector was migrated and the legacy property/query removed.
  - Manual module verification workflow: **Not run**.
  - APK/device verification: **Not run**.
- Risks / blockers:
  - The module graph and Android ViewModel wiring remain uncompiled; the next verification pass must catch any Gradle or lifecycle integration issues.
  - Do not treat the static change as build-verified.
- Next action:
  1. Continue with the next feature-owned state/query extraction after checking the full call-site map; keep remaining AdminViewModel state until each feature's screens and refresh/realtime callers are migrated.
- Handoff note:
  - Continue from source commit `9fe35e8b1bcfa9858069757364e5cdef2caa9688`. Keep PR #43 Draft; do not build an APK or merge without explicit owner approval.

### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `5950b73066958c064c5d9b56716f1178d990c27c`
- Ending commit: pending until this documentation and workflow commit is created.
- Scope: Expand the manual module-verification task list and correct the documented module inventory.
- Changed files:
  - `.github/workflows/verify-modules.yml` — added unit-test tasks for the existing Catalog, Orders, Supplier, Inventory, Finance and Customer data modules, plus Supplier, Inventory, Finance and Customer UI modules. The workflow remains manual-only and does not assemble an APK.
  - `FEATURE_MIGRATION_STATUS.md` — corrected the target-gap inventory: Finance UI and Customer UI, and the six listed feature data modules already exist; Dashboard data and standalone Marketing UI/Data modules were not found in the current Gradle include list.
- Completed:
  - Confirmed the exact included Gradle project paths in `settings.gradle.kts`.
  - Confirmed the added data/UI modules apply the Android library plugin, so their verification task name is `testDebugUnitTest`.
  - Added the missing existing-module test tasks to the verification workflow.
- In progress:
  - Automated verification coverage is broader, but has not yet been executed.
  - Feature isolation, feature-owned state/query migration, authentication composition and removal of legacy AdminViewModel/AdminRepository remain incomplete.
- Pending / not changed:
  - No feature implementation, navigation, backend contract, Supabase behavior, database schema, or business logic changed.
  - No workflow run was triggered because the available GitHub connection exposes no workflow-dispatch action.
  - Gradle tests/compilation: **Not run**. APK/device verification: **Not run**.
- Architecture / dependency decisions:
  - Kept the workflow manual-only and verification-only; no push/PR trigger or APK-producing task was added.
- Verification:
  - Static inspection of `settings.gradle.kts`, the workflow and all ten affected module build files.
  - Gradle execution: **Not run**.
- Risks / blockers:
  - The new tasks are statically consistent with Android library plugins, but actual Gradle task configuration and test execution remain unverified.
- Next action:
  1. Run the manual verification workflow in GitHub Actions and resolve any task/configuration or compilation failures before continuing the next feature extraction.
- Handoff note:
  - PR #43 remains Draft. Do not build an APK or merge without explicit approval.

### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `0a8722534bd4ebeaf3da3064460577e308379aac`
- Scope: Complete the Settings screen module boundary by moving Settings presentation into the existing Settings UI feature.
- Changed files:
  - Moved `SettingsFragment.kt`, `TogglesFragment.kt`, and `SettingsControlCenter.kt` from `:feature:management-ui` to `:feature:settings:settings-ui` without changing their package names or screen behavior.
  - `feature/settings/settings-ui/build.gradle.kts` — added shared UI resources and presentation/runtime dependencies required by the moved screens.
  - `feature/management-ui/build.gradle.kts` — removed the Settings UI feature dependency.
  - `feature/admin-shell-ui/build.gradle.kts` — added a direct Settings UI dependency because the shell routes to the Settings fragments.
  - `FEATURE_MIGRATION_STATUS.md` — recorded the completed source move and remaining verification.
- Completed:
  - Settings and Feature Toggles presentation source now lives in the Settings feature module alongside SettingsViewModel.
  - The generic Management UI no longer depends on the Settings UI feature.
  - MainActivity's existing Settings/Toggles imports and navigation destinations retain the same package names and class names.
- Pending / not changed:
  - No settings model, repository, Supabase contract, navigation key, visible copy, validation rule, or save behavior intentionally changed.
  - No APK build or merge performed.
- Verification:
  - Static source and Gradle dependency inspection only.
  - Gradle compilation/unit tests: **Not run**.
  - Device/UI verification: **Not run**.
- Next action:
  - Continue extracting feature-owned state and repository wiring only after checking current call sites; compile and run the manual module verification workflow before declaring the migration complete.
- Handoff:
  - PR #43 remains Draft. Do not build an APK or merge without explicit owner approval.

### Status correction | 2026-12-14
- Corrected the Settings row and cross-cutting Management UI entry to reflect the source move in commit `91af5d488be0481a67cfe67f1403f92d11728c17`.
- Settings screens no longer reside in `:feature:management-ui`; they now reside in `:feature:settings:settings-ui`.
- This is a source-location/dependency-boundary completion only. Compilation, tests and device behavior remain unverified.

### 2026-12-14 | Marketing domain/data modules
- Added `:feature:marketing-domain` with the MarketingRepository contract and `:feature:marketing-data` with direct Supabase table access for banners, ads, coupons and bundles.
- Preserved existing table paths, sorting, pagination, CRUD payload behavior and duplicate-coupon guard from AdminRepository.
- Included both modules in settings.gradle.kts and the manual verification workflow.
- App composition and MarketingViewModel wiring are now complete in commit `71d41ef33174d547f300ffed88010c847e30e22d` and the follow-up wiring commit recorded below.
- Static source inspection only. Gradle tests/build and device verification have not been run.
- No APK build or merge performed.

### 2026-12-14 | Marketing repository composition and ViewModel wiring
- Added MarketingRepository to FeatureRepositoryOwner and composed SupabaseMarketingRepository in MMBazaarAdminApp.
- Updated MarketingViewModel to consume the app-provided feature repository; removed direct construction of SupabaseClient, AdminRepository and LegacyMarketingRepository from the ViewModel.
- Added app and management module dependencies for the Marketing domain/data implementation.
- Marketing screens and list/query state remain in management-ui/AdminViewModel; this is not a complete UI/state migration.
- Static source/dependency inspection only. Gradle compilation/tests and device verification have not been run.

### 2026-12-14 | Marketing list/query state ownership
- MarketingViewModel now owns StateFlows for banners, ads, coupons and bundles and loads the four lists concurrently through MarketingRepository.
- ManagementListFragment now renders those four lists from MarketingViewModel rather than AdminViewModel.
- Initial load and pull-to-refresh for these four sections now invoke MarketingViewModel.refresh(); successful Marketing writes refresh the feature-owned snapshots.
- Existing ManagementListFragment still provides shared list/form presentation and AdminViewModel remains the current task/toast wrapper for mutations; complete feature UI extraction is still pending.
- Static source review confirmed the four Marketing list collectors no longer read AdminViewModel. Gradle compilation/tests and device verification have not been run.

### 2026-12-14 | Marketing composition dependency correction
- Added the Marketing domain project as a direct dependency of `:core:feature-contracts`, which owns the public `FeatureRepositoryOwner.marketingRepository` type.
- This aligns the contract module's compile classpath with its public interface. Static dependency review only; Gradle compilation remains unrun.

### 2026-12-14 | Remove two feature ViewModel legacy repository constructors
- Updated CatalogManagementViewModel to consume `FeatureRepositoryOwner.catalogRepository` and ManagementOrdersViewModel to consume `FeatureRepositoryOwner.ordersRepository`.
- Removed direct SupabaseClient, AdminRepository and LegacyCatalogRepository/LegacyOrdersRepository construction from these ViewModels. Existing category CRUD and refund RPC behavior remains delegated to the already-composed feature repositories.
- The classes remain in management-ui as temporary dialog command bridges; full screen extraction and Gradle verification remain pending.
- Static source inspection only; Gradle compilation/tests and device verification have not been run.

### 2026-12-14 | Status inventory audit
- Re-audited feature ViewModels and screen entry points for Orders, Catalog, Finance, Customer and Inventory against their current source files.
- Corrected stale status rows: these features already have direct Supabase data implementations and feature-owned screen/state work; the remaining work is scoped to shared management surfaces, incomplete state/realtime coverage and verification rather than starting those features from zero.
- Dashboard remains the largest shared-state area. Marketing's four list snapshots now belong to MarketingViewModel, while its forms and shared list container remain in management-ui.
- Status is based on static source inspection. No Gradle or device test result is implied.

### 2026-12-14 | Dashboard operational state extraction
- Added DashboardViewModel in `:feature:dashboard-ui` using the existing FeatureRepositoryOwner composition: Orders, Catalog, Supplier, Customer and Finance repositories.
- Moved Dashboard's orders, products, suppliers, users, chats, expenses and financial summary snapshots plus derived DashboardStats into DashboardViewModel.
- DashboardFragment now reads these datasets from DashboardViewModel; initial load, pull-to-refresh and relevant realtime table events refresh through feature repositories.
- AdminViewModel remains for authentication/role, section authorization, dashboard search handoff and navigation-related shared filters/toast feedback. This is a staged boundary, not full AdminViewModel removal.
- Static source review only. Gradle compilation/tests and device verification have not been run.

### 2026-12-14 | Dashboard refresh implementation correction
- Corrected the Flow `collectLatest` import in DashboardViewModel and made its initial-loaded flag depend on successful completion of all seven dashboard repository reads. A partial/failed initial load can therefore be retried on the next screen entry.
- Static source inspection only; compilation remains unverified.

### 2026-12-14 | Catalog category screen extraction
- Added `CategoryManagementFragment` to `:feature:catalog-ui`; it owns category list display, search, refresh, create/edit validation and delete confirmation through CatalogViewModel.
- Added CatalogViewModel category save/delete commands.
- Rewired the existing `categories` navigation key in MainActivity to the Catalog UI fragment; the key and user-visible category operations are preserved.
- Removed the category list branch/dialog and temporary CatalogManagementViewModel from management-ui, and removed its now-unneeded Catalog domain dependency.
- Static source inspection only. Gradle compilation/tests and device verification have not been run.

### 2026-12-14 | Catalog category adapter scope correction
- Made the CategoryManagementFragment adapter an inner class so its row actions can call the fragment's category edit/delete handlers and density helper. This is a source-level Kotlin scope correction; compile verification remains pending.

### 2026-12-14 | Orders refund screen extraction
- Added `RefundManagementFragment` to `:feature:orders-ui`, using OrdersViewModel for refund queue state, refresh, approve/reject commands and toast events.
- Rewired the existing `refunds` navigation key in MainActivity to the Orders feature; existing confirmation semantics and refund status values are preserved.
- Removed the refund queue branch and temporary ManagementOrdersViewModel from management-ui, deleted that ViewModel, and removed management-ui's now-unneeded Orders domain dependency.
- Static source inspection only. Gradle compilation/tests and device verification have not been run.

### 2026-12-14 | Refund adapter scope correction
- Made RefundAdapter an inner class so row actions can invoke the containing fragment's confirmation handler. Static source correction only; Gradle verification remains pending.

### 2026-12-14 | Marketing UI feature extraction
- Added `:feature:marketing-ui` with MarketingManagementFragment, MarketingViewModel, marketing form dialogs and form/confirmation helpers.
- MarketingViewModel owns marketing lists plus product/settings context for bundle and home-offer forms; writes use MarketingRepository and SettingsRepository.
- Rewiring the existing banners/ads/coupons/bundles navigation keys and removing the old management-ui implementation is the follow-up step.
- Static source inspection only. Gradle compilation/tests and device verification have not been run.

### 2026-12-14 | Marketing UI navigation and legacy presentation removal
- MainActivity now routes banners, ads, coupons and bundles directly to MarketingManagementFragment.
- admin-shell-ui now depends on marketing-ui; management-ui no longer depends on marketing-domain or owns MarketingViewModel/dialogs.
- Replaced ManagementListFragment with a safe fallback for unknown keys after all known shared management sections were routed to feature-owned screens.
- Removed the old management-ui MarketingViewModel, CatalogMarketingDialogs and ManagementDialogSupport files.
- Static source inspection only. Gradle compilation/tests and device verification have not been run.

### 2026-12-14 | Management UI dependency cleanup
- Removed the now-unused ManagementListAdapter and its legacy model/repository/Coil/serialization dependencies from management-ui after all supported sections were moved to feature-owned screens.
- Removed ManagementListFragment's unused AdminViewModel reference. SectionsFragment still owns role-filtered section navigation through the existing AdminViewModel and AdminNavigator contracts.
- Kept core:state and feature-contracts because SectionsFragment still needs those contracts; retained Android UI dependencies required by the remaining bindings/layouts.
- Static dependency/source inspection only; Gradle verification remains pending.

### 2026-12-14 | Retire the shared management-ui module
- Moved SectionsFragment into `:feature:admin-shell-ui` while preserving its package and navigation behavior; implemented the missing SectionAdapter and SectionGridSpacing used by the existing screen.
- Removed the generic ManagementListFragment fallback and changed unknown management keys to return without creating a legacy screen.
- Removed the management-ui dependency from admin-shell-ui, removed the module from settings.gradle.kts, and removed its obsolete manual test task.
- Deleted the now-empty `:feature:management-ui` module source/build/manifest files. All currently exposed section keys are routed to feature-owned screens or the shell's SectionsFragment.
- Static source/navigation/dependency inspection only. Gradle compilation/tests and device verification have not been run.

### 2026-12-14 | AdminViewModel reduced to shell state and realtime transport
- Replaced the monolithic AdminViewModel implementation with shell-only admin identity/role, authorization, feedback events and Supabase realtime connection lifecycle. Removed AdminRepository construction, shared feature lists, global refresh orchestration, table query routing and legacy filter state.
- DashboardFragment now shares OrdersViewModel and CatalogViewModel search/filter state with OrdersFragment and ProductsFragment. OrdersFragment now uses activity-scoped OrdersViewModel so dashboard search handoff is preserved across navigation.
- Removed core/state dependencies on data:repository and the Orders/Catalog/Dashboard domain modules; core:data remains for realtime transport and core:model for AdminRole/access policy.
- Feature ViewModels now own data refresh and list state; AdminViewModel.startAllSync only starts the shared realtime transport that publishes RealtimeTableEvents.
- Static source review only. Gradle compilation/tests and device verification have not been run.

### 2026-12-14 | Authentication feature modules scaffold
- Added dedicated `:feature:auth-domain`, `:feature:auth-data` and `:feature:auth-ui` modules for the existing admin/staff session verification flow.
- Added the AuthRepository contract, direct Supabase implementation preserving admin/staff role checks and blocked-staff sign-out behavior, and AuthViewModel composition adapter.
- Added the modules to settings.gradle.kts and the manual verification workflow. Application composition and LoginActivity migration follow in the next change.
- Static source inspection only. Gradle compilation/tests and device verification have not been run.

### 2026-12-14 | Authentication app composition
- Added AuthRepository to FeatureRepositoryOwner and composed SupabaseAuthRepository in MMBazaarAdminApp.
- Added app dependencies on auth-domain and auth-data. LoginActivity migration and shell dependency changes are the follow-up step.
- Static source inspection only; Gradle compilation/tests and device verification have not been run.

### 2026-12-14 | LoginActivity and shell auth wiring
- LoginActivity now uses AuthViewModel for current-session detection, login/session verification and biometric re-verification; direct SupabaseClient and AdminRepository construction removed.
- MainActivity uses AuthViewModel for sign-out and stops the shell realtime socket before clearing the auth session.
- Renamed AdminViewModel.startAllSync to startRealtime and added stopRealtime; the shell now starts realtime transport only, while feature ViewModels load their own data.
- admin-shell-ui now depends on auth-ui and no longer directly depends on data:repository.
- Static source inspection only; Gradle compilation/tests and device verification have not been run.

### 2026-12-14 | Remove legacy repository from app runtime dependency graph
- Removed direct `:data:repository` dependencies from app and dashboard-ui. AdminViewModel, LoginActivity and admin-shell-ui were already migrated away from AdminRepository.
- Legacy `data/repository` source remains isolated in the Gradle settings until a repository-wide reference audit is completed; it is no longer part of the app/dashboard compile graph.
- Static dependency inspection only; Gradle compilation remains unrun.

### 2026-12-14 | Retire monolithic data/repository module
- Removed `:data:repository` from settings.gradle.kts and deleted its AdminRepository, LegacyFeatureRepositoryAdapters and duplicate repository contracts.
- Audited all remaining module Gradle files: no other module declares a dependency on `:data:repository`. App, dashboard-ui, admin-shell-ui and core/state had already been detached.
- Feature data implementations and feature-owned contracts now provide the active app repository graph, including Auth, Catalog, Customer, Finance, Inventory, Marketing, Operations, Orders, Settings and Supplier.
- This removes the monolithic AdminRepository source from the project. Gradle compilation/tests and device verification remain pending.

### 2026-12-14 | Remove AdminViewModel and isolate shell session state
- Replaced AdminViewModel with AdminSessionViewModel, a plain ViewModel containing only admin name/role, access policy and feedback events.
- Moved shared realtime socket lifecycle to MainActivity using SupabaseClient; it starts on MainActivity creation and disconnects on logout/destroy. SupabaseClient continues publishing RealtimeTableEvents for feature ViewModels.
- Updated DashboardFragment, SectionsFragment and MainActivity to use AdminSessionViewModel. Removed core/state's dependency on core:data.
- No feature list, repository, search/filter, backend command or global refresh logic remains in the shell session ViewModel.
- Static source inspection only. Gradle compilation/tests and device verification have not been run.

### 2026-12-14 | Enable automatic verification for the active refactor branch
- Added push and pull_request triggers to Verify MM Bazaar Admin Modules while retaining manual workflow_dispatch.
- The workflow remains compile/unit-test only and contains no APK build or deployment task. The next push will start a verifiable CI run; no Gradle result is claimed before it completes.

### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `64f9d15d50659cd6391409e7e7fbd2d4f65dcee2`
- Ending commit: `33453e24e6bec93b9d4420852ee44e845b4fc382`
- Scope: Correct stale migration documentation to match the latest source architecture.
- Changed files:
  - `FEATURE_MIGRATION_STATUS.md` — replaced obsolete statements that management-ui, AdminRepository, AdminViewModel and legacy adapters remained active; documented the current remaining architecture gaps and shell-only session ViewModel.
- Completed:
  - The current-gap section now reflects the latest feature modules and retired legacy modules.
  - Compatibility notes no longer instruct contributors to preserve adapters that have already been removed.
- In progress:
  - Feature-level edge-case/realtime review and remaining navigation/dependency boundary work.
- Pending / not changed:
  - No application source code changed in this documentation-only correction.
  - Per owner direction, no Gradle tests, CI rerun, APK build or device verification performed in this work step.
- Architecture / dependency decisions:
  - No architecture change; documentation reconciled to the existing source state.
- Verification:
  - Static comparison against current migration status and PR changed-file inventory; no build or tests run.
- Risks / blockers:
  - Latest recorded GitHub Actions verification runs failed; their failure details have not been resolved in this step.
- Next action:
  1. Continue remaining source-level migration without spending time on test execution, while keeping this file aligned with every source change.
- Handoff note:
  - Keep PR #43 Draft. Do not merge or build an APK without explicit approval.

### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `e354230cec9b03f12d1b5f18d2f3e457e722a092`
- Scope: Complete the remaining Authentication screen-to-feature-ViewModel wiring.
- Changed files:
  - `feature/admin-shell-ui/src/main/java/com/mmbazaar/admin/ui/LoginActivity.kt` — replaced the stale undefined repository call in existing-session verification with the already-injected AuthViewModel.
  - `FEATURE_MIGRATION_STATUS.md` — marked Authentication contract, repository, ViewModel, login/session command routing and screen wiring complete based on current source.
- Completed:
  - Credential login and existing-session verification both call AuthViewModel.
  - MainActivity sign-out already calls AuthViewModel; biometric verification and navigation behavior are preserved.
  - Authentication feature status reconciled with actual source.
- In progress:
  - Remaining cross-feature dependency and presentation-boundary audit; Dashboard still consumes several feature domain contracts for aggregate summaries.
- Pending / not changed:
  - No Gradle tests, CI rerun, APK build or device verification, per owner direction.
- Verification:
  - Static source inspection only. Build correctness is not claimed.
- Risks / blockers:
  - Existing CI failures remain unresolved; no build/test diagnosis was performed.
- Next action:
  1. Continue source-level dependency and feature-boundary cleanup; update this file with every source change.
- Handoff note:
  - Keep PR #43 Draft. Do not merge or build an APK without explicit approval.

### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `6da977e0a346e1f37d0198eef98a538e6c46d536`
- Scope: Remove Dashboard UI's direct dependency on Orders and Catalog UI ViewModels.
- Changed files:
  - `core/ui/src/main/java/com/mmbazaar/admin/ui/AdminNavigator.kt` — added query-aware navigation contract methods for Orders and Products.
  - `feature/dashboard-ui/src/main/java/com/mmbazaar/admin/ui/dashboard/DashboardFragment.kt` — delegates search navigation through AdminNavigator instead of directly mutating other feature ViewModels.
  - `feature/admin-shell-ui/src/main/java/com/mmbazaar/admin/ui/MainActivity.kt` — shell now applies search query to the owning feature ViewModel before navigating.
  - `FEATURE_MIGRATION_STATUS.md` — records the dependency inversion and remaining audit.
- Completed:
  - Dashboard UI no longer imports or obtains OrdersViewModel / CatalogViewModel.
  - Search behavior remains owned by the destination feature ViewModels; navigation and role checks remain in the shell.
- In progress:
  - Continue auditing feature UI modules for cross-feature UI implementation dependencies and incomplete route wiring.
- Pending / not changed:
  - No Gradle tests, CI rerun, APK build or device verification, per owner direction.
- Verification:
  - Static source inspection only; no build correctness claim.
- Risks / blockers:
  - New AdminNavigator methods require any other implementers of this interface to be updated if present; current repository source has MainActivity as its implementation.
- Next action:
  1. Continue source-level feature boundary cleanup and update this file with each source change.
- Handoff note:
  - Keep PR #43 Draft. Do not merge or build an APK without explicit approval.

### 2026-12-14 | Dashboard aggregate repository boundary
- Added `:feature:dashboard-domain` DashboardRepository contract for dashboard read/cache operations.
- Added `:feature:dashboard-data` FeatureDashboardRepository, composed only from Orders, Catalog, Supplier, Customer and Finance domain interfaces; it does not depend on their data implementations.
- Registered dashboard-data in settings.gradle.kts and app dependencies; MMBazaarAdminApp now composes the dashboard repository at the application boundary and FeatureRepositoryOwner exposes it.
- DashboardViewModel now consumes only DashboardRepository rather than directly coordinating five feature repositories. Existing parallel, independently-failing fetch behavior, cached initial state, metrics mapping and realtime refresh trigger are retained.
- Static source inspection only. Per owner instruction, Gradle tests/build, CI rerun, APK build and device verification were not run.
- Remaining: Dashboard screen visual/reference verification and whole-project feature-boundary review.

### 2026-12-14 | Dashboard contract dependency wiring
- Added the explicit `:feature:dashboard-domain` dependency to `:core:feature-contracts`, which now exposes DashboardRepository through FeatureRepositoryOwner.
- Static dependency declaration inspection only. No Gradle tasks, tests, CI, APK or device checks were run.

### 2026-12-14 | Settings refresh cancellation handling
- Updated SettingsViewModel.refresh() to rethrow CancellationException instead of treating ViewModel coroutine cancellation as a user-facing settings-load failure.
- This aligns the settings fetch path with the cancellation handling already used by its task and control-center refresh flows.
- Static source inspection only. Gradle tests/build, CI, APK and device checks were not run.

### 2026-12-14 | Settings control-center feature boundary
- Added SettingsControlCenterSnapshot and SettingsControlCenterRepository to settings-domain.
- Added FeatureSettingsControlCenterRepository in settings-data; it composes Orders, Catalog, Customer, Operations and Finance domain contracts and preserves cached values when an individual request fails. CancellationException is rethrown.
- SettingsViewModel now consumes the settings-owned control-center contract rather than directly calling five other feature repositories.
- Removed cross-feature domain dependencies from settings-ui; moved those dependencies to settings-data where orchestration belongs.
- Application composition exposes the new SettingsControlCenterRepository through FeatureRepositoryOwner.
- Static source review only. Gradle build/tests, CI, APK and device verification were not run.

- Dependency correction: dashboard-domain is a settings-data implementation dependency only (for DashboardStatsMapper); settings-domain and settings-ui retain no dashboard-domain dependency.

### 2026-12-14 | Catalog, Inventory, Marketing and Orders UI boundaries
- CatalogRepository now exposes supplier lookup as Catalog form context; SupabaseCatalogRepository composes SupplierRepository in catalog-data. Catalog UI no longer depends on supplier-domain.
- InventoryRepository now exposes cached/fetched product selector data; SupabaseInventoryRepository composes CatalogRepository in inventory-data. Inventory UI no longer depends on catalog-domain.
- MarketingRepository now owns product/settings form context; SupabaseMarketingRepository composes CatalogRepository and SettingsRepository in marketing-data. Marketing UI no longer depends on those cross-feature domain modules.
- Orders UI no longer declares supplier-domain as a direct dependency; order context and supplier fulfillment calls remain behind OrdersRepository.
- App composition passes feature contracts into the corresponding data implementations. Existing Supabase operations and RPC/table contracts are unchanged.
- Static source inspection only; Gradle build/tests, CI, APK and device verification were not run.


### 2026-12-14 | Source cleanup after dependency inversion
- Removed duplicate import, interface declaration, implementation method and Gradle dependency lines introduced while batching the cross-feature boundary changes. No behavior change intended.
- Static text/source inspection only; build and runtime verification remain not run.


### 2026-12-14 | Dashboard recent activity boundary
- Extended DashboardRepository with activity-log reads and composed OperationsRepository behind dashboard-data.
- DashboardActivityLogViewModel now consumes DashboardRepository rather than OperationsRepository directly.
- Removed all direct feature-domain dependencies from dashboard-ui except dashboard-domain; cross-feature composition remains in dashboard-data.
- Static source inspection only; build/tests/CI/APK/device verification not run.

- Removed the remaining unused `:feature:inventory-domain` dependency from catalog-ui after confirming no Catalog UI source imports Inventory domain types.


### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `d236d6a28cea3f97a21144e9deb8442aebd89a36`
- Latest commit: `f2bf6629238533400fc8a3884c3810637b779f3c`
- Scope: Continue feature independence by moving cross-feature read-model composition out of UI modules and into feature data boundaries.
- Changed files/modules:
  - Dashboard: DashboardRepository, FeatureDashboardRepository, DashboardActivityLogViewModel, dashboard-data/dashboard-ui Gradle dependencies, app composition.
  - Settings: SettingsControlCenterRepository/Snapshot, FeatureSettingsControlCenterRepository, SettingsViewModel and settings-domain/settings-data/settings-ui dependencies.
  - Catalog: CatalogRepository supplier context, SupabaseCatalogRepository, CatalogViewModel and catalog module dependencies.
  - Inventory: InventoryRepository product context, SupabaseInventoryRepository, InventoryViewModel and inventory module dependencies.
  - Marketing: MarketingRepository product/settings context, SupabaseMarketingRepository, MarketingViewModel and marketing module dependencies.
  - Orders: removed the unused supplier-domain dependency from orders-ui.
  - `FEATURE_MIGRATION_STATUS.md`: reconciled the feature rows and handoff record.
- Completed:
  - Dashboard UI consumes only DashboardRepository for cross-feature overview and recent activity; its UI module now depends only on dashboard-domain for feature-domain types.
  - Settings UI consumes a settings-owned control-center contract; cross-feature reads are composed in settings-data.
  - Catalog, Inventory and Marketing UI modules no longer call other feature repositories directly; their data modules compose the required feature contracts.
  - Orders UI no longer has a direct Supplier domain dependency.
  - Application composition now supplies the corresponding repositories; backend RPCs, tables and existing feature commands remain delegated to their original implementations.
- In progress:
  - Final whole-repository feature-boundary and navigation audit.
  - Visual QA for all grids/forms/toasts and dashboard accounting/reference behavior.
- Pending / not verified:
  - No Gradle build, tests, CI rerun, APK build or device verification, per owner instruction.
  - PR #43 remains Draft and unmerged.
- Verification:
  - Static source and dependency inspection only. Compilation and runtime correctness are not claimed.
- Risks / blockers:
  - Existing CI failures have not been diagnosed; all recent source changes remain build-unverified.
  - Do not call the refactor complete until the remaining audit and user-facing visual checks are resolved.
- Next action:
  1. Continue the remaining feature-boundary/navigation audit and update this file after each coherent change.
- Handoff note:
  - Keep PR #43 Draft. Do not merge or build an APK without explicit approval.


### 2026-12-14 | Per-feature repository providers
- Replaced the global FeatureRepositoryOwner composition interface with one repository-provider interface per feature domain: Auth, Catalog, Customer, Dashboard, Finance, Inventory, Marketing, Operations, Orders, Settings and Supplier.
- Feature ViewModels now cast to only their own provider contract; Settings consumes its own SettingsRepositoryProvider for settings and control-center contracts.
- MMBazaarAdminApp implements the provider interfaces as the sole composition root.
- Removed core:feature-contracts dependencies from app and feature UI modules and removed its Gradle include. The obsolete module files are deleted in this change.
- This removes the central interface's dependency on every feature domain from all UI modules; each UI module now sees only its own feature repository contract.
- Static source/dependency inspection only. No Gradle build/tests/CI/APK/device checks were run.


### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `14260b92d8ade96362611ad7b01a3311d150ba2a`
- Latest commit: `2f65f98a0f6bb5bfc099741633d167385e9eca9a`
- Scope: Remove the last global feature-repository composition contract and give each feature its own provider boundary.
- Changed files:
  - Added `*RepositoryProvider.kt` contracts in auth, catalog, customer, dashboard, finance, inventory, marketing, operations, orders, settings and supplier domain modules.
  - Updated all 12 feature ViewModels to resolve only their own provider interface.
  - Updated `MMBazaarAdminApp` to implement all feature providers as the application composition root.
  - Removed `:core:feature-contracts` from all feature UI/app Gradle dependencies and `settings.gradle.kts`; deleted the retired module files.
- Completed:
  - Static scan of all 12 feature ViewModels found no remaining `FeatureRepositoryOwner` references.
  - Static scan of all 11 feature UI modules plus app found no remaining `:core:feature-contracts` Gradle dependencies.
  - Provider contracts are colocated with their owning feature domain, so UI modules no longer compile against a global interface that exposes every feature repository.
- In progress:
  - Continue final dependency audit and navigation/route verification; UI grid/form/toast visual QA remains outstanding.
- Pending / not verified:
  - No Gradle build/tests/CI/APK/device checks were run, per owner direction.
- Verification:
  - Static source and Gradle dependency inspection only; compile/runtime correctness is not claimed.
- Risks / blockers:
  - Build remains unverified after the provider-interface migration. Any alternate test Application or preview host that instantiates feature ViewModels must implement the relevant feature provider interface.
- Next action:
  1. Finish remaining dependency and route audit, then reconcile the final migration status without inventing a completion percentage.
- Handoff note:
  - Keep PR #43 Draft. Do not merge or build an APK without explicit approval.


### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `2f65f98a0f6bb5bfc099741633d167385e9eca9a`
- Latest commit: `5028a3d0fcb166bff80b410b3d8db09b81a225f3`
- Scope: Remove the last unrelated feature dependency from shared core UI.
- Changed files:
  - `core/ui/build.gradle.kts` — removed the unused Catalog domain dependency after inspecting every Kotlin source in core/ui and confirming none imports Catalog domain types.
  - `FEATURE_MIGRATION_STATUS.md` — recorded the dependency audit and latest branch head.
- Completed:
  - Shared core UI no longer depends on any feature domain.
  - Feature UI modules depend on their own domain contracts; cross-feature aggregation lives in the owning feature data modules.
- In progress:
  - Final route/state and visual review for grids, forms, toasts and dashboard calculations.
- Pending / not verified:
  - Gradle build/tests, CI, APK and device verification remain unrun, per owner direction.
- Verification:
  - Static source/import and dependency inspection only.
- Risks / blockers:
  - Compilation and runtime correctness remain unverified; PR #43 is still Draft.
- Next action:
  1. Finish user-facing UI and navigation review, then reconcile the status table with only source-verified results.
- Handoff note:
  - Keep PR #43 Draft. Do not merge or build an APK without explicit approval.


### 2026-12-14 | Shared feature toast presentation
- Added `AdminToast` in core/ui using Material Snackbar with consistent success/error colors, white text and slide animation.
- Replaced native Toast calls in Catalog, Customer, Finance, Marketing, Orders, Settings and Supplier screens with the shared presenter.
- Preserved error state from feature toast/message events instead of discarding it; Finance's local message helper now accepts an optional error flag.
- Static source inspection only. No Gradle build/tests/CI/APK/device verification were run.

- Follow-up source cleanup: corrected the package/import boundary in the compact MarketingManagementFragment source while applying the shared toast presenter; the screen now uses the same AdminToast helper as the other feature screens.


- Shared toast refinement: AdminToast now uses the app's semantic status_success/status_danger and palette_ivory resources; error feedback stays visible longer than success feedback.


### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `4695ab12a92d02c0a5c5a27bccaf9b337177dcd7`
- Ending source-change commit: `545abf74e6abe15d0df421333699698ba9609f4c` (this handoff document is committed immediately afterward)
- Scope: Restore the modular verification workflow after removal of the legacy repository module.
- Changed files:
  - `.github/workflows/verify-modules.yml` — removed the obsolete `:data:repository:testDebugUnitTest` task from the Gradle verification command. The project is no longer included in `settings.gradle.kts`, so Gradle aborted before running any tests.
  - `FEATURE_MIGRATION_STATUS.md` — recorded the exact workflow failure, corrective change, verification state and next action.
- Completed:
  - Read the complete migration status and handoff protocol before editing.
  - Verified PR #43 is open, Draft, unmerged, based on `main`; current working branch is `refactor/supplier-domain`.
  - Verified PR head before this change was `4695ab12a92d02c0a5c5a27bccaf9b337177dcd7`.
  - Inspected workflow run #44 (`49162767087`) and its job log. The only reported failure was: Gradle could not locate `:data:repository:testDebugUnitTest` because project `:data` no longer exists. The Gradle test/compile tasks did not start.
  - Removed that stale task from the verification workflow; no application source, feature dependency, backend contract or architecture rule was changed.
- In progress:
  - Re-run the verification workflow after the workflow correction and diagnose the next actual build/test failure, if any.
  - Continue the source-level navigation/state/realtime boundary audit after CI is unblocked.
- Pending / not changed:
  - No Gradle test or app compilation result is available for the corrected workflow yet.
  - No APK build, device verification, PR merge or architecture-rule change was performed.
- Architecture / dependency decisions:
  - No architecture change. The obsolete verification task was removed because `:data:repository` has already been retired; the target feature architecture, dependency direction and safety requirements remain unchanged.
- Verification:
  - GitHub Actions run #44 failed at Gradle task selection, before any module tests or compilation ran: [run #44](https://github.com/rummon4443-cmyk/MM-Bazaar-Admin-Panel/actions/runs/49162767087).
  - Static inspection confirmed `:data:repository` is absent from current `settings.gradle.kts` and the verification task list was stale.
  - Corrective workflow commit: `545abf74e6abe15d0df421333699698ba9609f4c`.
  - Corrected workflow rerun: Not yet confirmed.
- Risks / blockers:
  - The corrected verification workflow may expose additional stale task references or Kotlin/Gradle compilation errors; do not assume success from removing the first invalid task.
  - Several feature modules remain only source-reviewed; PR #43 must stay Draft until verification and regression review succeed.
- Next action:
  1. Inspect the GitHub Actions run triggered by commit `545abf74e6abe15d0df421333699698ba9609f4c`; if it fails, read the exact job log and fix only the first confirmed blocker, updating this file in the same PR.
- Handoff note:
  - Resume on `refactor/supplier-domain` / PR #43 from the latest branch head. Do not repeat the retired-module cleanup. Keep the PR Draft; do not build an APK or merge without explicit owner approval.

- Supplier dashboard follow-up: AdminToast is anchored to the existing programmatic content LinearLayout and the toast event error flag is preserved; this screen does not use view binding.


### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `ae111302f199598cd9575320bfb2ff35ce99aa0e`
- Latest commit: `e203ddb6436e0321792b37b761de976770ec29fb`
- Scope: Finish shared toast routing and correct the programmatic Supplier dashboard anchor.
- Changed files:
  - `core/ui/src/main/java/com/mmbazaar/admin/ui/AdminToast.kt` — shared Material Snackbar presentation using semantic palette resources.
  - Catalog, Customer, Finance, Marketing, Orders, Settings and Supplier screen fragments — replace native Toast calls and preserve success/error severity.
  - `feature/supplier-ui/.../SupplierDashboardFragment.kt` — use the programmatic content container as the toast anchor; no view binding is present on this screen.
  - `FEATURE_MIGRATION_STATUS.md` — recorded the changes and source verification.
- Completed:
  - All 11 previously identified native Toast call sites now use AdminToast; static checks found no remaining Toast.makeText calls in those feature screens.
  - MarketingManagementFragment package/import header was corrected after the shared helper integration.
  - SupplierDashboardFragment now passes its existing content LinearLayout and the event's isError value to AdminToast.
- In progress:
  - Grid/form presentation and navigation/realtime behavior still need final source review.
- Pending / not verified:
  - No Gradle build/tests/CI rerun/APK/device verification, per owner direction.
- Verification:
  - Static source inspection of all modified toast call sites and shared helper only.
- Risks / blockers:
  - UI source remains build-unverified; no claim of successful compilation or APK readiness.
- Next action:
  1. Continue the remaining grid/form/navigation review; keep this file current after each coherent change.
- Handoff note:
  - Keep PR #43 Draft. Do not merge or build an APK without explicit approval.


### 2026-12-14 | Navigation and presentation audit
- Inspected AdminNavigator, MainActivity, SectionsFragment and DashboardFragment source.
- Confirmed MainActivity is the sole AdminNavigator implementation; it owns feature fragment routing, search query handoff and section authorization. SectionsFragment and Dashboard search delegate through the contract.
- Confirmed the shared Material3 grid/card/form layouts are already in place and standardized all identified native toast calls through AdminToast.
- Navigation back-stack, grid/form interaction, toast rendering and dashboard accounting remain runtime/visual-unverified because no build or device checks were run.
- Latest inspected branch head before this status update: `f16acb55f50ccc18469935d02612e69da4afb070`.


### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `e203ddb6436e0321792b37b761de976770ec29fb`
- Ending commit: `8f4606d61772b93491d55586c1b68ca336ac1f84` (search-policy source fix; handoff document update follows)
- Scope: Unblock the first confirmed Kotlin compilation failure without violating the feature dependency direction.
- Changed files:
  - `core/model/src/main/kotlin/com/mmbazaar/admin/data/search/AdminSearchText.kt` — introduced the platform-independent AdminSearchText policy in `:core:model`, preserving the existing NFC normalization and Bengali/English synonym-token behavior.
  - `core/ui/src/main/java/com/mmbazaar/admin/util/AdminUtils.kt` — changed the import to the shared core-model package; no feature-domain dependency was added to core UI.
  - `FEATURE_MIGRATION_STATUS.md` — this handoff entry records the CI failure and correction.
- Completed:
  - Inspected failed workflow run #47 (run ID `49162896735`) and job log (job ID `151235717961`); confirmed the stale repository task is no longer the blocker.
  - Confirmed the old import pointed from `:core:ui` into `:feature:catalog-domain`, while `:core:ui` intentionally has no feature-domain dependency.
  - Moved the shared search normalization/synonym policy into `:core:model` and redirected AdminUtils to that shared API.
  - Preserved the old catalog-domain implementation untouched in this first corrective pass to avoid breaking existing feature-domain callers while compilation is re-established.
- In progress:
  - Re-run module verification to discover any subsequent compile/test failures.
  - Audit whether Catalog domain can delegate to the shared core policy without introducing duplicate synonym logic.
- Pending / not changed:
  - No APK build, device verification, PR merge or architecture-rule change.
  - Navigation/realtime edge-case and UI grid/form visual audits remain pending.
- Architecture / dependency decisions:
  - Shared pure Kotlin text normalization belongs in `:core:model`; `:core:ui` must not depend on `:feature:catalog-domain`.
  - No dependency edge or backend/database contract was changed.
- Verification:
  - Failed workflow #47: `https://github.com/rummon4443-cmyk/MM-Bazaar-Admin-Panel/actions/runs/49162896735`.
  - Exact blocker: `:core:ui:compileDebugKotlin` reported unresolved package `com.mmbazaar.admin.data.filter` and unresolved `AdminSearchText` in AdminUtils.kt.
  - Source changes were committed to the PR branch; a new CI run has not yet completed. Compilation is **Not yet verified**.
- Risks / blockers:
  - The shared utility correction is source-level until CI confirms it. Other modules may reveal additional errors after this task passes.
- Next action:
  1. Trigger/inspect the verification workflow for the new branch head and fix the next confirmed blocker only.
- Handoff note:
  - Continue from the latest PR head, not the starting SHA above. Keep PR #43 Draft; do not build an APK or merge without explicit owner approval.


### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting head: `3bad805fa4ea1449335407fba0c4c735939d50cd`
- Source fix commit: `d38ff6c481caf6a629f487006b87716df2701a00`
- Scope: Fix the next confirmed Kotlin compilation blocker from verification run #60.
- Changed files:
  - `feature/marketing-domain/src/main/kotlin/com/mmbazaar/admin/domain/marketing/MarketingRepository.kt` — removed the duplicated `fetchSettings()` and `saveSettings(settings)` declarations from the MarketingRepository interface; retained one declaration of each.
  - `FEATURE_MIGRATION_STATUS.md` — recorded the run result, exact failure and correction.
- Completed:
  - Inspected run #60 (`49163361444`) and job log (`151237172467`).
  - Confirmed `:core:ui:compileDebugKotlin` now succeeds after the shared AdminSearchText correction.
  - Confirmed run #60 fails at `:feature:marketing-domain:compileKotlin` due to duplicate `fetchSettings(): GlobalSettings` and `saveSettings(settings: GlobalSettings)` declarations in MarketingRepository.kt.
  - Removed only the second duplicate pair; no API behavior, backend contract or feature dependency was changed.
- Verification:
  - Run #60: **Failed** at Marketing domain compilation; earlier core/model, core/ui and several domain test tasks completed successfully.
  - Source correction committed; verification rerun is pending. Do not claim compile success until the next CI result is available.
- Remaining:
  - Inspect the next CI failure, if any; continue until the full verification workflow succeeds.
  - Full feature-boundary, navigation/realtime and visual QA remain pending.
  - No APK build, device verification or PR merge.
- Next action:
  1. Verify the workflow triggered by the latest source commit and fix the next confirmed blocker.
- Handoff:
  - Resume from the latest branch head. Keep PR #43 Draft; preserve architecture and safety requirements.


### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Source fix commit: `35fdd2e429c916cc09b27454c76dd3ff49d59007`
- Scope: Fix the confirmed Marketing UI Kotlin parser errors reported by verification run #64.
- Changed files:
  - `feature/marketing-ui/src/main/java/com/mmbazaar/admin/ui/marketing/MarketingManagementFragment.kt` — rewrote the four compact collection/render branches as explicit multiline Kotlin expressions with named row variables and balanced constructor/lambda delimiters. Preserved the existing banner, ad, coupon and bundle list fields, edit/delete actions, search filtering, refresh behavior and shared AdminToast event collection.
  - `FEATURE_MIGRATION_STATUS.md` — records this failure, source correction and verification handoff.
- Completed:
  - Inspected workflow run #64 (run ID `49163828833`) and job log (job ID `151238643191`).
  - Confirmed Marketing domain compilation now passes after the duplicate repository declarations were removed.
  - Confirmed core UI compilation and the domain unit-test tasks shown in the log pass.
  - Identified the next blocker precisely: `MarketingManagementFragment.kt` lines 53-56 each reported `Syntax error: Expecting ')'` during `:feature:marketing-ui:compileDebugKotlin`.
  - Rewrote the affected render branches using explicit `banner`, `ad`, `coupon` and `bundle` lambda variables to make nested edit/delete callbacks unambiguous.
- Verification:
  - Run #64: **Failed** at `:feature:marketing-ui:compileDebugKotlin` due to the four syntax errors above.
  - Corrective source commit: `35fdd2e429c916cc09b27454c76dd3ff49d59007`.
  - The correction has not yet been verified by a new CI run. Do not claim successful compilation or APK readiness until the workflow completes.
- Remaining:
  - Inspect the CI run triggered by this source commit; fix only the next confirmed blocker, if any.
  - Continue feature-boundary, navigation/realtime and visual QA.
  - No APK build, device verification or PR merge.
- Next action:
  1. Verify the workflow for the latest PR head and update this file with its exact result.
- Handoff:
  - Continue from the latest `refactor/supplier-domain` branch head. Keep PR #43 Draft; do not build an APK or merge without explicit owner approval.



### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `5b489442fd31a22f4b6fe8368cb2a42db2550d8b`
- Source fix commit: `851f4c496e2431ecac421a98a78007fdf960c4f6`
- Scope: Resolve the next confirmed Catalog Data compilation failure from verification run #67.
- Changed files:
  - `feature/catalog-data/build.gradle.kts` — added explicit `kotlinx-coroutines-android:1.8.1` dependency, matching the coroutine version already used by `:core:data`; the Catalog repository uses `withContext(Dispatchers.IO)` for image upload and therefore needs this dependency on its own compile classpath.
  - `FEATURE_MIGRATION_STATUS.md` — records the exact CI failure, dependency correction and rerun handoff.
- Completed:
  - Inspected workflow run #67 (run ID `49164246869`) and job log (job ID `151239971922`).
  - Confirmed the Marketing UI syntax correction now compiles: `:feature:marketing-ui:compileDebugKotlin` completed successfully.
  - Confirmed the next blocker was isolated to `:feature:catalog-data:compileDebugKotlin`: unresolved `kotlinx.coroutines`, `withContext` and `Dispatchers` in `SupabaseCatalogRepository.kt`.
  - Added the explicit coroutines Android dependency without changing repository logic, Supabase contracts, or feature dependency direction.
- In progress:
  - Re-run the module verification workflow and inspect the next actual result before declaring success.
- Pending / not changed:
  - No APK build, device verification, PR merge, backend contract change or architecture-rule change.
  - Feature-boundary, navigation/realtime and grid/form visual QA remain pending.
- Architecture / dependency decisions:
  - `:feature:catalog-data` declares the coroutine library it directly uses; it does not rely on another module's implementation dependency being transitively visible.
  - Dependency version matches existing `:core:data` configuration (`1.8.1`).
- Verification:
  - Run #67: **Failed** at `:feature:catalog-data:compileDebugKotlin` due to missing coroutine dependency; `:core:ui`, Marketing UI, and several domain compilation/test tasks shown in the log completed.
  - Run URL: https://github.com/rummon4443-cmyk/MM-Bazaar-Admin-Panel/actions/runs/49164246869
  - Source dependency fix committed as `851f4c496e2431ecac421a98a78007fdf960c4f6`.
  - The new source commit's workflow result is **pending**; compilation is not yet verified.
- Risks / blockers:
  - CI may expose additional independent compile or test failures after Catalog Data compiles. Do not claim the overall workflow passed until the full job succeeds.
- Next action:
  1. Inspect the workflow triggered by `851f4c496e2431ecac421a98a78007fdf960c4f6`; fix only confirmed blockers and keep this handoff file current.
- Handoff:
  - Keep PR #43 Draft. Do not build an APK or merge without explicit owner approval.


### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- CI failure inspected: Run #68 (`49164580490`), job `151241010003`.
- Confirmed result: Catalog Data now compiles after the coroutine dependency fix; Marketing UI and Core UI compile; several domain unit-test tasks pass. The run then failed at `:feature:operations-ui:compileDebugKotlin`.
- Exact Kotlin errors: `OperationsViewModel.kt:86` passed two arguments to `MutableSharedFlow<Pair<String, Boolean>>.emit`; the first argument was a String where a Pair was required, and emit received too many arguments.
- Changed files:
  - `feature/operations-ui/src/main/java/com/mmbazaar/admin/ui/staff/OperationsViewModel.kt` — changed the error toast emission to `_toastEvent.emit("ব্যর্থ: ${error.message}" to true)`, matching the declared Pair event contract and the success emission pattern.
  - `FEATURE_MIGRATION_STATUS.md` — records the failure, correction and verification handoff.
- Source fix commit: `fa23c2b7d5eb99e708adfa33dc651f5b3eb5a3af`.
- Verification: Run #68 failed at Operations UI compilation. The corrective source commit has been pushed; its follow-up workflow result is pending. Do not claim successful compilation until the complete workflow passes.
- Remaining: inspect the workflow triggered by the source fix, repair only the next confirmed blocker, then continue architecture, navigation/realtime, UI visual QA and device verification. No APK build or PR merge.
- Next action: poll the workflow for commit `fa23c2b7d5eb99e708adfa33dc651f5b3eb5a3af`; keep PR #43 Draft.


### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting commit: `fa23c2b7d5eb99e708adfa33dc651f5b3eb5a3af`
- Ending source commit: `f019dbd208395f6a7e787991b50fba1b64307b85`; status-document update follows.
- Scope: Dashboard module dependency and customer-count correctness audit while Operations CI verification continued.
- Changed files:
  - `feature/dashboard-ui/build.gradle.kts` — explicitly declared the Customer, Finance and Inventory domain modules consumed by DashboardFragment (`CustomerInsightsMapper`, `FinanceMetricsPolicy`, `InventorySummaryMapper`). Dashboard UI continues to depend on domain contracts only; no feature data/UI dependency was added.
  - `feature/dashboard-domain/src/main/kotlin/com/mmbazaar/admin/data/model/DashboardStatsMapper.kt` — stopped counting a user row with both blank ID and blank phone as a real customer.
  - `feature/dashboard-domain/src/test/kotlin/com/mmbazaar/admin/data/model/DashboardStatsMapperTest.kt` — added a regression test for user/order/chat rows without any stable customer identity.
  - `FEATURE_MIGRATION_STATUS.md` — updated Dashboard and CI status and recorded this handoff.
- Completed:
  - Read `AGENTS.md`, `ARCHITECTURE.md`, Dashboard feature module trees, Dashboard ViewModels/Fragment, Dashboard repository contract/provider, aggregate data implementation, application composition root and current migration status.
  - Confirmed Dashboard uses its own DashboardViewModel and DashboardActivityLogViewModel; DashboardRepository is composed in `MMBazaarAdminApp` from Orders, Catalog, Supplier, Customer, Finance and Operations domain interfaces.
  - Confirmed Dashboard financial totals are supplied by `FinanceRepository.fetchDashboardFinancialSummary()` and mapped by DashboardStatsMapper; this pass intentionally did not alter supplier settlement, COGS, expense or net-profit formulas.
  - Added the missing explicit Dashboard UI domain dependencies and a blank-identity customer-count regression test.
  - Inspected Run #73 (`49164965502`): it failed at `:core:data:compileDebugKotlin` during dependency resolution because Maven Central returned HTTP 429 for Kotlin artifacts. The log did not reach Operations UI compilation, so the Operations toast fix remains unverified.
- In progress:
  - Dashboard source changes are committed; verification is pending on Run #79 (`49165165601`).
- Pending / not changed:
  - No Dashboard visual redesign, reference-image comparison, runtime interaction test or device screenshot review was performed.
  - No APK build, device verification, PR merge, Supabase schema/RPC change or accounting formula change.
  - Dashboard navigation, report export, chart-period comparison, alerts and widget preference behavior still need runtime/visual regression verification.
- Architecture / dependency decisions:
  - Dashboard UI may consume Customer, Finance and Inventory domain APIs because these are exported domain/policy surfaces; it must not depend on those features' data or UI modules.
  - Keep cross-feature Dashboard aggregation in `:feature:dashboard-data`, composed at the application boundary.
  - Keep financial calculations in FinanceRepository; DashboardStatsMapper remains a projection and must not reimplement accounting formulas.
- Verification:
  - Run #73: **Failed** due Maven Central HTTP 429 dependency resolution in `:core:data`; no source compile conclusion for Operations or Dashboard can be drawn from that run.
  - Dashboard domain unit tests: **Not run locally**; regression test is included in the CI run.
  - Run #79 (`49165165601`): **Failed** overall at Finance UI, Customer UI and Supplier UI compilation. The log confirms `:feature:dashboard-domain:compileKotlin`, `:feature:dashboard-domain:compileTestKotlin` and `:feature:dashboard-domain:test` completed successfully, including the new blank-identity regression test. The log does not show `:feature:dashboard-ui:compileDebugKotlin` completing, so Dashboard UI compilation is not yet verified. The unrelated Finance/Customer/Supplier UI failures were fixed in subsequent commits; see the 2026-12-14 corrective entry.
  - No APK build or device test.
- Risks / blockers:
  - The repository's workflow is currently susceptible to Maven Central rate limiting. Retry verification after the current run completes; distinguish infrastructure failures from Kotlin/compiler failures.
  - Dashboard's large Fragment and presentation complexity remain; source dependency fix is not proof of visual/functional completion.
- Next action:
  1. Re-run the full verification after the Finance/Customer/Supplier UI corrections and confirm Dashboard UI compilation and all module tests. Then continue Dashboard visual/runtime audit without changing backend accounting contracts.
- Handoff note:
  - Keep PR #43 Draft. Do not build an APK or merge. Continue from latest branch head and this document; do not repeat the Dashboard dependency and blank-customer fixes.


### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Starting source commit: `f019dbd208395f6a7e787991b50fba1b64307b85`.
- CI failure inspected: Run #79 (`49165165601`), job `151242881014`.
- Confirmed failures:
  - `:feature:finance-ui:compileDebugKotlin`: missing `androidx.swiperefreshlayout.widget.SwipeRefreshLayout` classpath; `EditText.singleLine` was not a valid Kotlin synthetic property in the two expense fields.
  - `:feature:customer-ui:compileDebugKotlin`: missing SwipeRefreshLayout classpath.
  - `:feature:supplier-ui:compileDebugKotlin`: missing SwipeRefreshLayout classpath, missing Coil `coil.load` extension, and the toast collector discarded the Boolean error flag but referenced an undefined `isError`.
- Changed files:
  - `feature/finance-ui/build.gradle.kts` — added direct `androidx.swiperefreshlayout:swiperefreshlayout:1.1.0` dependency.
  - `feature/customer-ui/build.gradle.kts` — added direct SwipeRefreshLayout dependency.
  - `feature/supplier-ui/build.gradle.kts` — added direct SwipeRefreshLayout and Coil 2.7.0 dependencies used by its own source.
  - `feature/finance-ui/src/main/java/com/mmbazaar/admin/ui/finance/FinanceFragment.kt` — changed the two EditText declarations to `isSingleLine = true`.
  - `feature/supplier-ui/src/main/java/com/mmbazaar/admin/ui/supplier/SupplierListFragment.kt` — destructures `(message, isError)` from the toast event and forwards the actual error state to AdminToast.
  - `FEATURE_MIGRATION_STATUS.md` — records this exact CI failure and corrective work.
- Architecture / behavior:
  - Dependencies are declared by the feature UI modules that directly use SwipeRefreshLayout and Coil; no UI-to-data or cross-feature UI dependency was introduced.
  - Supplier toast success/error semantics are now forwarded correctly; no repository or supplier settlement behavior changed.
  - Finance expense form behavior remains the same; only the Android TextView Kotlin property spelling was corrected.
- Verification:
  - Run #79: **Failed** on the three feature UI modules listed above. The log confirms the previous Core, Operations UI and multiple feature data/domain compile tasks completed before the UI failures.
  - Corrective changes committed separately; a fresh full module verification is required. No successful compile claim is made yet.
  - No APK build, device test or PR merge.
- Remaining / next action:
  1. Inspect the workflow triggered by these corrective commits and fix only the next confirmed blocker.
  2. Continue until the complete verification workflow passes, then continue runtime/navigation/realtime and reference-image visual QA.
- Handoff:
  - Continue from the latest `refactor/supplier-domain` branch head. Keep PR #43 Draft; do not build an APK or merge without explicit owner approval.


### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- CI failure inspected: Run #89 (`49165522758`), job `151244019831`.
- Confirmed result: Dashboard domain tests passed; Dashboard UI, Finance UI, Customer UI, Supplier UI, Marketing UI, Operations UI, Inventory UI and several data/domain modules shown in the log compiled. Full workflow failed only at `:feature:settings:settings-data:compileDebugKotlin`.
- Exact blocker: `FeatureSettingsControlCenterRepository.kt` imports and uses `kotlinx.coroutines` (`coroutineScope`, `async`, `CancellationException`), but `:feature:settings:settings-data` did not declare the coroutine library on its own compile classpath.
- Changed files:
  - `feature/settings/settings-data/build.gradle.kts` — added direct `kotlinx-coroutines-android:1.8.1` dependency, matching the version used by the other feature data module that directly uses coroutines.
  - `FEATURE_MIGRATION_STATUS.md` — records this run, exact blocker and correction.
- Verification: Run #89 failed at Settings Data compilation. Dashboard UI compilation is now confirmed to have completed successfully in this run; the Dashboard domain tests also passed. The new Settings dependency correction still requires a fresh full workflow run. No full-build success claim.
- No APK build, device verification, PR merge, backend contract or accounting formula change.
- Next action: inspect the workflow triggered by this correction and fix only the next confirmed blocker. Keep PR #43 Draft.


### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- CI failure inspected: Run #94 (`49165761835`), job `151244794954`, checked-out source commit `6301f4d729c6c957171cccbb97d01901f06f8827`.
- Confirmed progress: Settings Data, Dashboard Domain tests, Finance/Customer/Supplier/Operations/Inventory UI, Marketing UI, Catalog/Orders/Supplier/Finance/Customer/Inventory data modules shown in the log compile. The run failed in Dashboard UI, Catalog UI and Orders UI.
- Exact failures found:
  - DashboardFragment referenced an undefined `ordersFeatureViewModel` for the two dashboard order shortcuts.
  - CategoryManagementFragment, ProductsFragment, OrdersFragment and RefundManagementFragment destructured toast events but discarded the Boolean error flag before passing `isError` to AdminToast.
  - ProductsFragment called a nonexistent `CatalogViewModel.refreshTable` instead of the existing `refreshCatalogTable` API.
- Changed files:
  - `core/ui/src/main/java/com/mmbazaar/admin/ui/AdminNavigator.kt` — added `openOrdersWithFilter(status, backStackName)` to expose an initial order filter without coupling Dashboard UI to Orders UI.
  - `feature/admin-shell-ui/src/main/java/com/mmbazaar/admin/ui/MainActivity.kt` — implemented the new navigation handoff in the shell, setting OrdersViewModel filter/search state before opening Orders.
  - `feature/dashboard-ui/src/main/java/com/mmbazaar/admin/ui/dashboard/DashboardFragment.kt` — routed dashboard statistic/alert shortcuts through AdminNavigator, preserving pending/all filters.
  - `feature/catalog-ui/src/main/java/com/mmbazaar/admin/ui/products/CategoryManagementFragment.kt` — forwards the actual toast error flag.
  - `feature/catalog-ui/src/main/java/com/mmbazaar/admin/ui/products/ProductsFragment.kt` — forwards toast error state and awaits the existing `refreshCatalogTable("products")` operation after category approval.
  - `feature/orders-ui/src/main/java/com/mmbazaar/admin/ui/orders/OrdersFragment.kt` and `RefundManagementFragment.kt` — forward the actual toast error flag.
  - `FEATURE_MIGRATION_STATUS.md` — records this CI failure and all corrections.
- Architecture / behavior:
  - Dashboard UI no longer needs to know about or instantiate the Orders feature ViewModel. The application shell owns the cross-feature navigation handoff through AdminNavigator.
  - Existing status filter and search reset behavior for Dashboard shortcuts is preserved.
  - Toast success/error presentation now receives the actual event Boolean; refresh uses the already exposed Catalog ViewModel API.
  - No database, Supabase, accounting, settlement, serialization or API contract was changed.
- Verification:
  - Run #94 failed at Dashboard UI, Catalog UI and Orders UI Kotlin compilation with the errors listed above. Settings Data now compiles with the direct coroutine dependency.
  - Corrective source commits have been pushed; the latest full verification must be inspected before claiming these fixes compile.
  - No APK build, device verification or PR merge.
- Next action: inspect the newest workflow run for these source commits; continue with any newly confirmed compiler/test failures, then audit remaining architecture and feature behavior gaps. Keep PR #43 Draft.


### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Verification run: #105 (`49166061129`), job `151245758034`, source commit `93c96fe291479bfdf216dd0708dc11f0d59f2479`.
- Result: **SUCCESS**. GitHub Actions completed the `verify` job successfully. The log confirms `:app:compileDebugKotlin` completed and Gradle reported `BUILD SUCCESSFUL in 1m 15s`.
- Confirmed compiled fixes: Dashboard UI, Catalog UI, Orders UI, Settings Data, Finance/Customer/Supplier UI, Operations UI, Inventory UI, feature data modules, and app Kotlin compilation all passed in this run. Dashboard Domain regression tests and the other domain tests scheduled by the workflow passed; many UI/data modules have no unit-test source and report `NO-SOURCE`.
- Corrections verified by this run:
  - Dashboard order shortcuts now pass status filters through the AdminNavigator shell boundary; Dashboard UI no longer references OrdersViewModel directly.
  - Catalog category/product and Orders/refund toast collectors preserve the Boolean error state.
  - Product category-review refresh calls the existing `refreshCatalogTable` API.
  - Settings Data declares the coroutines dependency it directly uses.
- Scope limitations: this is module verification and app Kotlin compilation, not APK packaging, device/runtime verification, backend integration verification, screenshot comparison or proof that every feature migration criterion is complete.
- No APK build, device verification or PR merge.
- Next action: continue the remaining feature-boundary/state/realtime audit and reference-design visual QA; keep PR #43 Draft until those checks and any remaining migration work are complete.


### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `refactor/supplier-domain` / #43 (open, Draft)
- Scope: Fix a Dashboard-to-Orders navigation presentation edge case found during post-compile behavior review.
- Changed files:
  - `feature/orders-ui/src/main/java/com/mmbazaar/admin/ui/orders/OrdersFragment.kt` — initializes the selected status chip from the existing OrdersViewModel filter when the screen opens. Dashboard shortcuts can now set the pending/all filter through AdminNavigator and the Orders screen shows the matching selected chip instead of visually suggesting a different filter.
  - `FEATURE_MIGRATION_STATUS.md` — records the behavior correction and pending verification.
- Verification baseline: Run #105 (`49166061129`) passed all module verification tasks and `:app:compileDebugKotlin` before this additional chip-state correction. The new change requires a follow-up workflow run.
- No backend, accounting, Supabase, serialized model or repository behavior changed. No APK build, device verification or PR merge.
- Next action: verify the chip-state correction in the next full module workflow and continue the feature navigation/realtime audit.


### 2026-12-14 | Contributor: ChatGPT
- Documentation alignment:
  - Updated `ARCHITECTURE.md` to match the current feature module inventory, retired legacy modules, shell-only AdminSessionViewModel, AdminNavigator ownership, feature data composition and current verification boundaries.
  - Explicitly documented the nested Gradle feature path layout as a remaining gap rather than implying it is already complete.
  - Recorded Run #105 as the latest successful module verification while distinguishing it from APK/device/backend/visual QA.
- No source behavior changed in this documentation-only update. PR #43 remains Draft; no APK build or merge.


## APK build failure and workflow correction (2026-12-14)

- Main-branch APK workflow run `49166880304` (commit `d3e38c82abbccfeed5b0ebb9f3bb4ac9ebf2cb11`) failed before APK packaging.
- Root cause: `.github/workflows/build_apk.yml` still referenced retired Gradle projects `:data:repository` and `:feature:management-ui`, so Gradle stopped with `Cannot locate tasks that match ':data:repository:testDebugUnitTest' as project 'data' not found`.
- Corrected the APK workflow to use the current module task list from `.github/workflows/verify-modules.yml`, including settings, operations, auth, feature data/UI modules and `:app:compileDebugKotlin`. APK assembly remains a separate step after checks.
- Workflow correction commit: `72892a25b0b9165f3a391ed0ce7e7a861dcbc95f`.
- Verification state: correction committed to `main`; a fresh APK workflow run is still required. No APK artifact has been produced by the failed run.
- Next action: manually dispatch `Build MM Bazaar Admin APK` on `main` and inspect test/build output; only claim delivery after `MM-ADMIN.apk` is present in the successful run artifact.


### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `main` / follow-up work after merged PR #43
- Starting commit: `a1fa62ec9f145298355efd0928196da05808862d`
- Ending commit: `146c4bef83bfd88b4c70ee54991433a390747653` (status reconciliation commit)
- Scope: Reconcile the migration handoff with the actual main-branch state and audit dashboard accounting ownership.
- Changed files:
  - `FEATURE_MIGRATION_STATUS.md` — corrected current verification, APK, merge and module compile status; added this handoff entry.
- Completed:
  - Verified `main` points to `a1fa62ec9f145298355efd0928196da05808862d`.
  - Verified PR #43 is merged, not Draft.
  - Verified Build MM Bazaar Admin APK Run #49167308379 succeeded on `main`; all configured module test tasks and `:app:compileDebugKotlin` passed, `assembleDebug` succeeded, and artifact `MM-ADMIN` (ID `16697494818`) was uploaded.
  - Audited `DashboardStatsMapper`, `FinanceMetricsPolicy`, `InventorySummaryMapper`, `FinanceRepository` and `FeatureDashboardRepository`. Dashboard financial totals are sourced from the Finance repository's server-ledger summary; the mapper is a projection and does not duplicate profit/settlement formulas. Inventory's displayed stock-cost value uses known positive purchase prices and excludes missing-cost products from the known-cost subtotal.
- In progress:
  - Feature ViewModel/realtime/role-specific edge-case audit.
  - Dashboard and all-screen visual QA against the reference design.
  - Device installation, runtime and backend integration regression checks.
- Pending / not changed:
  - No Kotlin, XML, Gradle or backend source code changed in this documentation/audit pass.
  - No physical-device test or screenshot comparison was performed.
  - Nested Gradle project paths remain a documented architecture gap; do not perform a bulk move without per-feature compile checks.
- Architecture / dependency decisions:
  - Keep authoritative financial and settlement calculations in Finance/Supplier repositories; Dashboard remains a read-only projection.
  - Preserve missing inventory purchase-cost values as unknown; do not silently treat them as zero-cost inventory.
  - PR #43 is merged; subsequent source changes require a new branch and PR.
- Verification:
  - GitHub main branch, PR #43, workflow run #49167308379, job steps and artifact metadata inspected.
  - Dashboard/Finance/Inventory policy source files fetched and reviewed.
  - Gradle workflow result: **SUCCESS**; device/runtime/backend/visual QA: **Not run**.
- Risks / blockers:
  - Successful compilation and APK packaging do not establish that all screens, accounting edge cases, realtime updates or Supabase interactions behave correctly on a device.
  - Current main-branch documentation previously understated the successful APK build and incorrectly described PR #43 as Draft; this entry corrects those statements.
- Next action:
  1. Continue the screen-by-screen ViewModel, realtime, permission and navigation audit; add targeted tests for any confirmed logic defect before changing behavior.
- Handoff note:
  - Start from current `main`, not the merged PR branch. Read this file and `ARCHITECTURE.md` first. The latest APK artifact is already available from Run #49167308379; do not rebuild unless a new source commit needs validation.

## Latest access-control audit

- Date: 2026-12-14
- Scope: Admin shell navigation authorization.
- Updated `feature/admin-shell-ui/src/main/java/com/mmbazaar/admin/ui/MainActivity.kt`:
  - Bottom navigation now checks the existing role policy before opening Orders, Products, or Settings.
  - Direct Finance navigation now checks the `finance` feature key.
  - Direct own-inventory navigation now checks the `ownproducts` feature key.
  - The shared local-section navigation helper now repeats the role check as a defensive boundary.
- Updated `core/model/src/test/kotlin/com/mmbazaar/admin/data/model/AdminAccessPolicyTest.kt` with role-policy assertions for Finance and own-inventory access.
- Existing role policy remains authoritative; no role permissions or backend/RLS rules were broadened.
- Verification: later confirmed by successful Run #49206138110, including the new access-control unit tests, app compile and APK packaging.
- Remaining: continue realtime/navigation edge-case and reference-image UI audit. Device/backend verification remains outstanding.

## Owner-requested final verification and APK handoff

- Date: 2026-12-14
- Source commit tested: `2da4474028992dcc654490ee8d24a1bf713ebea5` on `main`.
- Access-control source changes:
  - `MainActivity` checks existing role policy before Orders, Products and Settings bottom-nav destinations.
  - Finance, own inventory and local section navigation also enforce role policy at the shell boundary.
  - `AdminAccessPolicyTest` adds Finance and own-inventory role assertions.
- Verification run: [GitHub Actions Run #49206138110](https://github.com/rummon4443-cmyk/MM-Bazaar-Admin-Panel/actions/runs/49206138110) — **SUCCESS**.
  - All configured module unit-test tasks passed.
  - `:app:compileDebugKotlin` passed.
  - `assembleDebug` passed.
  - APK rename and artifact upload passed.
- APK artifact: `MM-ADMIN`, artifact ID `16714528756`, 13.5 MB ZIP; contained `MM-ADMIN.apk` (14,631,051 bytes). Artifact expires 2027-03-14.
- Temporary one-time workflow used for this explicitly requested build was removed from `main` after the successful run. The regular APK workflow remains manual-only.
- This build proves the configured automated tests, compile and packaging only. Physical-device install, Supabase runtime/RLS, live Realtime reconnect, full navigation/back-stack and visual reference comparison remain unverified.
- The accepted nested Gradle module paths and the broader feature ViewModel/realtime audit remain tracked as architecture work; no bulk module moves were attempted because they require per-move build and behavior checks.
- Handoff: continue from current `main`, read this file and `ARCHITECTURE.md`, and do not treat APK packaging as proof of runtime or visual completion.


## Nested feature module migration (2026-12-14)

- Owner-requested scope: Dashboard, Orders, Catalog, Finance, Customer, Supplier and Inventory.
- Moved each feature's existing UI, domain and data module directory under its feature folder: `feature/<name>/<name>-ui`, `feature/<name>/<name>-domain`, and `feature/<name>/<name>-data`.
- Updated Gradle project includes to the nested paths `:feature:<name>:<name>-<layer>` and updated the module-verification workflow task paths. Verification workflow now runs on pushes to `main`; the APK workflow remains manual-only and was not triggered.
- Existing source files, module build scripts, namespaces, dependencies, repository code, Supabase contracts and feature logic were moved without content changes.
- Verification status: repository tree/settings/workflow consistency updated. A fresh GitHub Actions verification run is required after this commit; no APK build was requested or performed, and no device/backend runtime test is claimed.

- Follow-up consistency correction: all Gradle project dependencies in app and feature build scripts now reference the nested project paths; the manual APK workflow task list was updated to those same paths. The APK workflow remains manual-only and was not dispatched.


### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `main` / direct owner-requested update
- Starting commit: `c56e59cfb6778990dc1c81fe5bee913835c9cd4a`
- Ending commit: to be recorded by this migration commit
- Scope: Complete the remaining Auth, Marketing and Operations nested feature module directory migration.
- Changed files:
  - `feature/auth/{auth-ui,auth-domain,auth-data}/` — moved the three existing Auth modules under the Auth feature directory without changing source contents.
  - `feature/marketing/{marketing-ui,marketing-domain,marketing-data}/` — moved the three existing Marketing modules under the Marketing feature directory without changing source contents.
  - `feature/operations/{operations-ui,operations-domain,operations-data}/` — moved the three existing Operations modules under the Operations feature directory without changing source contents.
  - `settings.gradle.kts` — updated all nine Gradle project includes.
  - `app/build.gradle.kts` — updated Auth, Marketing and Operations domain/data project dependencies.
  - `feature/admin-shell-ui/build.gradle.kts` — updated Auth, Marketing and Operations UI project dependencies.
  - `.github/workflows/verify-modules.yml` and `.github/workflows/build_apk.yml` — updated affected Gradle task paths; APK workflow remains manual-only and was not triggered.
  - `ARCHITECTURE.md` — documented the complete nested layout and standalone shell boundary.
  - `FEATURE_MIGRATION_STATUS.md` — updated target/current structure and recorded this handoff.
- Completed:
  - All eleven feature groups (Dashboard, Orders, Catalog, Finance, Customer, Supplier, Inventory, Settings, Auth, Marketing and Operations) now follow the nested feature module directory convention.
  - The standalone `admin-shell-ui` remains separate as the app shell.
  - Existing module tree contents were reused unchanged; no Kotlin source, database contract or Supabase behavior was edited.
- In progress:
  - Gradle dependency resolution, unit tests and app compilation for the new nested project paths.
- Pending / not changed:
  - No APK build was started.
  - Device/runtime, backend integration and reference-image visual QA remain pending.
- Architecture / dependency decisions:
  - Auth, Marketing and Operations now use `:feature:<feature>:<feature>-<layer>` project paths, consistent with the other eight feature groups.
  - Existing dependency direction and module contents were preserved.
- Verification:
  - Source tree and current Gradle references inspected on `main` before the move.
  - Gradle tests/compile: Not run in this session; the push-triggered verification workflow will provide the authoritative result.
  - APK build: Not run (not authorized in this task).
- Risks / blockers:
  - Build correctness remains unverified until the GitHub Actions verification run completes.
- Next action:
  1. Inspect the push-triggered `Verify MM Bazaar Admin Modules` workflow run for this commit, fix any path/dependency failures, and update this log with the exact result.
- Handoff note:
  - Do not trigger the APK workflow without separate explicit owner approval. The next contributor should start from the ending commit SHA and the verification run for this migration.


### 2026-12-14 | Contributor: ChatGPT
- Branch / PR: `main` / direct owner-requested maintenance step
- Starting commit: `51f1c7ddf16ad8d78a2120e0f22deb5124449e6d`
- Ending commit: to be recorded by this dependency-repair commit
- Scope: Repair Gradle project references left behind by the Auth, Marketing and Operations nested directory move.
- Changed files:
  - `feature/auth/auth-data/build.gradle.kts` — corrected Auth domain project path.
  - `feature/auth/auth-ui/build.gradle.kts` — corrected Auth domain project path.
  - `feature/dashboard/dashboard-data/build.gradle.kts` — corrected Operations domain project path.
  - `feature/marketing/marketing-data/build.gradle.kts` — corrected Marketing, Catalog domain project paths.
  - `feature/marketing/marketing-ui/build.gradle.kts` — corrected Marketing domain project path.
  - `feature/operations/operations-data/build.gradle.kts` — corrected Operations domain project path.
  - `feature/operations/operations-ui/build.gradle.kts` — corrected Operations domain project path.
  - `feature/settings/settings-data/build.gradle.kts` — corrected Orders, Catalog, Customer, Operations, Finance and Dashboard domain project paths.
  - `FEATURE_MIGRATION_STATUS.md` — recorded the verification failure evidence, corrections and next phase boundary.
- Completed:
  - Identified the exact CI failure in Run #49208150870: Gradle could not resolve the old `:feature:auth-domain` project path from `:feature:auth:auth-data`.
  - Audited feature Gradle scripts and replaced stale flat project paths with the corresponding nested paths.
  - No Kotlin behavior, resource files, backend contracts or runtime logic changed.
- In progress:
  - Re-run module verification to validate the complete nested project graph.
  - Plan the next bounded UI ownership step: extract the splash entry flow, keep Login UI/auth behavior inside Auth, keep MainActivity/navigation in the shell, and separate genuinely reusable buttons/fields/dialog/toast/theme primitives from feature-specific controls.
- Pending / not changed:
  - No APK was built or packaged.
  - No Activity, layout, drawable, button implementation or UI resource was moved in this maintenance step.
  - No database/Supabase behavior changed.
- Architecture / dependency decisions:
  - A button is a reusable design-system component, not a separate Gradle feature/module per instance. Each feature owns its button placement, click action, state and validation; only common visual primitives are shared.
  - Splash is an app-entry feature; Auth owns login state and login presentation; admin-shell owns main app navigation/composition. These boundaries avoid cyclic dependencies.
- Verification:
  - Inspected GitHub Actions Run #49208150870 and its job log. It failed at Gradle configuration because of stale project references, before tests or Kotlin compilation ran.
  - Verification after this repair: queued by the push; exact run result to be added after completion.
  - APK build: Not run.
- Risks / blockers:
  - The shared `:core:ui` module still contains both shared design primitives and feature-specific layouts/resources. Moving those resources requires a resource-reference audit to avoid breaking IDs, themes and generated bindings.
- Next action:
  1. Confirm the nested module dependency graph with the push-triggered verification workflow; then start the isolated Splash/Auth/Shell UI ownership migration using the resource and manifest dependency audit.
- Handoff note:
  - The user requested a complete independent feature structure from Splash and Login through all app sections, including button-level behavior. Continue incrementally under `AGENTS.md`: reusable design primitives belong in a shared design-system module, feature-specific controls/state stay with their feature, and do not create a Gradle module for every individual button.


## 2026-12-14 — Splash feature extraction (stage 1)

- Verification prerequisite passed: main-branch run #49208509780 for commit `ccd12c132952514097637b7c1fc145c523780c77` completed the configured module unit tests and app compilation successfully.
- Added the independent Gradle module `:feature:splash:splash-ui`.
- Moved `SplashActivity.kt` and `activity_splash.xml` out of the application shell/shared UI resource module into the Splash feature module. Existing splash animation, timing, view IDs, visual resources and status/navigation bar behavior are preserved.
- Splash now launches Login through the explicit in-app action contract `com.mmbazaar.admin.action.LOGIN`; it no longer has a compile-time dependency on the shell's LoginActivity.
- The Splash feature declares its own launcher Activity in its module manifest. The app depends on the module; the Login Activity receives the declared action in the app manifest.
- Shared visual assets/colors remain in `:core:ui` for this bounded step because login and splash currently share resources. They are not duplicated or removed.
- Supabase, authentication, login flow, existing session/biometric behavior, business rules and backend contracts were not changed.
- Verification for this extraction: pending CI after commit. No APK was built or packaged.
- Next bounded stage: audit and extract Login UI into the Auth UI module while retaining its AuthViewModel, biometric flow, session verification and shell navigation handoff.


## 2026-12-14 — Authentication screen ownership (stage 2)

- Starting commit: `d5dba63eb96440875f7ef92216ca54102f9f3823`
- Splash extraction verification: GitHub Actions Run #49208949869 completed successfully; all configured module tests and app compilation passed.
- Moved `LoginActivity.kt` from `:feature:admin-shell-ui` into `:feature:auth:auth-ui`, retaining its existing package/class name so the installed component identity remains stable.
- Moved `activity_login.xml` from `:core:ui` into `:feature:auth:auth-ui`; enabled ViewBinding in Auth UI and updated the generated binding import to the Auth UI namespace.
- Added the Login Activity declaration and LOGIN action filter to the Auth UI library manifest. Removed the duplicate app-level Login declaration so manifest ownership follows the feature.
- Kept AuthViewModel and AuthRepositoryProvider flow unchanged. Credential login, existing-session verification, biometric unlock, crash-report display, button states, feedback and admin role verification remain in the Auth feature.
- Login now opens MainActivity using an explicit component-name handoff; shell logout similarly opens LoginActivity using an explicit component-name handoff. This avoids a compile-time Auth UI -> shell dependency and prevents a Gradle cycle.
- Shared theme, color, drawable and AdminUtils resources remain in `:core:ui` because Splash/Login still use the shared visual system. No assets were duplicated or deleted.
- No Supabase schema/RPC, authentication contract, role policy, business logic or database behavior was changed.
- Verification: GitHub Actions Run #49209275110 completed successfully on commit `cd4fb938c5aadac0795ced25db881e2a5ae1b846`; all configured module unit-test tasks and app compilation passed. No APK was built.
- Next stage: inspect and separate remaining feature-specific layouts/resources from `:core:ui` into their owning UI modules, then extract shared primitives into `:core:design-system` only after dependency/resource audit.


## 2026-12-14 — Login extraction verification and resource ownership audit

- Login extraction commit: `cd4fb938c5aadac0795ced25db881e2a5ae1b846`.
- Verification: GitHub Actions Run #49209275110 completed successfully. The configured module unit-test tasks and app compilation passed. This is compile/test evidence only; it is not device, backend or visual QA.
- Resource audit started after successful verification. `:core:ui` still contains a mix of shared visual resources and feature/shell layouts. Identified layout ownership candidates include Dashboard (`fragment_dashboard`, `item_dashboard_stat`), Orders (`fragment_orders`, `item_order`), Catalog (`fragment_products`, `item_product`, product dialogs), Settings (`fragment_settings`, `fragment_toggles`, `section_settings_control_center`), and Shell (`activity_main`, `fragment_sections`, navigation menus). Generic row/list layouts and palette/theme assets require call-site checks before moving.
- Dashboard currently imports generated resources and ViewBinding from `:core:ui`; it also uses shared `item_simple_row` binding and shared drawable/style resources. Therefore, resource moves must include the matching binding/R imports, ViewBinding enablement, transitive dependency checks and drawable ownership audit. No resources were moved in this audit step.
- Architecture documentation corrected to reflect that LoginActivity now belongs to Auth UI; the next UI ownership stage is remaining feature-specific resources and shared design-system separation.
- No source code, resource files, Supabase contracts, authentication behavior or business logic changed in this documentation/audit step. No APK build was started.
- Next bounded stage: extract the Dashboard-owned layout resources after completing the exact XML/drawable/string/style reference map, then run module verification before touching another feature.


## 2026-12-14 — Dashboard UI layout ownership (stage 3)

- Moved `fragment_dashboard.xml` and `item_dashboard_stat.xml` from `:core:ui` into `:feature:dashboard:dashboard-ui`. The Dashboard screen and its eight stat-card include instances now compile from the owning feature's resource namespace.
- Enabled ViewBinding in Dashboard UI. Updated `DashboardFragment` to use the feature-generated `DashboardR` and `FragmentDashboardBinding`; retained the shared `:core:ui` resource namespace as `CoreR` for the still-shared dashboard header drawable. Existing `ItemSimpleRowBinding` remains sourced from core UI because it is a generic shared row binding.
- Preserved all XML content, IDs, include references, styling, animation behavior and screen interaction code. No Dashboard ViewModel, repository, Supabase/backend, finance calculation, navigation or access-control logic was changed.
- Shared palette/theme/drawables and generic list-row layout remain in `:core:ui`; this is intentional until their cross-feature usage is audited and the shared design-system module is introduced.
- Verification: GitHub Actions Run #49209870651 completed successfully on commit `c5e026195da8aa4981203d346866a54a45501625`; all configured module unit-test tasks and app compilation passed. This is compile/test evidence only, not device, backend or visual QA. No APK build was run. Device screenshot/visual comparison remains outstanding.
- Next bounded stage: audit remaining Dashboard drawable/string/dimen/style references across source and resource files. Move only assets proven to be Dashboard-exclusive; keep shared palette/theme assets in `:core:ui` until the design-system extraction.


## 2026-12-14 — Dashboard layout migration verification and resource audit (stage 3 follow-up)

- Verified GitHub Actions Run #49209870651 for commit `c5e026195da8aa4981203d346866a54a45501625`: job `verify` completed successfully. All configured module unit-test tasks and app compilation passed.
- This verification does not establish device installation, runtime/backend integration or visual screenshot correctness.
- Began the post-migration resource ownership audit. The remaining shared UI resource tree contains Dashboard-named drawables (`bg_dashboard_filter`, `bg_dashboard_header`, `bg_dashboard_period`, `bg_stat_icon_round`) alongside shared navigation, login, shell and general visual assets. Resource ownership cannot be inferred from filenames alone; no drawable was moved in this audit pass because full call-site verification is still required.
- Dashboard layout extraction remains verified at compile/test level. Existing shared header drawable and generic row binding are intentionally retained until every reference is mapped.
- No Kotlin business logic, ViewModel/repository behavior, Supabase contracts, accounting formulas, access control or navigation behavior changed. No APK was built.
- Next action: complete a repository-wide reference audit for the Dashboard-named assets and their transitive drawable/style references, then move only assets with exclusively Dashboard call sites. Continue with Orders resource ownership only after this bounded audit is documented and verified.


## 2026-12-14 — Migration status documentation CI verification

- Documentation commit `cfffd1564aa4d01f33d2b5ef19bcc63241d72d48` was verified by GitHub Actions Run #49210196345; job `verify` completed successfully.
- All configured module unit-test tasks and app compilation passed for that documentation commit. This is compile/test evidence only, not device, backend-integration or visual QA.
- Dashboard drawable audit remains open. The three simple assets `bg_dashboard_filter`, `bg_dashboard_period` and `bg_stat_icon_round` have no transitive drawable references in their XML definitions; `bg_dashboard_header` is a separate header surface and will remain shared until all layout and Kotlin call sites are verified. No drawable was moved in this pass because repository-wide call-site evidence is not yet complete.
- No application source, Supabase contract, accounting rule, navigation behavior or APK artifact changed in this verification pass.
- Next bounded implementation stage: complete the Dashboard resource call-site map, move only proven Dashboard-exclusive resources, update resource namespace references, then run module verification before starting Orders resource migration.


## 2026-12-14 — Dashboard drawable ownership (stage 4)

- Created Dashboard UI-owned copies of `bg_dashboard_header.xml`, `bg_dashboard_period.xml` and `bg_stat_icon_round.xml` under `:feature:dashboard:dashboard-ui` and removed their former copies from `:core:ui`.
- Updated `DashboardFragment` to resolve the header background through `DashboardR`; the layout resources resolve the period and stat-card backgrounds from the Dashboard UI resource namespace.
- Kept `bg_dashboard_filter.xml` in `:core:ui`: the Dashboard layout and the shared `item_section_tile.xml` both reference it, so it is not Dashboard-exclusive.
- Drawable XML contents, names, shape/gradient/stroke values and existing layout IDs were preserved. No ViewModel, repository, Supabase, accounting, authorization or navigation logic was changed.
- Verification: pending CI for this branch. Runtime/device and visual screenshot QA remain pending. No APK was built.
- Audit limitation: the repository code-search endpoint returned incomplete results for exact drawable-name searches; the move is limited to the three assets with direct Dashboard layout/fragment call sites in the inspected source set. CI is required before this change is considered verified.
- Next: run the module verification workflow for this branch; if green, continue the Orders layout/resource ownership audit in a separate bounded stage.


## 2026-12-14 — Orders and Catalog changes transferred directly to main

- Applied the previously reviewed Orders UI ownership changes directly to `main`: `fragment_orders.xml` and `item_order.xml` now belong to `:feature:orders:orders-ui`; ViewBinding and feature resource/binding references are enabled in `OrdersFragment`.
- Removed the old Orders layout copies from `:core:ui` after their feature-owned copies and Kotlin references were committed to main.
- Applied the previously reviewed Catalog UI ownership changes directly to `main`: `fragment_products.xml`, `item_product.xml` and `dialog_product_form.xml` now belong to `:feature:catalog:catalog-ui`; ViewBinding and feature resource/binding references are enabled.
- Removed the old Catalog layout copies from `:core:ui` after their feature-owned copies and Kotlin references were committed to main. Shared image viewer and shared visual assets remain in Core UI.
- Changes were transferred from reviewed PR #45 and PR #46 file contents, not merged from side branches. Orders PR-head workflow #49211888509 passed; Catalog PR-head workflow #49211489504 passed. These runs verify the reviewed PR heads, not the final main commit.
- **Fresh verification of the resulting main commit is pending.** Runtime/device/backend and visual screenshot QA remain pending. No APK was built.
- PR #45 and PR #46 remain unmerged; side branches are not the source of truth. Close/retire them only after direct-main commits and verification are confirmed.


## 2026-12-14 — Dashboard realtime dependency inversion

- Audited the actual nested Gradle dependency graph and found a remaining UI-to-data edge: `:feature:dashboard:dashboard-ui` depended directly on `:core:data` only to read the process-wide `RealtimeTableEvents` stream from DashboardViewModel and DashboardActivityLogViewModel.
- Added a Dashboard-owned domain event contract (`DashboardRealtimeEvents` / provider) and wired the existing Core Data event stream to it in the application composition root. Dashboard UI now consumes the stable Dashboard domain contract and no longer imports the Core Data event bus.
- Removed the direct `:core:data` dependency from Dashboard UI and added the coroutine Flow API dependency to Dashboard Domain. The existing event names, debounce behavior, refresh table set, refresh ownership, and repository calls are unchanged.
- Updated architecture/status documentation to record the dependency inversion and correct the nested Gradle paths / main-only implementation instructions.
- No Supabase schema, RPC, payload, RLS, serialization, cache, accounting, order-status, or navigation behavior was changed.
- Verification for this commit: GitHub Actions Run #49214185840 (Run #155) completed successfully on `main`; the `verify` job passed all configured module unit-test tasks and app compilation. This confirms source-level compilation for this commit, not device/runtime, backend integration or visual QA. No APK packaging was requested or run.
- Next audit: inspect every remaining UI/data and data-to-other-feature-data Gradle edge, then finish per-feature realtime, role-specific and edge-case checks before declaring the architecture complete.


## 2026-12-14 — Verification result and handoff refresh

- Confirmed `main` points to `0bffdce002ca740abb30281a4285b18410023db4`.
- GitHub Actions Run #49214185840 (Run #155), workflow `Verify MM Bazaar Admin Modules`, completed with conclusion `success`; its `verify` job and the combined module unit-test/app compile step both passed.
- Corrected the architecture document's literal newline typo and replaced its stale pre-migration verification note with the exact verified main commit/run.
- Remaining work is unchanged: complete the full feature Gradle dependency audit; verify per-feature realtime, role-specific and edge-case behavior; run device/backend/navigation and visual QA. The successful workflow does not prove those runtime properties. No APK was built.


## 2026-12-14 — Dashboard header component isolation

- Extracted the existing animated dashboard header into a dedicated `DashboardHeaderView` custom view backed by a ConstraintLayout root.
- Preserved the existing header artwork, IDs, 118dp height, message badge, logout action, and animation behavior; DashboardFragment now accesses header elements through the component boundary.
- This is the first bounded step of the requested Dashboard modularization. Root ConcatAdapter migration, independent section loading/state, and paginated activity/expense lists remain pending.
- No APK was built. CI verification is pending for this commit.


## 2026-12-14 — Dashboard modular sections, independent loading and paged lists

- Replaced the nested scroll container with a root RecyclerView using ConcatAdapter. Search/filter, business heading, metrics, executive overview, analytics, alerts, inventory, customers, finance, live report, business insights, activity, report center, expense summary and recent expenses are 15 independent section layouts/adapters.
- Kept DashboardHeaderView outside the scrolling list. Preserved original section order, XML styling, margins, IDs and click behavior while extracting each original section tree.
- Added DashboardSectionViews so section UI references are resolved only within independently owned section roots.
- DashboardViewModel exposes independent loading/error StateFlows for orders, products, suppliers, customers, chats, expenses and finance. API requests run concurrently and publish successful results as soon as each endpoint completes. Activity logs keep their own ViewModel and now expose loading/error state.
- Recent Activity and Recent Expenses use recycled RecyclerView row holders and incremental client-side pages (10 activity rows / 5 expense rows). Existing backend contracts remain unchanged: Finance keeps its existing paged expense fetch and Operations keeps its latest-60 activity query.
- No Supabase schema/RPC/RLS, authentication, business rules, financial calculations, navigation or backend payload contracts changed. No APK was built or packaged.
- Verification: GitHub Actions Run #49223873635 (Run #181) completed successfully on commit `039b2589c3a58d7786e4a5eaee48b8eeefc75528`; all configured module unit tests and app compilation passed. This is source/test evidence only, not device/runtime/backend or visual screenshot QA. No APK was built.


## 2026-12-14 — Dashboard glass header visual pass (stage 17; verification pending)

- Reworked the existing DashboardHeaderView into a horizontal dark-glass header matching the supplied reference: circular brand mark, MM BAZAAR title with inline Admin badge, welcome line, circular Messages action with unread badge, and red-accent Logout action.
- Preserved the existing header view IDs, DashboardFragment message/logout listeners, role label/name binding, unread badge updates and shimmer/animation target IDs.
- Updated only the header layout and its presentation drawables. No API, Supabase, repository, ViewModel, data-flow, authorization or navigation logic was changed.
- Bottom navigation extraction/styling and Dashboard section-card redesign are separate subsequent stages. Android CI/build and device screenshot comparison are pending; no APK was built.


## 2026-12-14 — Architecture audit baseline (phase 1)

- Confirmed target branch `main` at starting commit `3767a111eba365af5aaa3739ab4ecaf6ad09c5e5`. The repository tree contains 148 Kotlin source files, 57 Gradle build/settings files, 136 XML resources and 13 Kotlin unit-test files.
- ViewModel inventory found feature ViewModels for Auth, Catalog, Customer, Dashboard, Finance, Inventory, Marketing, Operations, Orders, Settings and Supplier; Shell session state remains in Core State. Dashboard has its main ViewModel, activity-log ViewModel and 15 section ViewModel source files. Full lifecycle/state/command ownership tracing remains in progress.
- Core UI resource inventory confirms shared palette/theme/style, generic row/list layouts, product image viewer, Dashboard/Shell message and logout assets, unread badge and invoice watermark remain. Previous feature-owned resource moves are retained. Full per-resource XML/Kotlin call-site mapping is still required before further moves.
- Inspected the Gradle settings and representative app/core/feature build scripts. The intended layering is visible, with Shell acting as feature UI host and app as composition root. Cross-domain contract edges include Inventory -> Catalog, Marketing -> Catalog/Settings and Settings -> multiple feature domains. Complete transitive cycle detection and all remaining build-script inspection are still pending; compile success is not proof of a clean graph.
- Test inventory currently contains 13 Kotlin test files across app, Core Model, Catalog, Customer, Dashboard, Finance, Inventory, Orders and Supplier. Auth, Marketing, Operations, Settings, Shell, Splash, Core Data and several UI/data layers have no dedicated test file in the tree inventory; targeted tests should be added where there is testable logic.
- Latest pre-audit main commit `3767a111eba365af5aaa3739ab4ecaf6ad09c5e5` had GitHub Actions Run #49244123538 completed successfully. This is configured module/unit-test and compile evidence only.
- Role/permission and realtime coverage, authorized live Supabase integration, and physical-device UI/navigation/screenshot QA remain unverified. These require test identities/backend access and an Android runtime; no credentials or device access were assumed. No APK was built.
- This phase changes documentation only. Next bounded phase: complete ViewModel ownership tracing and add missing focused tests without changing existing API, schema, business rules or navigation behavior.
