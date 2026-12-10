# MM Bazaar Admin Panel — Architecture Blueprint v1.2

**Strategy:** Legacy-Preserving, Feature-First Modular Architecture using Clean Architecture + MVVM + Repository Pattern. Every business feature is a separate Gradle module; migration is gradual and evidence-gated.

**Primary rule:** Protect the working application first. Build the new structure alongside the existing implementation, migrate one bounded capability at a time, prove parity, and only then retire legacy code.

---


## 0. Read this first: the architecture in plain language

**Target:** Feature-First Modular Architecture + Clean Architecture + MVVM + Repository Pattern.

Every business feature is a separate Gradle module, not merely a directory under `:app`. Each feature owns its Presentation, Domain, and Data layers. Products can be changed and tested without importing Orders' private ViewModels, repositories, or data sources.

```text
Android Admin App
├── :app                         startup, composition root, app navigation
├── :core:common                 shared primitives and result types
├── :core:network                shared network setup where required
├── :core:database               controlled Supabase client boundary
├── :core:auth                   shared session/auth state
├── :core:navigation             shared navigation contracts
├── :core:security               shared security helpers
├── :core:testing                shared test utilities
├── :design-system               shared theme and reusable UI
└── :feature:<name>              one independent Gradle module per feature
    ├── :feature:auth
    ├── :feature:dashboard
    ├── :feature:products
    ├── :feature:orders
    ├── :feature:categories
    ├── :feature:inventory
    ├── :feature:suppliers
    ├── :feature:customers
    ├── :feature:invoice
    └── :feature:settings

Inside each feature module:
presentation  -> XML / Fragment / ViewModel / Adapter
       ↓
domain        -> business model / repository contract / use case
       ↑
data          -> repository implementation / DTO / mapper / data source
```

The list is a candidate module map, not a claim that every capability already exists. Confirm scope and dependencies during the audit.

### One example: adding a product

1. `ProductsFragment` collects the form and displays screen state.
2. `ProductsViewModel` handles the UI action and exposes loading/success/error state.
3. `CreateProduct` use case applies business rules.
4. `ProductRepository` is a domain interface, not a Supabase class.
5. The data-layer repository implements that interface, maps the model to the existing Supabase contract, and returns a result.
6. The ViewModel updates the UI. The Fragment never runs a Supabase query directly.

### What to build now vs later

| Stage | Structure | Rule |
|---|---|---|
| Target | Every feature is an independent Gradle module | Required end-state; package-only separation is not enough |
| Migration | Establish shared core/design-system modules and extract one feature module at a time | Begin only after Phase 0 and regression-safety gates |
| Never | Create every module and move all code in one change | Too risky; prohibited rewrite-style migration |

**Important:** The module tree is a target map, not a command to create everything immediately. The audit determines the safest pilot and exact dependency graph. Once migration begins, each migrated feature must land as a real Gradle module, not remain only a package.

## 1. Vision and success criteria

Create a maintainable, testable, secure, scalable Android administration application for MM Bazaar without a risky rewrite.

Success means:
1. Existing user-visible behavior remains intact unless a separately approved product change says otherwise.
2. Every business capability has a clear owner and dependency boundary.
3. UI, business rules, data access, and shared infrastructure are independently testable.
4. A bug can be localized to a small area with traceable dependencies.
5. New capabilities can be added without editing unrelated features.
6. Multiple developers/AI agents can work from repository checkpoints without losing project context.
7. Builds, tests, database changes, and handoffs are evidence-based.
8. Every business feature has an independent Gradle module boundary. Shared core modules stay small; more modules without clear ownership are not progress.

No architecture can guarantee that one bug never affects another feature. Shared infrastructure, contracts, navigation, authentication, and database behavior remain integration risks. The goal is to reduce coupling and detect regressions early.

## 2. Existing baseline observed

Repository: `rummon4443-cmyk/MM-Bazaar-Admin-Panel`  
Default branch observed: `main`  
Current Gradle project includes only `:app` in `settings.gradle.kts`.  
Root plugins observed: Android Gradle Plugin 8.7.3, Kotlin Android 2.0.21, Kotlin Serialization 2.0.21.  
App observed: namespace/application ID `com.mmbazaar.admin`, compileSdk 35, minSdk 24, targetSdk 35, Java/Kotlin target 17, ViewBinding enabled.

Observed app dependencies include Material Components, AppCompat, ConstraintLayout, GridLayout, Fragment KTX, Lifecycle ViewModel/Runtime, Core SplashScreen, Biometric, SwipeRefreshLayout, Coroutines, Kotlin Serialization, OkHttp, Coil, and MPAndroidChart.

Observed legacy source organization:
- `com.mmbazaar.admin/MMBazaarAdminApp.kt`
- `data/model/Models.kt`
- `data/remote/SupabaseClient.kt`
- `data/repository/AdminRepository.kt`
- `ui/AdminViewModel.kt`
- `ui/LoginActivity.kt`, `MainActivity.kt`, `SplashActivity.kt`
- `ui/dashboard/DashboardFragment.kt`
- `ui/orders/OrdersFragment.kt`
- `ui/products/ProductsFragment.kt`, `ProductFormBottomSheet.kt`, `ProductImageViewer.kt`
- `ui/sections/ManagementFragments.kt`, `SectionsFragment.kt`, `SettingsControlCenter.kt`, `SupplierDashboardFragment.kt`
- `util/AdminUtils.kt`, `InvoiceRenderer.kt`
- XML resources under `app/src/main/res/layout`, plus drawable/color resources.

Observed backend assets:
- `supabase/functions/admin-image-upload`
- `supabase/functions/resellhat-image-backfill`
- `supabase/functions/resellhat-sync`
- SQL migrations and reporting scripts under `supabase/migrations` and `supabase/sql`.

Observed workflows:
- `.github/workflows/build_apk.yml`
- `.github/workflows/edge-functions-check.yml`
- `.github/workflows/supabase-cli.yml`

**Important:** This is a repository tree/configuration inventory only. It is not a complete code, behavior, security, or database audit. Confirm actual behavior, usages, schemas, and test coverage during Phase 0. Do not treat the proposed feature list below as proof that every feature already exists.

## 3. Architecture principles

- Legacy-first: no rewrite; no destructive cleanup before parity.
- Feature ownership: each feature owns its UI, business logic, and data implementation.
- Dependency inversion: domain defines contracts; data implements them.
- Composition root: app wires navigation and dependencies.
- Shared core: only genuinely cross-cutting capabilities belong here.
- Explicit state: loading, content, empty, and error states are modeled.
- Testability: business rules are testable without Android or Supabase where practical.
- Backward compatibility: preserve public contracts while migration is underway.
- True modularity: each migrated feature is a Gradle module; extract incrementally after its boundary and dependencies are understood.
- Evidence: every migration has a baseline, tests, build evidence, and rollback point.

## 4. Target repository structure

This is the **target Gradle module structure**, not a command to create all modules immediately. Create each module only in its own verified migration task.

```text
MM-Bazaar-Admin-Panel/
├── app/                         # Android entry point / composition root
├── core/
│   ├── common/
│   ├── model/
│   ├── error/
│   ├── logging/
│   ├── network/
│   ├── database/
│   ├── auth/
│   ├── realtime/
│   ├── security/
│   ├── datastore/
│   ├── navigation/
│   ├── dispatchers/
│   └── testing/
├── design-system/
│   ├── theme/
│   ├── typography/
│   ├── icons/
│   └── components/
├── data-shared/                 # Only if multiple features truly share data infra
├── domain-shared/               # Only stable cross-feature domain contracts
├── feature/                    # Gradle project grouping; each child is an independent module
│   ├── auth/
│   ├── dashboard/
│   ├── products/
│   ├── orders/
│   ├── categories/
│   ├── inventory/
│   ├── suppliers/
│   ├── customers/
│   ├── coupons/
│   ├── reviews/
│   ├── chats/
│   ├── banners-content/
│   ├── invoice/
│   ├── reports/
│   ├── settings/
│   └── admin-access/
├── build-logic/                 # Convention plugins, only when justified
├── supabase/                    # Existing backend source/migrations retained
├── docs/
└── .github/workflows/
```

Gradle project path mapping (adopt gradually, after audit):
- `:app`
- `:core:common`, `:core:model`, `:core:error`, `:core:logging`
- `:core:network`, `:core:database`, `:core:auth`, `:core:realtime`
- `:core:security`, `:core:datastore`, `:core:navigation`, `:core:testing`
- `:design-system`
- `:feature:dashboard`, `:feature:products`, `:feature:orders`, etc.

Every feature that is migrated must become its own Gradle module. Do not create every module in one change. Start with the audited lowest-risk feature, measure build/configuration cost, and add modules one at a time.

## 5. Feature-internal micro-architecture

Each feature is an independent Gradle module. Its internal source structure can be:

```text
feature-<name>/
├── presentation/
│   ├── screen/
│   ├── component/
│   ├── adapter/
│   ├── state/
│   ├── event/
│   └── viewmodel/
├── domain/
│   ├── model/
│   ├── repository/
│   ├── usecase/
│   └── validation/
├── data/
│   ├── datasource/
│   ├── dto/
│   ├── mapper/
│   └── repository/
├── navigation/
└── di/
```

Only create a subpackage when there is enough code to justify it. Do not make one-file packages or split every function into a class without a clear responsibility.

### Layer responsibilities

| Layer | Owns | Must not own |
|---|---|---|
| presentation | Android Views/XML, ViewBinding, adapter, UI state/events, ViewModel | Supabase queries, database schema logic |
| domain | business models, repository interfaces, use cases, pure validation | Android UI, Supabase SDK, network implementation |
| data | DTOs, mappers, data sources, repository implementations | screen rendering |
| navigation | feature entry/route contract | other feature internals |
| DI | dependency construction and bindings | business rules |

### UseCase granularity

A UseCase should represent a meaningful business action, not merely wrap a one-line function for ceremony. Examples:
- `ObserveProducts`
- `CreateProduct`
- `UpdateProduct`
- `ArchiveProduct`
- `ValidateProductInput`
- `ObserveOrders`
- `UpdateOrderStatus`
- `GenerateInvoice`

Group closely related use cases only if doing so improves readability and testing. Avoid giant “do everything” use cases.

## 6. Feature capability map

This is a planning taxonomy. Audit the current app and business requirements before declaring any capability in-scope or implemented.

### 6.1 Dashboard
- overview metrics
- sales summary
- order summary
- revenue summary
- stock summary
- analytics/charts
- recent activity

### 6.2 Products
- product list/details
- create/update/archive/delete (confirm business policy before destructive delete)
- search/filter/sort
- image upload/view
- pricing and variants
- availability/status
- bulk operations

### 6.3 Orders
- order list/details
- order search/filter
- status transitions
- confirmation/cancellation
- payment state
- invoice rendering/export
- order timeline/history

### 6.4 Categories and catalog structure
- category CRUD
- category ordering
- category images
- subcategory management
- homepage/catalog sections

### 6.5 Inventory
- inventory overview
- stock-in/stock-out
- adjustment
- stock history
- low-stock alerts
- stock transfer (only if business process supports it)

### 6.6 Suppliers and purchasing
- supplier list/details
- supplier onboarding/edit
- supplier products
- purchase/fulfillment workflow
- supplier payment/history

### 6.7 Customers
- customer list/details
- order history
- address/contact view (privacy-limited)
- search/status
- support context

### 6.8 Coupons and discounts
- coupon CRUD
- validation rules
- discount rules
- usage tracking and limits

### 6.9 Reviews
- review list/details
- moderation
- reply
- reports

### 6.10 Chats and support
- inbox/conversation
- message sending/receiving
- Realtime lifecycle
- support tickets and status

### 6.11 Banners and content
- banner CRUD
- scheduling
- homepage sections
- content publishing

### 6.12 Reports
- sales/order/product/inventory reports
- profit report (only with validated cost data)
- export

### 6.13 Settings
- app/store/profile settings
- notification preferences
- security settings
- theme preferences

### 6.14 Admin access
- admin list/invitation
- roles
- permissions
- access checks
- audit log

## 7. Shared core module responsibilities

| Module | Responsibility |
|---|---|
| core-common | Result wrappers, small extensions, shared primitives |
| core-model | Stable cross-feature value types only |
| core-error | typed errors and safe user-facing mapping |
| core-logging | structured logs, redaction, crash hooks |
| core-network | connectivity and shared HTTP setup if required |
| core-database | Supabase client/configuration boundary |
| core-auth | session/authentication state and policies |
| core-realtime | subscription lifecycle and connection coordination |
| core-security | secure local storage and permission helpers |
| core-datastore | local preferences/settings persistence |
| core-navigation | app-level navigation abstractions |
| core-testing | test fakes, fixtures, dispatcher rules |
| design-system | shared theme and reusable visual components |

Do not let core become a dumping ground. Feature-specific models and queries stay in their feature.

## 8. Dependency rules

Allowed direction:
- `app -> feature entry points + core + design-system`
- `feature presentation -> same feature domain`
- `feature data -> same feature domain + core data infrastructure`
- `feature domain -> Kotlin/platform-neutral contracts`
- `design-system -> Android UI libraries only`
- `core -> no feature dependency`

Forbidden:
- feature A importing feature B's internal repository, datasource, ViewModel, or screen
- domain importing Supabase SDK, Android UI, or data implementation
- core importing a feature
- cycles between Gradle modules
- direct Supabase access from Activity/Fragment/Adapter
- feature-specific business logic in MainActivity or a global ViewModel

Cross-feature collaboration must use a stable public contract, an app-level coordinator, or a narrowly defined shared domain capability. Do not create a shared module just to bypass a boundary.

## 9. Data and Supabase design rules

- One controlled Supabase client configuration; no duplicate client construction.
- Each feature owns its table/query mapping and repository implementation unless a truly shared contract exists.
- Map remote DTOs to domain models; do not leak raw database rows into UI.
- Centralize safe error mapping, but preserve actionable feature context.
- Realtime subscriptions must be scoped to lifecycle/feature ownership and cancelled reliably.
- Do not expose service-role keys in Android.
- Respect RLS; client-side checks are not authorization.
- Treat migrations as append-only history. Add forward migrations; never edit an applied migration.
- Database changes require impact analysis across admin app, user app, website, Edge Functions, SQL jobs, and policies.
- Never run destructive production changes without explicit authorization and backup/recovery plan.

## 10. UI and design-system rules

- Preserve existing XML/ViewBinding implementation during migration.
- Keep existing resource IDs and layout behavior unless a verified migration requires a controlled update.
- Shared components should be extracted only after identifying stable repeated patterns.
- Keep screen-specific UI in its feature.
- Model loading, content, empty, and error states explicitly.
- Respect Android lifecycle, configuration changes, accessibility, screen sizes, and system insets.
- No UI redesign bundled into architecture-only migration.

## 11. Testing strategy

### Levels
1. Pure domain unit tests: validation, use cases, business rules.
2. Data/repository tests: mapping, error conversion, query behavior with fakes/test doubles.
3. ViewModel tests: state transitions and event handling.
4. UI/instrumentation tests: critical screen behavior and navigation.
5. Integration tests: Supabase contract/auth/realtime, using a safe test environment.
6. Regression/smoke tests: login, dashboard, product operations, order operations, settings, and critical workflows.

### Minimum migration parity checks
For each migrated capability:
- document current behavior before changing it
- list UI entry points and all callers
- preserve input/output and side effects
- add tests for important success/failure/empty cases
- verify loading and cancellation behavior
- verify permissions/auth/RLS assumptions
- compare UI and navigation before/after
- run build and relevant tests
- keep legacy fallback until parity is proven

## 12. Phased roadmap and exit gates

Do phases in order. Each phase contains small tasks tracked individually in `WORK_LOG.md`. Never jump to a later phase because it looks easier.

### Phase 0 — Baseline audit and safety
Tasks:
- inspect full source tree and all Gradle/config files
- inspect manifest, themes, XML IDs, navigation, and resource references
- map Activities/Fragments/ViewModels/repositories/data sources
- inspect Supabase calls, schema references, migrations, RLS, Storage, Edge Functions
- inspect workflows and available test coverage
- record baseline build/test results
- create architecture dependency map and risk register
- establish branch/commit/checkpoint process

Exit gate: inventory and dependency map reviewed; baseline commands/results recorded; critical flows documented; risks listed; no unknown destructive dependency before migration.

### Phase 1 — Characterization tests and regression safety
Tasks:
- identify critical user/admin workflows
- add tests around existing behavior without refactoring
- establish test fixtures/fakes
- improve CI checks without changing release behavior
- document manual smoke test procedure

Exit gate: baseline tests/build reliable; critical flows have repeatable verification; known gaps explicitly listed.

### Phase 2 — Shared foundation modules, without moving legacy feature code
Tasks:
- introduce only justified shared Gradle modules for common types, errors, logging, networking/Supabase boundary, auth/session, and testing
- establish safe logging/redaction
- document auth/session and Realtime lifecycle
- introduce dependency wiring strategy
- avoid duplicating existing infrastructure
- keep legacy feature implementation in place until its own migration task

Exit gate: new foundation compiles and is tested; legacy flows still pass; no old code removed.

### Phase 3 — Design-system Gradle module
Tasks:
- inventory repeated UI components
- define tokens/theme only after measuring existing design
- create `:design-system` as a standalone Gradle module
- extract one low-risk shared component at a time
- keep existing XML usage compatible

Exit gate: visual parity demonstrated for migrated components; IDs/themes/layouts preserved where required.

### Phase 4 — First feature pilot
Recommended pilot: choose the lowest-risk, well-understood feature after audit (Dashboard or a small read-only feature may be suitable; do not assume before audit).
Tasks:
- document legacy behavior
- create a real `:feature:<name>` Gradle module with its own namespace/build configuration
- establish its Presentation, Domain, and Data boundaries inside that module
- add data mapper/repository/use case only where useful
- connect old UI through a compatibility adapter
- test and compare
- keep old path available until proven

Exit gate: full parity, tests/build pass, no cross-feature internal dependency, rollback is documented.

### Phase 5 — Catalog and transaction features
Migrate one task at a time:
- Products
- Categories/sections
- Orders
- Invoice generation
- Inventory
- Suppliers

Order may be adjusted only if dependency analysis justifies it and the reason is logged.

Exit gate: each feature independently meets its migration checklist before the next begins.

### Phase 6 — Customer-facing operations
- Customers
- Coupons/discounts
- Reviews
- Chats/support
- Banners/content

Exit gate: contracts, privacy, permissions, realtime lifecycle, and regression tests verified per feature.

### Phase 7 — Reporting, settings, and admin access
- Reports/exports
- Settings
- Admin/roles/permissions/audit

Exit gate: permission model and sensitive data access reviewed; exports and settings behavior tested.

### Phase 8 — Module graph integration and remaining justified boundaries
This phase does not postpone feature modularization. Each feature migrated in Phases 4–7 is already a real Gradle module. Phase 8 closes remaining integration gaps:
- extract any remaining shared core module that has a proven cross-feature responsibility
- verify all migrated features are independent Gradle modules
- verify `:app` composes feature entry points without owning feature business logic
- remove accidental feature-to-feature internal dependencies and Gradle cycles
- document the final module dependency graph and build ownership

For every remaining extraction:
- create/configure one module
- move one bounded unit of code
- update references
- verify dependency graph has no cycle
- build/test
- commit before the next extraction

Exit gate: all in-scope migrated features are independent modules, app assembles, module tests pass, dependency graph is documented, and no duplicate legacy/new implementations remain unintentionally.

### Phase 9 — Hardening and release readiness
- performance and startup review
- lifecycle and memory leak review
- security and permission review
- accessibility review
- crash/error observability
- CI build/test/release checks
- backup and release procedure

Exit gate: release checklist complete; no unresolved critical/high risk; signed release process handled securely.

### Phase 10 — Legacy cleanup (last, optional)
- prove no callers remain
- verify feature parity and tests
- remove one obsolete class/resource at a time
- verify references and build
- record each removal

Exit gate: only demonstrably unused legacy artifacts removed. If a legacy component remains safe and cheap, keeping it is acceptable.

## 13. Definition of Done for each migration task

A task is not complete until:
- task scope and acceptance criteria are explicit
- all callers/dependencies have been checked
- implementation is complete without task-related stubs/TODOs
- tests cover relevant behavior
- build and relevant checks pass (or documented environment limitation approved)
- UI/data/API/database behavior parity is verified
- security/privacy/lifecycle concerns are reviewed
- docs and work log are updated
- diff is scoped and reviewed
- commit SHA is recorded
- working tree is clean

## 14. Rollback strategy

- Use task branches and small commits.
- Prefer additive interfaces/adapters before replacing old paths.
- Keep old implementation until the replacement passes parity checks.
- For app code, revert the isolated task commit if necessary.
- For database changes, use a new corrective forward migration; do not assume rollback SQL is safe.
- Never force-push or rewrite shared history.
- Record rollback instructions in the task log before high-risk changes.

## 15. Risks and controls

| Risk | Control |
|---|---|
| Legacy behavior is undocumented | characterization audit/tests first |
| Shared repository is a bottleneck | split contracts by feature gradually |
| Module sprawl / build overhead | Create only audited shared Core modules; keep each in-scope feature as its own module; add modules one at a time with build/test gates |
| Supabase schema drift | migration inventory and cross-client impact review |
| Realtime leaks/duplicate listeners | lifecycle ownership and cancellation tests |
| UI regression | XML/resource inventory and visual/manual parity |
| AI context loss | committed work log and explicit handoff prompt |
| False completion claims | evidence-based Definition of Done |
| Secret exposure | secret scanning/redaction and no privileged client keys |
| Parallel changes conflict | one active task per branch/agent unless isolated and coordinated |

## 16. Final operating rule

**One task → complete implementation → verify → review diff → update work log → commit → clean checkpoint → next task.**

No task is skipped. No incomplete task is hidden. No next task begins while the current task is unfinished.
