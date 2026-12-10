# Repository & Build Baseline Inventory — P0.1

**Status:** COMPLETE (static inventory and remote CI baseline verified; local/runtime/backend checks are separately tracked follow-ups)  
**Audit date:** 2026-12-10  
**Audit branch:** `audit/p0.1-baseline-inventory`  
**Audit starting commit:** `b6feb551c4fa5fd046e22e77d8c08c22e8d84dd5`  
**Default branch:** `main` at `b42e983e03cb86de0287e37af5f489d71f603b3a`  
**Scope rule:** Inventory only. No Android source, resource, Gradle, test, migration, or Supabase implementation changes.

> This report is based on the complete GitHub Git tree and source files at the audit starting commit. It is not a local checkout audit, deployed-Supabase inspection, runtime walkthrough, or full security review.

## 1. Git baseline and repository state

- Repository: `rummon4443-cmyk/MM-Bazaar-Admin-Panel`.
- GitHub reports `main` as the default branch.
- Latest `main` commit observed: `b42e983e03cb86de0287e37af5f489d71f603b3a`, message `chore: remove obsolete backup or generated artifact`, timestamp `2026-12-10T04:30:06Z`.
- Architecture/documentation branch `docs/feature-first-modular-architecture` was at `b6feb551c4fa5fd046e22e77d8c08c22e8d84dd5`.
- Compare result: documentation branch is 21 commits ahead of `main`, 0 behind; the only files added in that branch comparison are the six onboarding/architecture documents. Therefore the application source tree is based on the same `main` source snapshot.
- Created task branch `audit/p0.1-baseline-inventory` from that documented checkpoint. Its starting HEAD is the same `b6feb551c4fa5fd046e22e77d8c08c22e8d84dd5`.
- The GitHub API exposes remote refs/commits/trees, not the user's local checkout status. No local clone/worktree is mounted in this execution environment, so local `git status`, local remotes, and uncommitted workstation changes could not be inspected. Do not interpret this as a verified clean local working tree.
- Complete tracked tree at the audit starting commit: 165 tree entries (including directories), 125 tracked files, no truncated Git tree response.

## 2. Repository inventory

| Area | Observed count / contents |
|---|---|
| Kotlin source | 21 files |
| Android XML layouts | 19 |
| Drawable resources | 44 files |
| Launcher assets | 7 files |
| Other Android resources | 9 files, including values, color, menus, and XML provider paths |
| GitHub Actions workflows | 3 |
| Supabase Edge Function source folders | 3 |
| Supabase migration files | 6 |
| Standalone Supabase SQL scripts | 1 |
| Test source files | 0 |
| Gradle wrapper files | 0 |
| Tracked `.gitignore` files | 0 |
| Gradle modules | `:app` only |

### Root/build files

- `settings.gradle.kts`
- `build.gradle.kts`
- `gradle.properties`
- `app/build.gradle.kts`
- `app/proguard-rules.pro`
- No tracked `gradlew`, `gradlew.bat`, or `gradle/wrapper/*`.
- No tracked `.gitignore` was found in the complete tree.
- No separate `:core`, `:design-system`, or `:feature:*` modules exist yet. Feature-First Modular Architecture is the accepted target only; no migration has started.

### Gradle and Android configuration

- Android Gradle Plugin: 8.7.3.
- Kotlin Android and Kotlin Serialization plugins: 2.0.21.
- CI installs Gradle 8.10.2 and Temurin Java 17.
- Namespace and application ID: `com.mmbazaar.admin`.
- compileSdk 35, minSdk 24, targetSdk 35.
- versionCode 1, versionName 2.0.
- Java source/target and Kotlin JVM target: 17.
- ViewBinding enabled.
- `settings.gradle.kts` includes only `:app`.
- Dependencies: Material Components 1.12.0, AppCompat 1.7.0, ConstraintLayout 2.1.4, GridLayout 1.0.0, Fragment KTX 1.8.5, Lifecycle ViewModel/Runtime 2.8.7, Core SplashScreen 1.0.1, Biometric 1.1.0, SwipeRefreshLayout 1.1.0, Coroutines Android 1.8.1, Kotlin Serialization JSON 1.7.3, OkHttp 4.12.0, Coil 2.7.0, and MPAndroidChart 3.1.0.
- No unit-test or instrumentation-test dependencies were found in the app Gradle file.

## 3. Android entry points and source ownership

### Manifest

File: `app/src/main/AndroidManifest.xml`

- Application class: `.MMBazaarAdminApp`.
- Launcher Activity: `.ui.SplashActivity`, exported.
- `.ui.LoginActivity` is exported.
- `.ui.MainActivity` is not exported.
- FileProvider authority: `${applicationId}.fileprovider`, with `@xml/file_paths`.
- Permissions observed: INTERNET and WRITE_EXTERNAL_STORAGE capped at API 28.
- `android:allowBackup="true"`.
- Theme: `@style/Theme.MMBazaarAdmin`.

### Kotlin source map

- App startup/diagnostics: `MMBazaarAdminApp.kt`.
- Shared data models and serialized backend DTO-like models: `data/model/Models.kt`.
- Custom Supabase HTTP/Auth/REST/RPC/Edge Function/Realtime client: `data/remote/SupabaseClient.kt`.
- Broad repository for most app data and operations: `data/repository/AdminRepository.kt`.
- Global application state, sync, role checks, and table refresh: `ui/AdminViewModel.kt`.
- Entry/navigation: `ui/SplashActivity.kt`, `ui/LoginActivity.kt`, `ui/MainActivity.kt`.
- Dashboard: `ui/dashboard/DashboardFragment.kt`.
- Orders: `ui/orders/OrdersFragment.kt`.
- Products: `ui/products/ProductsFragment.kt`, `ProductFormBottomSheet.kt`, `ProductImageViewer.kt`.
- Section management: `ui/sections/SectionsFragment.kt`, `ManagementFragments.kt`, `SupplierDashboardFragment.kt`, `SettingsControlCenter.kt`.
- Custom navigation/header drawables: `CurvedBottomNavDrawable.kt`, `HeaderWaveDrawable.kt`.
- Utilities and invoice: `util/AdminUtils.kt`, `InvoiceRenderer.kt`.

### Current dependency/data flow

```text
SplashActivity -> LoginActivity -> AdminRepository.verifySessionOrLogin()
                                      |
                                      v
                                  MainActivity
                                      |
                                      v
                                  AdminViewModel
                                      |
                       +--------------+---------------+
                       |                              |
                 AdminRepository                SupabaseClient
                       |                              |
                 Models / Utils             Auth + REST + RPC
                                                      + Edge Functions
                                                      + Realtime WebSocket

MainActivity -> Dashboard / Orders / Products / Sections / Settings Fragments
Fragments -> shared AdminViewModel -> shared AdminRepository
```

This is a legacy-preserving single-module structure, not yet Clean Architecture at module/layer boundaries. Fragments in several areas still call repository methods through the shared ViewModel. `ManagementFragments.kt` (1,418 lines), `DashboardFragment.kt` (1,070 lines), `OrdersFragment.kt` (723 lines), `AdminRepository.kt` (393 lines), and `AdminViewModel.kt` (247 lines) are major concentration/coupling points.

## 4. Main user/admin flows observed statically

1. **Authentication/session:** Splash animation routes to Login. Login supports email/password and biometric prompt. Repository signs in through Supabase Auth, then checks `users` for admin role or `staff` for active staff role. Session values are persisted in SharedPreferences by `SupabaseClient`. Authorized users are sent to MainActivity.
2. **Main navigation:** MainActivity uses a BottomNavigationView with five destinations: Dashboard, Orders, Products, Sections, Settings. It performs Fragment transactions directly; no Navigation Component graph was found. Dashboard is selected on activity creation.
3. **Dashboard:** AdminViewModel loads cached orders/products/categories, starts a Realtime subscription and initial table sync. Dashboard displays sales/order/profit/expense/supplier/customer metrics, alerts, charts, recent activity, report export, and expense actions.
4. **Products/catalog:** ProductsFragment supports search/filter, stock adjustment, edit/delete, image viewing, product form, catalog image export, category review, and batch AI category audit. Product image upload calls `admin-image-upload`. The repository also invokes `audit-product-categories`, but no source folder for that function exists in the tracked Edge Function tree; deployed availability is unknown.
5. **Orders:** OrdersFragment supports search/filter/sort, bulk selection/status actions, order detail, notes, cancellation/refund, supplier fulfillment, courier dispatch, and supplier messaging. Several privileged order actions are routed through RPCs.
6. **Sections/management:** SectionsFragment routes to a shared ManagementListFragment. ManagementFragments contains supplier, category, banner, coupon, bundle, customer, review, staff, and chat management. TogglesFragment and SettingsFragment handle feature/store settings; SettingsControlCenter supplies additional control-center actions.
7. **Supplier operations:** SupplierDashboardFragment shows sync runs/events and triggers ResellHat sync and image backfill Edge Functions.
8. **Invoice/export:** InvoiceRenderer renders invoice images; AdminUtils shares invoices/catalog images through Android sharing/FileProvider.
9. **Realtime:** AdminViewModel starts one public-schema Postgres-change subscription and refreshes local tables by event table name. `onCleared()` disconnects the socket.

These are static code-path observations. No device/emulator interaction or end-to-end runtime test was possible in this environment.

## 5. Resource and UI inventory

- Layouts (19): `action_messages.xml`, `activity_login.xml`, `activity_main.xml`, `activity_splash.xml`, `dialog_product_form.xml`, `dialog_product_image.xml`, `fragment_dashboard.xml`, `fragment_list_with_fab.xml`, `fragment_orders.xml`, `fragment_products.xml`, `fragment_sections.xml`, `fragment_settings.xml`, `fragment_toggles.xml`, `item_dashboard_stat.xml`, `item_order.xml`, `item_product.xml`, `item_section_tile.xml`, `item_simple_row.xml`, `section_settings_control_center.xml`.
- Menus: `bottom_nav_menu.xml`, `top_admin_menu.xml`. Bottom navigation IDs: `nav_products`, `nav_orders`, `nav_dash`, `nav_sections`, `nav_settings`.
- Important layout IDs were inventoried from XML. Main screen IDs include `fragmentContainer`, `bottomNav`, `navSurface`, and custom nav button/icon/label IDs. Login IDs include `etEmail`, `etPassword`, `btnLogin`, `btnBiometric`. Product form IDs include `etTitle`, `spCategory`, `spSupplier`, price/stock/variant/image fields, `btnSaveProduct`. Orders uses filter chips, sort/payment/date spinners, selection controls, `rvOrders`. Dashboard includes stat cards, charts, smart alerts, reports, expenses, and activity IDs. Settings includes store/payment/delivery/policy fields and switches.
- Values resources: `bools.xml`, `colors.xml`, `strings.xml`, `styles.xml`, `themes.xml`. Palette centers on navy, emerald, gold, ivory, cream, burgundy, slate, mint, charcoal, and rose, with semantic aliases.
- One XML provider-path file: `xml/file_paths.xml` (cache path).
- Existing XML/ViewBinding implementation and resource IDs are compatibility constraints; no UI/resource edits were made.

## 6. Supabase/backend surface inventory

### Android client integration

`SupabaseClient.kt` implements custom OkHttp calls for Auth sign-in/sign-up/sign-out/token refresh, PostgREST GET/POST/PATCH/DELETE, RPC, Edge Function invocation, local cache, and a Realtime WebSocket. The app embeds a Supabase publishable client key (not a service-role key); no service-role key was observed in Android source. The client stores access/refresh tokens and user identity in SharedPreferences.

`AdminRepository.kt` references these tables/resources: `users`, `staff`, `orders`, `products`, `categories`, `suppliers`, `banners`, `coupons`, `bundles`, `reviews`, `chats`, `chat_messages`, `expenses`, `activity_logs`, `resellhat_sync_runs`, `resellhat_sync_events`, and `product_category_reviews`.

RPCs observed in Android or Edge Function source include:
- `admin_get_orders`, `admin_get_products`, `admin_get_settings`, `admin_save_settings`
- `mmb_search_products`
- `admin_update_order_status`, `admin_handle_order_refund`, `admin_delete_order`, `admin_save_order_note`, `admin_dispatch_order`
- `admin_get_supplier_fulfillment`, `admin_save_supplier_fulfillment`, `admin_detach_supplier_products`
- `admin_review_product_category`, `admin_set_user_blocked`
- `admin_can_manage_products`, `resolve_product_categories`, `validate_resellhat_cron_token`.

Edge Function calls from Android: `admin-image-upload`, `resellhat-sync`, `resellhat-image-backfill`, and `audit-product-categories` (the last has no matching tracked function source directory).

### Tracked Edge Functions

- `supabase/functions/admin-image-upload/index.ts`: user JWT is checked with `admin_can_manage_products`; service-role client performs upload into `product-images`.
- `supabase/functions/resellhat-sync/index.ts`: admin/cron authorization, supplier API fetch, product/category resolution, image mirroring, products/review/sync run/event writes. A supplier identifier is hardcoded in source.
- `supabase/functions/resellhat-image-backfill/index.ts`: admin/cron authorization, image mirroring and source URL cache updates; a supplier identifier is hardcoded in source.
- Edge Functions use environment variables for Supabase URL/anon/service-role credentials. No secret values are included in this report.

### Tracked migrations and SQL

1. `20261206171408_20261206000100_product_image_storage.sql`: creates/updates public `product-images` bucket with 5 MiB limit and JPEG/PNG/WebP allowlist.
2. `20261206171410_20261206000200_manual_supplier_fulfillment.sql`: creates `order_supplier_fulfillment`, enables RLS, revokes direct anon/authenticated access, and adds permission-checked get/save RPCs using `private.can_manage_orders()`.
3. `20261206171412_20261206000300_reprice_supplier_products.sql`: private trigger recalculates supplier-linked product prices when profit percentage changes and updates existing supplier product prices.
4. `20261206171947_supplier_product_image_source_cache.sql`: creates `supplier_product_image_sources`, enables RLS, revokes public/anon/authenticated privileges, grants service_role.
5. `20261206172224_validate_resellhat_cron_token.sql`: validates a Vault-managed cron token and grants execution only to service_role.
6. `20261206172917_restrict_public_product_columns.sql`: restricts public product column selection and documents admin reads through a permission-checked RPC.
7. `supabase/sql/resellhat_sync_reporting.sql` (standalone SQL, not a timestamped migration): creates sync runs/events tables, indexes and unique indexes, enables RLS, adds admin/staff read policies, grants read access, and adds both tables to Supabase Realtime publication.

**Backend audit limitation:** The repository does not contain the complete initial schema, all historical migrations, Supabase config, or a live database/RLS snapshot. The tracked SQL proves only the objects and policies above. It is not sufficient to certify policies for every app table, remote function deployment, bucket policy, or production database state.

## 7. CI and verification baseline

### Workflows

- `.github/workflows/build_apk.yml`: runs on main push, PR to main, or manual dispatch; checks out source, installs Java 17 and Gradle 8.10.2, runs `gradle assembleDebug`, renames APK, uploads artifact. It does not run unit/instrumentation tests.
- `.github/workflows/edge-functions-check.yml`: runs when Edge Function source changes on main/PR; installs Deno 2 and runs `deno check` on all three tracked functions.
- `.github/workflows/supabase-cli.yml`: manual or workflow-file push; installs Supabase CLI and verifies CLI/auth project listing. It does not apply migrations or validate the complete schema.

### Observed remote CI evidence

- Latest `main` APK workflow at audit time: run #154, ID `48472416377`, commit `b42e983e03cb86de0287e37af5f489d71f603b3a`, completed **success**. The job steps confirm Java setup, Gradle setup, `Build Debug APK`, APK rename, and artifact upload all succeeded.
- Latest observed Edge Function check on `main`: run ID `47678717404`, commit `06639fe97fc7e36304c391e9c733f9ce3372e57b`, completed **success** on 2026-12-06. It is older than the current main commit; no claim is made that Edge checks ran on the latest main SHA.
- No test source files were found and no test task is configured in the APK workflow. A missing test suite is a coverage gap, not a passing test result.

### Checks not run in this execution

- Local `git status`, local remote list, and local branch inspection: **NOT RUN**; no repository checkout is mounted.
- Local Gradle build/test: **NOT RUN**; no checkout, no Gradle wrapper, and no local Android SDK/toolchain project setup is available in the execution environment.
- Device/emulator smoke test: **NOT RUN**; no Android runtime attached.
- Live Supabase schema/RLS/function deployment check: **NOT RUN**; this audit used repository source only and did not access or mutate a Supabase project.

## 8. Initial risk register

| ID | Risk / finding | Severity | Evidence and control needed |
|---|---|---|---|
| R-01 | No unit/instrumentation test sources; APK CI does not run tests. | High | 0 test files; characterize login, dashboard, product, order, settings and role behavior before migration. |
| R-02 | Complete base schema and RLS policies are not in this repository snapshot. | High | Only six incremental migrations and one standalone SQL script are tracked; compare all app table access with authoritative Supabase schema/policies before backend-sensitive work. |
| R-03 | App invokes `audit-product-categories`, but no matching Edge Function source directory is tracked. | Medium/High | `AdminRepository.runCategoryVisionBatch` invokes the function; confirm whether it is deployed externally or stale before changing the flow. |
| R-04 | Android app stores session tokens in SharedPreferences while manifest allows backup. | High (needs confirmation) | `SupabaseClient` persists access/refresh tokens; manifest has `allowBackup=true` and no backup exclusion rules were found. Review Android backup behavior and security requirements in a dedicated task; do not silently change manifest during inventory. |
| R-05 | No Gradle wrapper and no tracked `.gitignore`. | Medium | CI installs Gradle 8.10.2 directly; local build reproducibility and generated/local-file hygiene need a scoped decision. |
| R-06 | Broad shared repository/ViewModel and large multi-purpose management fragment create feature coupling. | High architecture risk | `AdminRepository.kt`, `AdminViewModel.kt`, `ManagementFragments.kt` centralize many feature operations. Characterize behavior and dependency edges before Feature-First module extraction. |
| R-07 | Realtime subscription listens to all public-schema table changes from a shared client. | Medium | Validate server publication/RLS, event volume, lifecycle and refresh mapping with a safe integration test. |
| R-08 | Supplier integration uses stored supplier API credentials and hardcoded supplier identity in Edge Function source. | Medium | Verify supplier credential access is restricted by RLS and supplier identity is managed safely; do not expose credential values. |
| R-09 | Remote branch data cannot establish local working-tree cleanliness or live deployed backend state. | Process blocker | Obtain a real checkout/status and safe staging inspection before declaring the baseline fully verified. |

## 9. P0.1 completion state

**P0.1 scope clarification:** P0.1 is a repository/build *inventory*, not a requirement to obtain the user's workstation or production backend access. The complete remote tracked-tree inventory and a successful CI APK build satisfy its inventory/build-evidence scope. Local checkout cleanliness, device runtime, and live Supabase deployment are not inferable from GitHub and are not claimed. They are explicit environment-dependent validation gates for the relevant later work; they must not freeze independent static planning tasks.

Completed in this audit:
- Full tracked Git tree enumerated without truncation.
- Gradle, manifest, Android source ownership, resource/layout inventory, major flows, backend source/migrations, and CI workflows inspected.
- Static dependency map and initial risk register recorded.
- Latest main APK CI build result verified from GitHub Actions.

Environment-dependent follow-ups (NOT RUN; not P0.1 inventory blockers):
- Local checkout branch/remotes/working-tree status cannot be inferred remotely; inspect when a real checkout is available.
- Local Gradle build and device/emulator smoke execution require a real checkout and Android toolchain. The remote main CI `assembleDebug` success is recorded above; it is not represented as a local build.
- No test suite exists. This is a coverage gap, not a passing test result. P0.2 now defines the test plan; P1.2 will add appropriate characterization tests.
- Authoritative deployed Supabase schema/RLS and the `audit-product-categories` deployment must be verified in an authorized staging environment before any task changes or depends on those backend contracts.

**P0.1 is COMPLETE for its defined static inventory scope.** These unperformed checks remain explicit and must be executed at the relevant environment-dependent gate. No source or backend changes were made by P0.1.
