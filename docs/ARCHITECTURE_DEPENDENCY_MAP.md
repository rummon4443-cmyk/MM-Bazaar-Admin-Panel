> **Architecture direction:** This map documents the existing Kotlin/XML Android implementation and its coupling points. The approved target is the legacy-preserving Feature-First Modular Android architecture in `docs/ARCHITECTURE_BLUEPRINT.md` v1.2: each in-scope business feature is eventually extracted into its own Gradle module. The proposed modules are target boundaries only; none are claimed to exist yet. Preserve existing UI, IDs, navigation, and Supabase contracts while migrating incrementally.

# Architecture Dependency Map & Risk Register — P0.3

**Status:** Static mapping complete.  
**Baseline:** `docs/REPOSITORY_BASELINE.md` and current source at the P0.1 audit checkpoint.  
**Target:** Feature-First Modular Architecture v1.3.  
**Important:** This document describes observed legacy dependencies and a proposed target boundary. It does not claim that Gradle modules already exist or that runtime/backend behavior has been verified.

## 1. Current architecture at a glance

The repository currently has one Android Gradle module: `:app`. Feature separation is mostly by Kotlin package and Fragment/Activity, not by Gradle module or strict Clean Architecture boundaries.

```text
:app
 ├── MMBazaarAdminApp
 ├── SplashActivity / LoginActivity / MainActivity
 ├── AdminViewModel (shared app state, role checks, sync, refresh, Realtime)
 ├── AdminRepository (cross-feature CRUD, RPC and Edge Function calls)
 ├── SupabaseClient (Auth, REST, RPC, Edge Functions, cache, Realtime)
 ├── Models.kt (models for most business areas)
 ├── UI packages
 │    ├── dashboard
 │    ├── orders
 │    ├── products
 │    └── sections (management, suppliers, settings)
 └── util (AdminUtils, InvoiceRenderer)
```

Observed central coupling points:
- `AdminViewModel.kt` is shared by multiple screens and coordinates cache, table sync, role checks, refresh and Realtime.
- `AdminRepository.kt` owns operations for orders, products, suppliers, categories, promotions, customers, staff, reviews, chats, settings, expenses and supplier sync.
- `SupabaseClient.kt` combines authentication/session persistence, HTTP transport, PostgREST, RPC, Edge Function invocation, local cache and Realtime.
- `Models.kt` combines models for many business domains.
- `ManagementFragments.kt` combines multiple management screens in one 1,418-line file.
- `DashboardFragment.kt` (1,070 lines) and `OrdersFragment.kt` (723 lines) contain substantial presentation and interaction logic.

These are extraction risks, not proof that each class must be split immediately. Each boundary must be validated by call-site and behavior characterization first.

## 2. Current feature-to-code ownership map

| Current business capability | Current primary UI/source | Current shared dependencies | Backend surface / notes |
|---|---|---|---|
| Authentication & access | `SplashActivity.kt`, `LoginActivity.kt` | `AdminRepository.verifySessionOrLogin`, `SupabaseClient`, `AdminRole` | Supabase Auth, `users`, `staff`; biometric UI is Android-side |
| Main navigation | `MainActivity.kt` | shared `AdminViewModel`, FragmentManager, menu/layout resources | Five tabs: Dashboard, Orders, Products, Sections, Settings |
| Dashboard & reports | `DashboardFragment.kt` | `AdminViewModel`, `AdminRepository`, `Models.kt`, `InvoiceRenderer`/utilities | Orders/products/categories/expenses/activity and dashboard aggregation |
| Orders | `OrdersFragment.kt` | shared ViewModel/repository, order and supplier models | Orders, order status/refund/note/delete/dispatch and supplier fulfillment RPCs |
| Product catalog | `ProductsFragment.kt`, `ProductFormBottomSheet.kt`, `ProductImageViewer.kt` | shared ViewModel/repository, product/category/supplier models | Products, categories, search, image upload function, category review/audit |
| Inventory/stock | Stock controls currently inside product UI/repository | product models, shared repository/ViewModel | Simple and variant stock adjustment; candidate for a separate feature only after behavior boundary is proven |
| Supplier operations | `SupplierDashboardFragment.kt`, supplier paths in `ManagementFragments.kt` | shared ViewModel/repository, supplier/sync models | suppliers, fulfillment, ResellHat sync and image backfill functions |
| Categories | category management in `ManagementFragments.kt`; product category review in product UI | shared repository/models | categories, category review records, resolve/review RPCs |
| Promotions | banner/coupon/bundle management in `ManagementFragments.kt` | shared repository/models | banners, coupons, bundles |
| Customer operations | customer list/actions in `ManagementFragments.kt` | shared repository, AppUser model | users table and user block RPC |
| Staff/access management | staff list/actions in `ManagementFragments.kt` | auth role model, shared repository | staff table, staff auth creation/activation |
| Reviews | review management in `ManagementFragments.kt` | shared repository, Review model | reviews table and review reply/delete actions |
| Chat | chat management in `ManagementFragments.kt`; chat entry in `MainActivity.kt` | shared repository, chat models | chats/chat_messages, read/send/auto-welcome |
| Store settings | `SettingsFragment`, `TogglesFragment`, `SettingsControlCenter.kt` | shared repository, GlobalSettings/FeatureToggles | settings read/save RPCs and feature toggles |
| Expenses/activity | dashboard and management/settings surfaces | shared ViewModel/repository, Expense/ActivityLog | expenses and activity_logs |
| Invoice/catalog export | `InvoiceRenderer.kt`, `AdminUtils.kt` | Order/Product models, Android sharing/FileProvider | Primarily Android rendering/sharing; FileProvider contract |

The table is an ownership map, not a statement that these capabilities are currently independent.

## 3. Observed dependency edges

### 3.1 Presentation and orchestration

- `MainActivity` owns the five-tab Fragment transaction/navigation shell.
- Dashboard, Orders, Products and Sections presentation paths use the shared app-level ViewModel/repository rather than feature-owned contracts.
- `ManagementFragments.kt` is a multi-domain presentation host; extracting one management capability requires separating its key-specific UI, adapter behavior, and repository calls without changing current section routing.
- `SettingsControlCenter.kt` is a reusable control-center helper currently coupled to the existing settings/dashboard presentation path.
- `ProductFormBottomSheet.kt` and `ProductImageViewer.kt` are product-specific UI components and are natural candidates to move with Products after their resource/ID/caller dependencies are inventoried.

### 3.2 Data and backend

- `AdminRepository` is the central data access facade. Feature extraction must first identify method ownership and all callers.
- `SupabaseClient` is a cross-cutting transport/auth/session/cache/realtime implementation. It should be decomposed by responsibility only behind stable interfaces; do not duplicate clients per feature.
- `Models.kt` currently holds cross-domain serialized models. Move domain-owned models with their feature; keep only genuinely shared primitives/contracts in core. Preserve serialization field names and backend payload compatibility.
- RPC and Edge Function names/parameters are backend contracts. Do not rename or alter them during UI/module extraction.
- The deployed base schema/RLS and the deployment state of `audit-product-categories` are unknown. Any task that changes or depends on those backend behaviors must first obtain authorized staging evidence.

### 3.3 Resources and Android platform ownership

- XML layouts, menu IDs, themes, drawables, FileProvider paths, and manifest declarations are currently app resources/contracts.
- During the first extraction, retain resource names and ViewBinding IDs. Move resources only with the owning feature and verify generated binding references.
- Activities requiring exported/launcher declarations, app startup, top-level navigation, and application composition remain in `:app` unless a later ADR explicitly changes that boundary.
- Android-only invoice rendering and file sharing should remain in a feature or platform-facing adapter; pure invoice calculation/formatting can be extracted only after tests characterize it.

## 4. Proposed target Gradle module map

This is a candidate destination map, to be confirmed by P1 characterization and a pilot. Do not create all modules in one change.

```text
:app
:design-system

:core:common
:core:network
:core:auth
:core:testing

:feature:auth
:feature:dashboard
:feature:orders
:feature:products
:feature:inventory
:feature:suppliers
:feature:categories
:feature:promotions
:feature:customers
:feature:staff
:feature:reviews
:feature:chat
:feature:settings
:feature:reports
```

Boundary notes:
- `:app`: Application startup, Splash/Login/Main composition as needed, top-level navigation, dependency wiring, and feature entry points.
- `:design-system`: shared colors/typography/shape tokens and reusable UI components. It must not own business data or Supabase calls.
- `:core:common`: genuinely shared result/error types, dispatching abstractions, identifiers, and small primitives. Avoid turning it into a dumping ground.
- `:core:network`: HTTP transport and Supabase REST/RPC/Edge Function transport abstractions. No feature UI or feature-specific business rules.
- `:core:auth`: session/authentication and authorization contracts/adapters. Keep Android credential/session storage security review explicit.
- `:core:testing`: test fixtures/fakes/helpers only; never required by production feature modules.
- `:feature:* `: each owns its presentation, domain contracts/use cases, data DTOs/mappers/repository implementation, and feature-specific resources.
- `:feature:inventory` is provisional: stock adjustment may remain within Products if characterization shows no independent user workflow/domain boundary. Do not force a module solely to match a name.
- `:feature:reports` is provisional: dashboard analytics and invoice/export boundaries must be mapped before deciding whether this is a separate feature or dashboard-owned capability.

## 5. Target dependency rules

Allowed high-level direction:

```text
:app  ───────────────> feature public entry points
:app  ───────────────> :core:* and :design-system

:feature:*:presentation ──> same feature :domain
:feature:*:data         ──> same feature :domain
:feature:*:domain       ──> :core:common (only shared abstractions)
:feature:*:presentation ──> :design-system
:feature:*:data         ──> :core:network / :core:auth (only required APIs)

:core:* ──X──> :feature:*
:feature:A ──X──> feature:B internals
:feature:*:domain ──X──> Android UI / Supabase transport / presentation
```

Hard constraints:
1. No feature-to-feature dependency on another feature's internal classes, repository, ViewModel, Fragment, or DTO.
2. No dependency cycles.
3. Domain must not depend on Android framework UI, OkHttp/Supabase transport, XML/ViewBinding, or feature presentation.
4. Data implements the owning feature's domain repository contract.
5. Feature public APIs must be intentionally small; `:app` coordinates cross-feature navigation/events.
6. Core modules contain stable shared capabilities, not business workflows or arbitrary shared models.
7. Existing backend payloads, serialization names, table/RPC/function contracts remain unchanged unless a separate approved backend task authorizes them.

## 6. Recommended extraction order and prerequisites

No pilot feature is selected by this static map. P1.1/P1.2 must characterize behavior and identify a low-risk pilot based on coupling, testability, UI/backend complexity, and rollback cost.

Provisional sequence:
1. Establish shared contracts and test seams only after P1 baseline tests.
2. Extract `:design-system` tokens/components in small batches while preserving XML rendering and IDs.
3. Pilot one bounded feature selected by evidence, not convenience.
4. Extract remaining features one at a time, keeping old behavior until parity is proven.
5. Integrate public entry points in `:app`, verify module graph, and remove legacy code only after no callers remain.

Do not extract the large `ManagementFragments.kt` as one unit. Separate its business capabilities individually after each capability's screens, data calls, permissions, and tests are known.

## 7. Risk register and controls

| ID | Risk | Severity | Primary control / required evidence | Blocks |
|---|---|---|---|---|
| AR-01 | Shared ViewModel/repository creates cross-feature coupling and broad regression radius. | High | Call-site inventory, characterization tests, feature-owned contracts, one-feature extraction, parity checks. | Any feature extraction |
| AR-02 | SupabaseClient mixes Auth, storage, REST/RPC, cache and Realtime responsibilities. | High | Define transport/auth/cache/realtime seams; preserve headers, refresh, error and cancellation behavior with tests. | Core network/auth extraction |
| AR-03 | ManagementFragments combines many business areas in one 1,418-line file. | High | Extract one management capability at a time; verify navigation keys, adapter behavior, IDs and permission gates. | Management feature extraction |
| AR-04 | Models.kt mixes serialized models across domains. | Medium/High | Map ownership and JSON fields; move models with feature and test serialization compatibility. | Data/model extraction |
| AR-05 | No test suite or characterization coverage exists. | High | Add tests for role/session, products/stock, orders, settings, realtime and invoice logic before high-risk moves. | Runtime-changing migration |
| AR-06 | Full live Supabase schema/RLS is unavailable in repo. | High | Obtain authorized staging schema/RLS evidence before backend-sensitive changes; no production mutation. | Backend contract changes |
| AR-07 | `audit-product-categories` is called but source is not tracked. | Medium/High | Confirm staging deployment/source owner before changing category-audit flow. | Category audit changes |
| AR-08 | XML/ViewBinding/resource IDs and manual navigation are compatibility-sensitive. | High | Preserve IDs and menu keys; compare screenshots and navigation smoke cases after each UI move. | UI/resource extraction |
| AR-09 | Token storage in SharedPreferences plus backup enabled needs security review. | High | Dedicated security task and backup behavior test; no incidental manifest change. | Auth/session security changes |
| AR-10 | Realtime subscription lifecycle and table refresh mapping are centralized. | Medium/High | Characterize subscribe/unsubscribe, event-to-table mapping, reconnect and duplicate listener behavior. | Realtime/core extraction |
| AR-11 | No wrapper and no tracked .gitignore reduce reproducibility/hygiene. | Medium | Separate decision/task for wrapper and ignore rules; inspect generated/local files before adding. | Build reproducibility changes |
| AR-12 | Supplier sync functions contain supplier-specific identity/config assumptions. | Medium | Review configuration/secret boundaries and test only against staging supplier endpoint. | Supplier sync changes |
| AR-13 | Local checkout/device/backend cannot be inspected from remote GitHub. | Process | Keep these as scoped environment-dependent gates; continue independent repository-verifiable work. | Only tasks that require them |

## 8. Task environment classification

| Work type | Evidence source | Can proceed without local checkout? | Required gate |
|---|---|---:|---|
| Static file/dependency/ownership mapping | GitHub tree and source | Yes | Cite exact paths/symbols and source commit |
| Blueprint, decision and handoff updates | GitHub files/commits | Yes | Review diff and verify branch HEAD |
| CI build status | GitHub Actions | Yes | Confirm run SHA, workflow, job and steps |
| Local Git status/uncommitted changes | User's real checkout | No | User/agent with checkout must inspect; never infer clean |
| Android local build | Checkout + Java/Gradle/SDK | No | Run relevant assemble/test tasks and record output |
| UI/runtime smoke | Device/emulator + staging data | No | Execute applicable `docs/SMOKE_TEST_CHECKLIST.md` cases |
| Live schema/RLS/function deployment | Authorized Supabase staging | No | Read-only inspection first; no production mutation |
| Production deploy/destructive operation | Explicit user approval | No | Separate approval and rollback plan |

## 9. P0.3 exit criteria

- [x] Current Gradle module and major source ownership map documented.
- [x] Shared dependency/coupling points and backend/resource contracts documented.
- [x] Candidate target modules and dependency direction documented without prematurely creating modules.
- [x] Risk register includes severity, controls, and affected work.
- [x] Environment-dependent gates are scoped to tasks that need them.
- [x] No source, resource, Gradle, test, migration, or backend implementation changed.

**P0.3 status:** DONE for static architecture/dependency mapping. Runtime and live backend facts remain subject to their explicit validation gates.
