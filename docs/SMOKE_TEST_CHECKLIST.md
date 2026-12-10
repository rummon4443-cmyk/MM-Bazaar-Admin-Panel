# Baseline Smoke-Test Checklist — P0.2

**Purpose:** Capture the current legacy app's observable behavior before architecture or UI migration. This is a test plan, not a claim that tests have been executed.

**Source baseline:** `docs/REPOSITORY_BASELINE.md`  
**Current implementation:** one Android Gradle module, XML/ViewBinding, Fragments/Activities, shared `AdminViewModel` / `AdminRepository`, custom Supabase client.  
**Execution status:** NOT RUN. No Android device/emulator or authorized staging backend was available during checklist creation.

## 1. Execution rules

1. Run only on a dedicated test build and authorized staging/test Supabase project. Do not use production data for destructive tests.
2. Before execution, record app version, Git commit SHA, device/emulator model, Android API level, screen size, backend environment identifier (never credentials), test account role, and date.
3. Use synthetic test records. Record IDs only if they are non-sensitive test IDs. Never attach access tokens, refresh tokens, passwords, service-role keys, customer personal data, or screenshots containing them.
4. For every case record PASS / FAIL / BLOCKED / NOT RUN, actual result, evidence reference, and defect ID. A case is not PASS merely because its screen opened.
5. First execution establishes the legacy behavior baseline. If actual behavior differs from the expected observation below, record the observed behavior; do not silently change the app to match this document.
6. Destructive actions (delete, refund, dispatch, block user, changing live settings) require isolated test data and explicit authorization.
7. Capture screenshots for visual checks at consistent device/API/resolution and note system bar/inset state. Do not use screenshots as a substitute for functional verification.

## 2. Environment and account prerequisites

- [ ] Debug APK built from the exact task-branch commit.
- [ ] App installed on at least one supported API level (minSdk 24); record API and device.
- [ ] Authorized staging Supabase project configured; no production credentials in local files or commits.
- [ ] Test admin account available.
- [ ] Test staff account available, including active/inactive role cases if supported by staging data.
- [ ] Test user without admin/staff privileges available.
- [ ] Synthetic products, categories, supplier, orders, and management records prepared.
- [ ] Image upload bucket/function available in staging.
- [ ] Realtime publication and test event path available if that feature is being validated.
- [ ] Backup/restore and biometric tests run only on suitable test devices/accounts.

If a prerequisite is unavailable, mark only affected cases BLOCKED; continue independent cases.

## 3. Test result record

Copy per case:

| Field | Value |
|---|---|
| Case ID | |
| Build commit / version | |
| Device / Android API | |
| Account role | |
| Backend environment | |
| Status | NOT RUN |
| Actual result | |
| Evidence reference | |
| Defect ID / notes | |

## 4. Critical-flow cases

### A. Launch, authentication, and session

| ID | Scenario | Steps | Expected observation / acceptance |
|---|---|---|---|
| AUTH-01 | Fresh launch | Install/clear app data on test device; launch app. | Splash screen appears and routes to login when no valid session exists. Record crashes, blank screens, or unexpected route. |
| AUTH-02 | Valid admin login | Sign in with authorized staging admin credentials. | Auth succeeds, admin authorization is accepted, and MainActivity opens. |
| AUTH-03 | Valid active staff login | Sign in with an authorized active staff account. | Staff authorization follows the existing role rules and permitted main screen opens. Record actual permissions. |
| AUTH-04 | Unauthorized account | Attempt sign-in with an authenticated account lacking an allowed admin/staff role. | Account is not granted admin access; no privileged screen/data is exposed. |
| AUTH-05 | Invalid credentials | Submit invalid staging credentials. | Login fails safely, a comprehensible error appears, and the app remains usable. |
| AUTH-06 | Biometric flow | Enroll biometrics on test device, configure app flow, and invoke biometric login. Also test cancel/failure. | Success/failure/cancel follows existing app behavior without bypassing session/role authorization. |
| AUTH-07 | Session persistence | Sign in, force-stop/relaunch, then inspect session restoration. | Valid session is handled consistently; expired/invalid session returns to authentication without exposing protected content. |
| AUTH-08 | Sign-out | Sign out using the existing UI, then relaunch. | Session is cleared according to existing behavior and protected screens are not accessible. |

### B. Main navigation and dashboard

| ID | Scenario | Steps | Expected observation / acceptance |
|---|---|---|---|
| NAV-01 | Initial destination | Sign in and observe first main destination. | Dashboard is selected on MainActivity creation. |
| NAV-02 | Five bottom destinations | Select Dashboard, Orders, Products, Sections, Settings in sequence. | Correct destination appears for each existing nav item; no crash, stale overlay, or wrong selected state. |
| NAV-03 | Repeated navigation | Switch between tabs repeatedly and return to each. | No duplicate fragment, broken back stack, stale screen, or lost state beyond documented current behavior. |
| DASH-01 | Dashboard load | Open Dashboard with staging data. | Summary cards, charts, alerts, recent activity and available dashboard sections render without crash. Record empty/loading/error states. |
| DASH-02 | Dashboard refresh / Realtime | Trigger a safe staging data change and refresh/reopen dashboard. | Displayed values update according to current refresh/realtime implementation; no duplicate updates or crash. |
| DASH-03 | Reports and expenses | Open report/export and expense actions using synthetic data. | Existing supported action completes or reports a clear error; exported content is readable and correct. |

### C. Products and catalog

| ID | Scenario | Steps | Expected observation / acceptance |
|---|---|---|---|
| PROD-01 | Product list | Open Products with seeded products. | List renders correct records and empty/loading/error states are usable. |
| PROD-02 | Search and filters | Search by known synthetic product and apply available filters. | Results match query/filter and clearing restores the expected list. |
| PROD-03 | Create product | Open form, enter valid synthetic product/category/supplier/price/stock data, save. | Product is persisted once and appears in list with expected values. |
| PROD-04 | Validation | Submit incomplete or invalid product form data. | Invalid data is rejected or clearly validated; no malformed record is created. |
| PROD-05 | Edit product | Change a synthetic product field and save. | Existing record updates; unrelated fields remain unchanged. |
| PROD-06 | Stock adjustment | Adjust stock on a synthetic product. | Stock change is reflected correctly and remains consistent after reload. |
| PROD-07 | Delete product | Delete a disposable synthetic product only. | Delete follows confirmation/authorization behavior and the record disappears as expected. |
| PROD-08 | Image upload/view | Upload an allowed test image, open image viewer, and test an invalid/oversized type if safe. | Upload success/error follows backend constraints; image displays correctly; no broken URL or crash. |
| PROD-09 | Category review/audit | Run only if the relevant staging RPC/function is confirmed available. | Result or unavailable-function error is captured. Specifically verify `audit-product-categories` deployment before interpreting failure. |
| PROD-10 | Catalog export | Export/share catalog image using synthetic records. | File is created and Android share/FileProvider flow opens correctly. |

### D. Orders and fulfillment

| ID | Scenario | Steps | Expected observation / acceptance |
|---|---|---|---|
| ORD-01 | Order list | Open Orders with seeded staging orders. | Orders load with correct visible summary/status values. |
| ORD-02 | Search/filter/sort | Search, apply status/payment/date filters and sort options. | Results reflect selected criteria; clearing restores expected list. |
| ORD-03 | Order detail | Open a synthetic order. | Customer/order/item/amount/status details display consistently with staging record. |
| ORD-04 | Order note | Add/edit a note on a disposable test order. | Note is saved and remains after reload, subject to current permissions. |
| ORD-05 | Status update | Update a test order through an allowed status transition. | RPC/action succeeds or returns clear error; resulting status matches backend. |
| ORD-06 | Bulk actions | Select multiple disposable test orders and perform a reversible/approved bulk action. | Selection and action target exactly the chosen orders; no unrelated order changes. |
| ORD-07 | Cancellation/refund | Use a dedicated refundable test order and explicit authorization. | Refund/cancel result and resulting state are verified against backend; never test against a real customer order. |
| ORD-08 | Supplier fulfillment | Read/save fulfillment data on a staging order with supplier linkage. | Data persists and role/permission checks are enforced. |
| ORD-09 | Dispatch/courier | Use a test order and staging courier integration only. | Dispatch outcome is visible and no real shipment is created. |

### E. Sections and management

| ID | Scenario | Steps | Expected observation / acceptance |
|---|---|---|---|
| MGMT-01 | Section hub | Open Sections and select each available management tile. | Correct management list/form opens for each supported section. |
| MGMT-02 | Categories | Create/edit a synthetic category if supported. | Changes persist and product category selection reflects them. |
| MGMT-03 | Suppliers | Open supplier list/dashboard and inspect a synthetic supplier. | Supplier data and related actions load with correct permission handling. |
| MGMT-04 | Banners/coupons/bundles | Exercise read and safe create/edit flows with synthetic records. | Saved values and active/inactive states persist as intended. |
| MGMT-05 | Customers/staff | Inspect test records; change block/role state only with isolated test accounts and authorization. | Restricted actions require appropriate permissions and resulting state is correct. |
| MGMT-06 | Reviews/chat | Open seeded reviews and chat threads. | Lists/details load; messaging/review actions are scoped to test records. |

### F. Settings, supplier sync, and exports

| ID | Scenario | Steps | Expected observation / acceptance |
|---|---|---|---|
| SET-01 | Settings load | Open Settings and control-center sections. | Existing store/payment/delivery/policy values load without accidental overwrite. |
| SET-02 | Settings save | Change a reversible test setting and save, then reload. | Saved setting persists and is reflected in UI. |
| SET-03 | Toggle controls | Toggle a reversible staging feature setting. | Toggle state matches persisted backend state after reload. |
| SUP-01 | Supplier dashboard | Open supplier dashboard and inspect sync runs/events. | Available history loads; empty/error states are understandable. |
| SUP-02 | Sync/backfill | Trigger only against a staging supplier/API and only with explicit authorization. | Result/error is recorded; no production supplier catalog or images are mutated. |
| EXP-01 | Invoice render/share | Open a synthetic order invoice and share/export it. | Invoice image is readable, values match test order, and FileProvider/share flow works. |

### G. Lifecycle, resilience, and security observations

| ID | Scenario | Steps | Expected observation / acceptance |
|---|---|---|---|
| LIFE-01 | Rotation/configuration | Rotate device or resize window on supported test device. | No crash or duplicate transaction; current state behavior is recorded. |
| LIFE-02 | Background/foreground | Background app during list/detail, then resume. | No stale session exposure, crash, or duplicate Realtime listener. |
| LIFE-03 | Network loss | Disable network during read and safe write attempt, then restore. | Loading/error/retry behavior is safe; no silent duplicate write after reconnect. |
| LIFE-04 | Repeated entry/exit | Enter/leave screens repeatedly and observe logs/network. | No accumulating listeners, repeated duplicate refresh, or crash. |
| SEC-01 | Role boundary | Repeat representative privileged operations with non-admin/unauthorized test account. | Backend authorization rejects prohibited operations; hiding a UI button alone is not sufficient proof. |
| SEC-02 | Backup/session review | Inspect backup configuration and token storage only in a controlled test environment. | Record actual backup exposure and remediation issue; do not extract or share token values. |
| SEC-03 | Error/log redaction | Trigger safe auth/network failures and inspect sanitized logs. | No password, token, service-role key, or personal data appears in logs/screenshots. |

## 5. Visual baseline capture

Capture these screens at a fixed device/API/resolution and store screenshots in an approved private test artifact location:

- Splash and Login (empty, validation error, normal state).
- Dashboard (populated and empty/loading state).
- Orders (list, filter, order detail).
- Products (list, form, image viewer).
- Sections hub and one representative management list/form per type.
- Settings/control center.
- Supplier dashboard.
- Invoice preview/share sheet.

For each screenshot record build commit, device/API, font scale, display size, system bars/insets, theme, and synthetic data state. Compare future UI migration against this baseline; do not infer pixel parity from screenshots taken on different configurations.

## 6. Characterization priorities

Before module extraction or UI rewrites, prioritize automated characterization of pure/business logic and repository boundaries:

1. Authentication role decision and session-expiry behavior.
2. Product create/update validation, pricing, stock and category mapping.
3. Order status/refund/dispatch request mapping and error handling.
4. Settings serialization/deserialization.
5. Realtime table-to-refresh mapping and lifecycle cancellation.
6. Invoice totals/formatting and export content.
7. Feature navigation selection and state restoration where practical.

Do not create brittle tests that merely mirror implementation details. Capture existing externally observable behavior, including known defects, and label defects rather than cementing them as desired behavior.

## 7. Exit criteria for P0.2

- [x] Critical flows from the static repository inventory are represented by stable test IDs.
- [x] Preconditions, safe test-data rules, expected observations, and evidence fields are documented.
- [x] Destructive/production-sensitive scenarios are explicitly guarded.
- [x] Visual baseline capture and characterization-test priorities are documented.
- [ ] Device/emulator and staging execution remain NOT RUN and are tracked as environment-dependent validation, not falsely marked PASS.

**P0.2 deliverable status:** Checklist authored from static source inventory. Manual execution has not been claimed. Follow-up execution is required before any runtime-changing migration affecting the relevant flow.
