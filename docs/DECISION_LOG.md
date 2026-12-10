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
- **Status:** Superseded by ADR-007
- **Decision:** The earlier package-first, optional-module direction is no longer the target architecture.
- **Reason:** The project requires clear feature isolation at the actual Gradle build boundary, not only package naming.
- **Consequences:** Follow ADR-007. Do not create all modules at once; migrate one feature module at a time after audit and verification.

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

### ADR-007 — Feature-First Modular Architecture
- **Status:** Accepted
- **Date:** 2026-12-10
- **Context:** Package-only feature separation does not provide the desired independent ownership and build boundaries. The app should allow different developers/AI agents to work on separate business features without reaching into one another's internals.
- **Decision:** Adopt Feature-First Modular Architecture. Every in-scope business feature must be represented by its own Gradle module (for example, `:feature:products`, `:feature:orders`, `:feature:inventory`). Each feature module owns its Presentation, Domain, and Data layers. Shared infrastructure belongs in small `:core:*` modules; shared visual components belong in `:design-system`; `:app` is the composition root. Feature modules must not depend on another feature's internal implementation.
- **Alternatives considered:** (1) feature packages inside the single `:app` module; (2) one large shared data/domain module; (3) a separate Gradle module per feature with explicit shared core contracts.
- **Reason:** True Gradle boundaries improve ownership, dependency visibility, test isolation, and parallel work. The feature-first structure keeps each business capability cohesive.
- **Consequences:** Package-only separation is not the final architecture. After Phase 0 audit and regression-safety gates, create shared foundations and migrate one feature module at a time. Preserve existing UI, behavior, IDs, navigation, and Supabase contracts. Do not mass-move code or invent modules for capabilities not confirmed by audit. Select pilot and module graph from actual dependencies.
- **Migration/rollback notes:** Keep legacy paths until the new module passes behavior parity, tests, build, and integration checks. Each module extraction has a separate commit and rollback point.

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
