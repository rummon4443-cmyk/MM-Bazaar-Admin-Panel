# Decision Log

This log records durable project decisions so future AI agents do not reopen settled questions or silently change direction.

## Approved decisions

### ADR-001 — Preserve the existing application and migrate gradually
- **Status:** Accepted
- **Decision:** Do not rewrite the app from scratch. Preserve current behavior and migrate bounded capabilities incrementally.
- **Reason:** The project is valuable existing work; a rewrite increases regression and delivery risk.
- **Consequences:** Baseline audit and characterization are mandatory. Legacy code remains until parity is proven.

### ADR-002 — Target Feature-Based Clean Architecture
- **Status:** Accepted
- **Decision:** Organize by business feature, with presentation/domain/data boundaries.
- **Reason:** Clear ownership and testable business rules reduce cross-feature coupling.
- **Consequences:** Domain defines repository contracts; data implements them; presentation does not call Supabase directly.

### ADR-003 — Gradual Gradle multi-module extraction
- **Status:** Accepted as target direction; extraction timing conditional
- **Decision:** Start with package-level boundaries in the existing app, then extract stable boundaries into Gradle modules.
- **Reason:** Creating many modules before understanding the code adds build complexity without guaranteed benefit.
- **Consequences:** Do not create all planned modules at once. Extract one module at a time with build/test gates.

### ADR-004 — Existing Android UI technology is preserved during architecture migration
- **Status:** Accepted
- **Decision:** Keep the current Android Views/XML/ViewBinding UI unless a separate product/UI task approves a change.
- **Reason:** Architecture migration must not become an unrequested redesign or UI framework migration.
- **Consequences:** Existing IDs, layouts, themes, and navigation are compatibility constraints.

### ADR-005 — Supabase contracts are protected
- **Status:** Accepted
- **Decision:** No silent changes to schema, RLS, Storage, Edge Functions, RPCs, or applied migrations.
- **Reason:** Admin app shares backend contracts with other project surfaces.
- **Consequences:** Backend changes require impact analysis and explicit authorization for production/destructive operations.

### ADR-006 — Work log is the execution source of truth
- **Status:** Accepted
- **Decision:** Every agent updates `WORK_LOG.md` and `AI_HANDOFF.md` before handoff.
- **Reason:** Chat limits and model changes must not lose task state.
- **Consequences:** No undocumented progress claims; every completed task has evidence and commit SHA.

## Open decisions (do not guess)

These must be resolved by repository audit or by the user only if they materially affect product behavior:
- Dependency Injection framework or manual DI strategy. Inspect current usage and compare maintenance cost before choosing.
- Whether Navigation Component is already used or whether current fragment/navigation implementation should be preserved with a lightweight contract.
- Which feature is the safest pilot migration. Choose based on actual coupling and testability after Phase 0.
- Whether any proposed capabilities (e.g., stock transfer, role editor, chat tickets) are actually required by the current business scope.
- Test environment and safe Supabase staging project availability.
- CI policy and whether required branch protection can be enabled with available repository permissions.

## Decision record template

### ADR-NNN — Title
- **Status:** Proposed / Accepted / Superseded / Rejected
- **Date:**
- **Context:**
- **Decision:**
- **Alternatives considered:**
- **Reason:**
- **Consequences:**
- **Migration/rollback notes:**
