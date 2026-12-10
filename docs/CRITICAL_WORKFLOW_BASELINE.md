# Critical Workflow Behavior Baseline — P1.1

**Status:** Critical workflows identified from source. Runtime observations remain NOT RUN.  
**Purpose:** Define externally observable legacy behavior and the highest-value characterization targets before tests or modular extraction.

## Evidence labels

- **STATIC:** directly observed in tracked source; this is not a runtime pass.
- **UNKNOWN:** depends on deployed Supabase schema/RLS, external functions, test data, or device behavior and must be verified.
- **RISK:** behavior whose regression could affect permissions, money, inventory, orders, or customer data.

## 1. Priority matrix

| Priority | Workflow | Why it is critical | Primary source |
|---|---|---|---|
| P0 | Authentication, role resolution, session expiry | Controls access to all privileged data/actions. | `LoginActivity.kt`, `AdminRepository.kt`, `SupabaseClient.kt`, `Models.kt` |
| P0 | Order status/refund/delete/dispatch/fulfillment | Money, customer commitments, and irreversible operations. | `OrdersFragment.kt`, `AdminRepository.kt` |
| P0 | Product create/edit/delete and stock changes | Catalog integrity, inventory accuracy, and sales availability. | `ProductsFragment.kt`, `ProductFormBottomSheet.kt`, `AdminRepository.kt` |
| P0 | Role-based section/action access | Prevents staff from reaching unauthorized operations. | `AdminViewModel.kt`, `ManagementFragments.kt` |
| P1 | Shared refresh/cache/Realtime lifecycle | Stale data, duplicate refresh, and listener leaks affect multiple features. | `AdminViewModel.kt`, `SupabaseClient.kt` |
| P1 | Settings/toggle load and save | Global store/payment/delivery behavior can be changed. | `ManagementFragments.kt`, `AdminRepository.kt` |
| P1 | Supplier fulfillment and sync | External supplier catalog, pricing, and order handoff. | `SupplierDashboardFragment.kt`, `AdminRepository.kt`, Edge Functions |
| P1 | Invoice/catalog export | Customer-facing totals and file sharing. | `InvoiceRenderer.kt`, `AdminUtils.kt` |
| P2 | Categories, banners, coupons, bundles, reviews, chat | Important operations but can be characterized after P0 flows. | `ManagementFragments.kt`, `AdminRepository.kt` |

## 2. Workflow contracts observed statically

### WF-AUTH — Sign-in, role resolution, and session

**Source:** `AdminRepository.verifySessionOrLogin`, `SupabaseClient.signIn/signOut`, `AdminRole.from`, Splash/Login/Main activities.

Observed sequence:
1. Optional email/password sign-in is sent to Supabase Auth.
2. The current user ID is required.
3. The app checks the `users` row; role `admin` is mapped to `AdminRole.ADMIN`.
4. Otherwise it checks the `staff` row.
5. Inactive staff are signed out and rejected.
6. Active staff role is mapped through `AdminRole.from`; unknown role strings currently fall back to MANAGER.
7. If neither accepted admin nor staff row exists, the app signs out and rejects the account.
8. MainActivity receives admin name/role and initializes the shared ViewModel.

Characterization cases:
- Admin succeeds; active staff succeeds with mapped role.
- Inactive staff is signed out and rejected.
- Authenticated account with neither accepted row is signed out and rejected.
- Unknown staff role falls back to MANAGER (record as current behavior; security/product owner must decide if this is intended before changing).
- Empty/malformed session and expired token do not expose MainActivity.
- Sign-out clears session and protected screens are inaccessible.

**RISK:** Role fallback and server-side authorization need explicit review. UI gating is not a substitute for RLS/RPC authorization. Live policy state is UNKNOWN.

### WF-NAV — Main navigation and role-aware section access

**Source:** `MainActivity.onCreate`, `AdminViewModel.isSectionAllowed`, `ManagementFragments.kt`.

Observed behavior:
- MainActivity maps five menu IDs to Dashboard, Orders, Products, Sections and Settings Fragments.
- Navigation clears the current Fragment back stack and replaces `fragmentContainer`.
- Role access map in ViewModel:
  - ADMIN: all section keys.
  - MANAGER: all except activity, settings, staff.
  - ORDER_MANAGER: orders, refunds, users, reviews, chats.
  - PRODUCT_MANAGER: dropship, ownproducts, products, bundles, categories, banners, coupons.

Characterization cases:
- Verify each role against every section key and every privileged action, not only visible menu items.
- Verify direct navigation/back behavior and repeated tab switching.
- Verify server-side rejection for disallowed actions using non-privileged staging accounts.

**UNKNOWN:** Exact key-to-screen/action mapping and backend RLS policy coverage must be verified. Do not alter role behavior based on assumptions.

### WF-DASH — Dashboard load, refresh, and Realtime

**Source:** `AdminViewModel.refreshAll/refreshTable/onCleared`, `DashboardFragment.kt`, `SupabaseClient.connectRealtime/disconnectRealtime`.

Observed behavior:
- Initial dashboard data priority is orders, products, categories.
- Remaining datasets are refreshed with a maximum of three requests concurrently.
- Refresh maps table names to repository fetch methods and StateFlows.
- Realtime table events are used to trigger table refresh; the client disconnects when the ViewModel is cleared.
- Chats refresh can trigger auto-welcome for unread threads that have not received a welcome message.

Characterization cases:
- Cold start with cache and without cache.
- Partial request failure while other datasets succeed.
- Repeated refresh while `isRefreshing` is true.
- Realtime event updates only the mapped dataset and does not duplicate listeners.
- Fragment/activity recreation and ViewModel clearing disconnect the socket.
- Chat auto-welcome does not duplicate messages after repeated refresh.

**RISK:** A shared refresh path affects all features. Event mapping, reconnect behavior, and actual publication/RLS are UNKNOWN until staging execution.

### WF-PROD — Product catalog, edit, stock, and image

**Source:** `ProductsFragment.kt`, `ProductFormBottomSheet.kt`, `AdminRepository.saveProduct/deleteProduct/adjustSimpleStock/adjustVariantStock/uploadImageToSupabaseStorage`.

Observed behavior:
- Products list uses shared ViewModel state and filtered product flow.
- Product filters include ALL, OUT_OF_STOCK and OWN; OWN means no supplier ID or supplier ID equals `own`.
- Product search normalizes text and uses smart tokens across title/brand/description/category/price.
- Simple stock adjustment clamps the result at zero.
- Variant stock uses a per-variant stock map.
- Delete UI warns that the product and its reviews are deleted and requires confirmation.
- Image upload is routed through the configured upload function/storage path.

Characterization cases:
- Search/filter combinations and reset behavior.
- Create/edit preserves all untouched fields and serialization names.
- Invalid input does not create malformed records.
- Stock lower bound remains zero; variant stock updates only the selected variant.
- Delete confirmation cancel has no effect; confirm affects only the selected disposable test product.
- Image upload success, invalid type/size failure, image display and export.
- Product list remains consistent after refresh/restart.

**RISK:** Product deletion has review side effects; stock/pricing and image contracts must not change casually.

### WF-ORDER — Order lifecycle and supplier fulfillment

**Source:** `OrdersFragment.kt`, `AdminRepository.updateOrderStatus/handleRefund/deleteFullOrder/saveOrderNote/saveSupplierFulfillment/dispatchCourier`.

Observed behavior:
- Orders list supports search, status chips, sort, payment/date filters, selection and bulk status action.
- Status updates use `admin_update_order_status`.
- Refund uses `admin_handle_order_refund`.
- Delete uses `admin_delete_order`.
- Notes use `admin_save_order_note`.
- Supplier fulfillment read/save uses `admin_get_supplier_fulfillment` and `admin_save_supplier_fulfillment`.
- Courier dispatch uses `admin_dispatch_order`.
- Successful operations log activity where implemented and refresh selected datasets through ViewModel task handling.

Characterization cases:
- Every status transition allowed by the actual backend; invalid transitions rejected.
- Refund lifecycle and amount/state parity on a disposable test order.
- Delete confirmation and backend effect on related records.
- Note persistence.
- Bulk selection exactly matches selected visible orders.
- Supplier fulfillment round-trip.
- Dispatch only against a staging courier/test order.
- Search/filter/sort do not mutate source data.

**RISK:** Financial and fulfillment actions must never be characterized on production records. Backend transition rules are UNKNOWN until staging schema/RPC inspection.

### WF-SET — Settings and feature toggles

**Source:** `AdminRepository.fetchSettings/saveSettings/saveToggles`, `ManagementFragments.kt`, `SettingsControlCenter.kt`.

Observed behavior:
- Settings are loaded via `admin_get_settings`.
- Rows named `global_config` and `feature_toggles` are decoded into their respective serializable models.
- Save operations use `admin_save_settings`.
- The settings and toggles flows are shared with dashboard/control-center surfaces.

Characterization cases:
- Empty/missing settings rows use model defaults.
- Known settings fields round-trip through JSON without loss.
- Save then reload preserves values.
- Unknown/extra JSON fields follow configured serialization behavior.
- Role-restricted users cannot perform protected settings operations.

**RISK:** Incorrect serialization can silently reset global store settings. Capture JSON fixtures without secrets.

### WF-SUP — Supplier sync and fulfillment

**Source:** `SupplierDashboardFragment.kt`, `AdminRepository.triggerResellhatSync/backfillResellhatImageBatch`, tracked Edge Functions.

Observed behavior:
- Supplier dashboard reads sync runs/events and can invoke sync/backfill functions.
- Edge Function source contains authorization checks and supplier-specific integration assumptions.
- Supplier fulfillment is also used from Orders.

Characterization cases:
- Read sync history and selected run events.
- Permission-denied response for unauthorized user.
- Trigger sync/backfill only in a staging supplier environment.
- Verify idempotency, cursor progression, retry and partial failure behavior before changing implementation.

**UNKNOWN:** Live deployment, supplier API state and external credentials are not verified. No production sync should be triggered for testing.

### WF-EXPORT — Invoice and catalog export

**Source:** `InvoiceRenderer.kt`, `AdminUtils.kt`, FileProvider manifest configuration.

Characterization cases:
- Invoice line items, quantities, discounts/charges and grand total match source order.
- Long product/customer text does not clip or overlap.
- Invoice image is readable at target share size.
- FileProvider URI resolves and share sheet opens.
- Catalog export handles empty list, large list, missing image and long names.

**RISK:** Export content can expose customer data; use synthetic records and sanitized evidence.

## 3. Cross-cutting invariants

1. Authorization must be enforced by backend policy/RPC, not only by hiding UI actions.
2. No write action may be silently duplicated by refresh/retry/realtime behavior.
3. A failed network operation must surface a recoverable error and not falsely update local state.
4. Cache data must not bypass session/role checks after sign-out or account switch.
5. Every UI screen keeps its existing XML IDs, theme, navigation and visible behavior during migration unless explicitly approved.
6. Serialization keys and backend RPC/function names/parameters remain compatible.
7. Destructive order/product/customer/staff actions require isolated synthetic staging records.
8. Realtime subscriptions must be lifecycle-bound and not multiply after navigation/recreation.

## 4. Characterization implementation order

1. Pure model/role mapping and settings serialization tests.
2. Repository request/payload tests using a fake transport or injected interface.
3. Product search/filter/stock boundary tests.
4. Order status/refund/fulfillment request mapping tests.
5. Realtime table mapping and cancellation tests.
6. Invoice calculation/rendering tests with Android-compatible test strategy.
7. UI navigation and role access smoke tests on device/emulator.

Before adding tests, introduce only the minimum seams needed to test existing behavior. Do not refactor business logic as part of test setup. Preserve current production wiring and API contracts.

## 5. Unknowns that must remain explicit

- Live Supabase schema, full RLS policies, Storage policy, and deployed RPC/Edge Function definitions are not available in the repository snapshot.
- `audit-product-categories` is called from Android but no source folder is tracked.
- No current unit/instrumentation test source or test dependencies were found in the baseline.
- No local build, emulator or device execution has been performed in this environment.
- Actual biometric hardware behavior, Android backup behavior, and FileProvider share behavior require device validation.

## 6. P1.1 exit criteria

- [x] Critical workflows prioritized by business/security risk.
- [x] Existing source-observed behavior documented with file/symbol references.
- [x] Characterization cases and cross-cutting invariants identified.
- [x] Unknown runtime/backend behavior explicitly labeled UNKNOWN.
- [x] No implementation behavior changed.

**P1.1 status:** DONE for workflow identification and static behavior baseline. It is not a runtime test report.
