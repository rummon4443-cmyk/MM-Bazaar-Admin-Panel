# MM Bazaar Admin — Start Here (AI Entry Point)

> This is the single entry point for every new AI agent. Read this first. The repository documents are the project memory; chat history is not.

## The one message the user can send

Copy and send this message to any new AI:

> **এই GitHub repository-এর MM Bazaar Admin Android app-এর কাজ শুরু করো। প্রথমে root-এর `AI_START_HERE.md` এবং এর নির্দেশিত সব project document পড়ো। Git-এর live branch, latest commit ও working tree যাচাই করো। `docs/WORK_LOG.md` থেকে প্রথম অসম্পূর্ণ task নিজে খুঁজে বের করে তার কাজ শুরু করো। আমাকে আগের requirement আবার জিজ্ঞেস করবে না, কোনো task বাদ দেবে না, এবং বর্তমান task পুরোপুরি শেষ ও verify না করে পরের task-এ যাবে না। Project-এর existing app, UI, behavior, IDs, navigation ও Supabase contract অক্ষত রাখবে। কাজ, test result, blocker ও commit সত্যভাবে Work Log এবং AI Handoff-এ লিখবে।**

The AI must begin repository inspection and the first unfinished task immediately. It must not reply with only a plan or ask the user to repeat information already recorded.

## Read these files in this order

1. `AI_START_HERE.md` — this operating guide.
2. `docs/AI_AGENT_RULES.md` — safety and coding rules.
3. `docs/WORK_LOG.md` — **the only authority for current task and progress**.
4. `docs/ARCHITECTURE_BLUEPRINT.md` — target architecture and migration roadmap.
5. `docs/DECISION_LOG.md` — approved decisions and unresolved choices.
6. `docs/AI_HANDOFF.md` — latest session context.
7. Only then inspect the source, Gradle, resources, tests, workflows, and Supabase files relevant to the active task.

If documents conflict: safety rules win; the latest committed Work Log entry decides project status. Verify everything against live Git. Never trust an old chat or handoff snapshot over newer repository state.

## What this project is aiming for

Use **Feature-First Modular Architecture + Clean Architecture + MVVM + Repository Pattern**:

- Every business feature is its own Gradle module, such as `:feature:products`, `:feature:orders`, and `:feature:inventory`. A folder inside `:app` alone does not satisfy this rule.
- Each feature module owns its Presentation, Domain, and Data layers, including its UI, ViewModels, use cases, repository contracts, data sources, DTOs, mappers, and repository implementations.
- Core modules contain only genuinely shared infrastructure such as common types, networking, Supabase access, authentication, security, navigation contracts, and testing utilities.
- `:design-system` owns shared visual tokens and reusable UI components.
- `:app` is the composition root for startup, top-level navigation, dependency wiring, and assembling feature entry points.
- Feature modules must not depend on another feature's internal implementation. Cross-feature communication uses explicit public contracts or app-level coordination.
- Preserve existing Android Views/XML, ViewBinding, Fragments/Activities, IDs, themes, navigation, and Supabase contracts during migration.

The target is true Gradle modularization, not just package separation. However, do not create or migrate modules before Phase 0 audit and regression-safety gates. Then migrate one bounded feature/module at a time, verify parity, and keep rollback points. Do not create the entire module tree in one change. See the architecture blueprint for the dependency rules and sequence.

## The current task workflow

At the start of every session:

1. Inspect current branch, HEAD, status, recent commits, remotes and relevant GitHub state.
2. Read the documents above and compare them with live Git.
3. Select **only the first unfinished task** in the Work Log.
4. Inspect the full target files, callers, dependencies, resources, backend contracts and tests before editing.
5. Record task scope and measurable acceptance criteria in the Work Log.
6. Work on a dedicated task branch, not directly on `main`. Preserve uncommitted user work.
7. Implement only that task. Do not bundle unrelated cleanup, redesign, dependency upgrades or migrations.
8. Run relevant checks, inspect the complete diff, update Work Log and Handoff, then commit.
9. Start another task only after the current task meets every acceptance criterion and its completion gate.

If blocked, record the exact blocker, evidence, remaining work and status as BLOCKED or IN PROGRESS. Never mark incomplete work DONE.

## Non-negotiable safety rules

- No rewrite from scratch. Preserve existing app behavior and user data.
- Do not casually rename/move Activities, Fragments, ViewModels, adapters, XML resources/IDs, themes, manifest entries, package names or navigation.
- Do not change SDK, AGP/Kotlin, dependencies, Supabase schema, RLS, Storage, RPCs or Edge Function contracts without a scoped task and impact analysis.
- Never expose credentials, tokens, service-role keys or personal data.
- Never edit an already-applied Supabase migration; use reviewed forward-only migrations.
- Never run destructive production actions, merge, release, deploy, force-push or rewrite shared history without explicit authorization.
- Never claim a build/test passed unless it was actually run and its result observed. Record NOT RUN and the reason when the environment cannot run it.
- Do not ask the user to repeat documented requirements. Ask only when a real product, security, permission or irreversible decision blocks safe progress.

## Current checkpoint at blueprint v1.2

The architecture decision is now Feature-First Modular Architecture: each in-scope business feature becomes a separate Gradle module with its own Presentation, Domain, and Data layers. This is a target architecture, not proof that the app has already been audited or migrated. The current app task remains whatever the latest committed `docs/WORK_LOG.md` says. At this checkpoint it is:

- Phase 0 — Baseline audit and safety.
- First task: `P0.1 — Complete repository and build baseline inventory`.
- No source refactor, Gradle module creation, or architecture migration is allowed before the Phase 0 exit gate passes.

Always verify the live Work Log before acting; this checkpoint can become stale.

## End-of-session handoff

Update `docs/WORK_LOG.md` and `docs/AI_HANDOFF.md` with:
- branch, starting and resulting commit SHA
- task ID and honest status
- files changed and reason
- exact commands/checks and actual outcomes
- checks not run and why
- remaining work, risks and blockers
- the next single task and its acceptance criteria
- working-tree status

Leave a clean, committed checkpoint whenever possible. If not possible, explain exactly why and preserve the user's changes.

## Project links

- [Architecture Blueprint](docs/ARCHITECTURE_BLUEPRINT.md)
- [AI Agent Rules](docs/AI_AGENT_RULES.md)
- [Work Log](docs/WORK_LOG.md)
- [Decision Log](docs/DECISION_LOG.md)
- [AI Handoff](docs/AI_HANDOFF.md)
