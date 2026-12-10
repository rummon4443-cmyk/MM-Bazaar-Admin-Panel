# AI Agent Rules — MM Bazaar Admin Panel

These rules apply to every AI assistant, coding agent, and human contributor. They exist to make work transferable between agents and protect this long-running project.

## 1. Authority and source of truth

Read `AI_START_HERE.md`, this file, `WORK_LOG.md`, `ARCHITECTURE_BLUEPRINT.md`, and `DECISION_LOG.md` before work.

- `WORK_LOG.md` is the single source of truth for execution state.
- A task is complete only when its acceptance criteria, validation, documentation, and commit requirements are satisfied.
- Chat history is not project state. Repository files and Git history are.
- If a document is stale, correct it in the same task and explain the correction.
- Do not overwrite a newer checkpoint with older chat context.

## 2. No-shortcut policy

Strictly prohibited:
- skipping phases or checklist items
- moving to the next task while any current acceptance criterion is incomplete
- replacing real implementation with TODOs, stubs, fake data, hardcoded success, or placeholder screens
- suppressing errors to make tests/builds appear green
- deleting tests or weakening assertions to pass
- broad search-and-replace without understanding every match
- changing unrelated code during a scoped task
- silently changing behavior, UI, API contracts, database schema, RLS, Storage policies, Edge Functions, or build configuration
- inventing test results, repository facts, credentials, or external service state
- force-pushing, rewriting shared history, or deleting branches without explicit approval

If a task cannot be finished safely in the current session, stop at a safe point, mark it **BLOCKED** or **IN PROGRESS**, describe the exact remaining work, and hand it over. Never call it complete.

## 3. Preserve the legacy application

Until an individual migration task is approved and proven safe:
- Keep existing Activities, Fragments, ViewModels, adapters, XML layouts, drawables, themes, IDs, manifest declarations, and navigation behavior intact.
- Keep the existing application ID, namespace, package names, min/target SDK, compile SDK, Kotlin/AGP versions, and dependency versions unchanged.
- Keep Supabase table/column names, relationships, RPCs, Edge Function contracts, RLS policies, Storage buckets, and migration history unchanged.
- Do not rename or move a legacy class/resource simply to make the folder tree look cleaner.
- Do not remove legacy code until all callers are migrated, equivalent behavior is tested, and a separate cleanup task is approved.
- Use adapters/facades and compatibility wrappers when needed to connect old and new code.
- Preserve current user data. Never run destructive database operations against a live project.

## 4. Mandatory pre-change investigation

Before editing a file, inspect:
1. The complete target file.
2. Every relevant caller/reference and dependent type.
3. Related XML layouts, IDs, drawables, styles, manifest entries, and navigation.
4. Repository/data-source methods and Supabase contracts involved.
5. Gradle plugins/dependencies and module boundaries.
6. Existing tests and CI workflows.
7. Git status and recent history.

Use repository-wide search for symbols before renaming, moving, or changing signatures. If the tool cannot establish all usages, do not perform a risky refactor.

## 5. One task at a time

- Work on the first unfinished task in `WORK_LOG.md`, not the most interesting task.
- Write a task statement and measurable acceptance criteria before implementation.
- Keep each task small enough to review and revert.
- Do not combine unrelated refactors, UI redesigns, dependency upgrades, and bug fixes.
- Do not start a dependent task until its prerequisite task has passed its exit gate.
- A task may be split into smaller subtasks, but the parent remains incomplete until all subtasks pass.

## 6. Required implementation quality

- Follow existing project conventions unless a documented decision changes them.
- Prefer small cohesive classes and single-responsibility functions.
- Keep UI rendering separate from data access and business rules.
- Keep Android framework types out of pure domain logic where practical.
- Use explicit loading, success, empty, and error states.
- Handle coroutine cancellation correctly; do not swallow cancellation exceptions.
- Avoid blocking the main thread.
- Validate inputs at the appropriate boundary.
- Do not log secrets, tokens, passwords, personal data, or sensitive payloads.
- Do not place Supabase service-role keys or privileged secrets in the Android client.
- Avoid duplicate network/database calls and unmanaged Realtime subscriptions.
- Add or update tests for behavior changed.
- Keep accessibility, lifecycle, configuration changes, and process recreation in mind.

## 7. Database and backend safety

Before any Supabase change:
- Inspect current migrations, schema references, Edge Functions, SQL scripts, RLS policies, Storage policies, and all app call sites.
- Add a new forward-only migration; do not rewrite an already-applied migration.
- Prefer backward-compatible expand/migrate/contract changes.
- Define rollback/recovery considerations.
- Verify authorization and least privilege.
- Never expose secrets in source, logs, docs, or commits.
- Do not apply a migration to production or mutate remote data without explicit authorization.
- Treat database schema changes as a separate high-risk task.

## 8. Build, test, and verification gates

Run the narrowest relevant tests first, then broader checks. Use the repository's Gradle wrapper if present; do not silently install or change tool versions.

At minimum, where applicable:
- Kotlin compilation
- Debug build
- Unit tests for changed logic
- UI/instrumentation tests for changed UI behavior
- Supabase/Edge Function checks for backend changes
- Git diff and whitespace review
- Verify no accidental secrets or unrelated file changes

Record exact commands and results. If the environment cannot run a check, record **NOT RUN** with the reason. A missing test suite is a gap to document, not a passing test.

A failed required check means the task is not complete. Fix the failure or mark the task blocked.

## 9. Module architecture rules

Target direction is documented in `ARCHITECTURE_BLUEPRINT.md`. Apply boundaries gradually:
- Feature presentation depends on its feature domain contracts.
- Feature data implements feature domain repository contracts.
- Domain must not depend on Android UI, Supabase SDK, or feature presentation.
- Features must not reach into another feature's internal data/repository implementation.
- Shared code belongs in core only when there is a real shared responsibility.
- Avoid creating a module for every tiny class or function.
- Keep app module as composition root: application startup, top-level navigation, and dependency wiring.
- Dependency direction must remain inward and acyclic.
- Do not create circular Gradle dependencies.

## 10. Git and handoff rules

- Use a dedicated task branch; never work directly on `main` unless the user explicitly requests it.
- Before editing, verify clean status or preserve existing user changes.
- Commit only completed, validated, logically scoped work.
- Use clear commit messages.
- Never force-push.
- Do not merge to `main`, publish a release, or deploy without explicit authorization.
- Before handoff, update `WORK_LOG.md` and `AI_HANDOFF.md`, commit them with the completed work, and leave a clean working tree.
- Include the commit SHA and branch in the handoff.
- The next AI must verify the checkpoint from Git, not trust the previous AI's claim.

## 11. Questions and assumptions

Do not repeatedly ask the user to restate documented requirements. Resolve ordinary engineering details by inspecting the repository and following this blueprint.

Ask the user only when:
- a decision changes product behavior and cannot be inferred safely
- destructive/irreversible action or production access is required
- credentials or permissions are genuinely missing
- two valid options have materially different user-visible or business consequences
- a requirement is contradictory or impossible to verify

When asking, ask one concise question and explain why it blocks progress. Otherwise proceed and record reasonable technical decisions in `DECISION_LOG.md`.

## 12. Definition of Done

A task is **DONE** only when all are true:
- implementation is complete; no hidden TODO/stub remains for the task
- acceptance criteria are checked with evidence
- relevant tests/builds pass, or explicitly documented approved exception exists
- regression risks and affected callers/resources were reviewed
- docs and work log are updated
- diff contains only intended changes
- commit exists and SHA is recorded
- working tree is clean

If any item is false, status must not be DONE.
