# MM Bazaar Admin Panel - Mandatory Project Roadmap

These instructions are authoritative for every person and AI agent who changes this repository. Follow them for all implementation, refactoring, bug-fixing, and review work. If a task conflicts with these rules, these rules take priority unless the project owner explicitly changes them.

## 1. Design authority

- The definitive UI reference is `docs/design/primary-ui-reference.png`.
- The reference image is the design authority. The existing app UI is not a design constraint and may be rebuilt or replaced when necessary.
- Reproduce the reference as closely as technically possible: layout, hierarchy, dimensions, spacing, colors, typography, cards, icons, shapes, shadows, and navigation.
- Do not introduce personal redesign choices, visual shortcuts, or intentional deviations. Do not call a screen complete until it has been compared against the reference and visual differences have been corrected.
- Keep the Android implementation in Kotlin and XML. Do not migrate to Flutter, React Native, or another UI stack.

## 2. Independent and modular architecture

- Every page, screen, section, and interactive area identified in the reference must be implemented; do not limit the redesign to Dashboard or only the visible first screen.
- Keep Dashboard, Orders, Products, Sections, Settings, and every other identified feature independently maintainable and modular.
- Each feature/page owns its UI, state, and feature-specific presentation logic. Keep its implementation isolated so changing or fixing one feature does not unintentionally alter another.
- Avoid one giant Activity/Fragment, monolithic layout, shared mutable state across unrelated features, or cross-feature implementation files. Shared code is limited to genuinely reusable design components, theme, navigation contracts, and data interfaces.
- Put genuinely shared design elements (theme, typography, colors, reusable components, and navigation contracts) in shared/common code rather than duplicating them.
- Define clear interfaces between features. A feature must not reach into another feature's internal implementation; communicate through agreed navigation, repository, or interface contracts.
- Use Gradle feature modules where practical and introduce them incrementally without breaking the existing Kotlin/XML app. Do not perform a broad module migration merely for appearance; preserve buildability and existing behavior at every step.
- Keep UI code separate from data access and backend operations. Use the existing repository/ViewModel boundaries where appropriate.

## 3. Preserve working product behavior

- Preserve Supabase integration, authentication/authorization, database contracts, Edge Functions, API behavior, navigation destinations, and existing business features.
- A UI redesign is not permission to remove, stub, or silently change working functionality.
- If a behavior must change to implement the reference, explain the exact impact and obtain the project owner's approval before making a destructive or incompatible change.
- Do not expose secrets, keys, or credentials in source code or logs.

## 4. Required implementation sequence

1. Inspect the current source, resources, navigation, backend contracts, and existing behavior before editing.
2. Break down the reference image into a consistent design system: colors, typography, spacing, dimensions, shapes, elevation, icons, and reusable components.
3. Establish or refine shared theme/design components and feature boundaries.
4. Implement the screens feature by feature in Kotlin/XML, matching the reference.
5. Connect each screen to its existing ViewModel/repository/backend behavior without coupling feature internals.
6. Build and run available unit, integration, and UI checks. Verify navigation and backend-dependent flows.
7. Capture screen screenshots at the target device size/density, compare them with the reference, fix visual differences, and repeat before declaring completion.

## 5. Git and change discipline

- Work directly on the existing `main` branch only. Never create, switch to, push, or use another branch unless the project owner explicitly gives permission.
- Make focused, reviewable commits. Do not delete existing source, resources, tests, workflows, backend files, or assets without verifying they are genuinely unused and receiving explicit approval for destructive changes.
- Keep the primary reference image intact.
- Do not create extra planning, handoff, work-log, or architecture-document files. This `AGENTS.md` is the single authoritative project instruction and roadmap.
- Report what changed, what was tested, and any unverified limitations honestly. Never claim pixel-perfect matching or successful testing without evidence.

## 6. Owner approval and incremental delivery

- Never build, assemble, package, or publish an APK unless the project owner has explicitly granted permission for that specific build. This prohibition includes local builds and CI workflows that produce APK artifacts. A push, commit, merge, or routine code change is NOT APK-build permission. Do not trigger an APK workflow until the owner explicitly approves that build.
- Work in small, clearly bounded steps. Do not combine a large redesign, architecture migration, and backend refactor into one change. Complete and explain one bounded step before beginning the next.
- After each step, report exactly what was inspected or changed, what is complete, what remains, and what checks were or were not run. Explain in plain language so the owner can track progress.
- Do not proceed to the next substantial implementation step until the current step has been explained to the owner and the owner has had a chance to direct the work.

## Definition of done

A change is complete only when it follows the reference design, keeps features independently maintainable, preserves required existing behavior and backend contracts, builds successfully, and has been visually/functionally verified to the extent available.

## 7. Autonomous execution and minimal questions

- Do not repeatedly ask the project owner for confirmation, restate questions already answered, or pause for approval on ordinary implementation decisions.
- First inspect the repository, existing code, project instructions, design references, and available tooling. Use that evidence to make reasonable decisions and proceed with the requested task end to end.
- Ask a question only when a genuinely critical detail is missing and no safe, reasonable decision can be made from the repository or prior instructions. Ask one concise, specific question that unblocks the work; do not turn routine choices into a questionnaire.
- Do not ask permission for non-destructive, in-scope work that the owner has already requested. Continue through implementation and the available non-prohibited checks without waiting for repeated approval.
- Respect explicit approval boundaries already defined in this file. In particular, do not build/package/publish an APK or make destructive/incompatible changes without the required explicit approval. When blocked by one of these boundaries, continue all safe independent work and request approval only for that restricted action.
- If a detail is non-critical, choose the option most consistent with the existing architecture, design reference, conventions, and project goals. Record the assumption briefly in the completion report instead of interrupting the task.
- Before asking anything, check whether the answer is already present in the conversation, repository, documentation, configuration, or previous decisions. Never make the owner repeat known information.
- Deliver progress updates as concise status reports, not approval gates. Do not stop after describing a plan when the requested work can be performed.
