# MM Bazaar Admin Panel — AI Start Here

> **Purpose:** Any AI assistant or developer can continue this project from the latest verified checkpoint without relying on an old chat.

## One-line instruction for a new AI

Tell the AI:

**“Continue the MM Bazaar Admin app strictly according to `AI_START_HERE.md`, `docs/ARCHITECTURE_BLUEPRINT.md`, and the latest state in `docs/WORK_LOG.md`. First inspect the current repository and Git history, resume the first unfinished task only, and follow all completion gates. Do not skip, assume, or ask me to repeat information already documented.”**

## Mandatory reading order

1. This file: `AI_START_HERE.md`
2. `docs/AI_AGENT_RULES.md`
3. `docs/WORK_LOG.md` — authoritative current progress and next task
4. `docs/ARCHITECTURE_BLUEPRINT.md` — target architecture and phased plan
5. `docs/DECISION_LOG.md` — approved decisions and unresolved decisions
6. Relevant source files, Gradle files, tests, workflows, and Supabase migrations before touching them

If two documents conflict, safety rules in `AI_AGENT_RULES.md` win. For project status, the latest dated and committed entry in `WORK_LOG.md` wins. Never infer completion from a plan or from a previous chat.

## Current repository facts (baseline snapshot)

- Repository: [rummon4443-cmyk/MM-Bazaar-Admin-Panel](https://github.com/rummon4443-cmyk/MM-Bazaar-Admin-Panel)
- Default branch at blueprint creation: `main`
- Existing Android Gradle project currently includes only `:app` in `settings.gradle.kts`.
- Android namespace/application ID: `com.mmbazaar.admin`
- Existing stack observed: Kotlin, Android Views/XML, ViewBinding, AndroidX, Material Components, Coroutines, Kotlin Serialization, OkHttp, Coil, MPAndroidChart.
- Existing package root: `app/src/main/java/com/mmbazaar/admin/`
- Existing important source areas include `data/model`, `data/remote`, `data/repository`, `ui`, and `util`.
- Existing screens/components observed include Login, Splash, Main, Dashboard, Orders, Products, Sections, Settings Control Center, Supplier Dashboard, product forms/image viewer, and invoice rendering.
- Existing resources include XML layouts, drawables, colors, and other Android resources.
- Supabase assets exist under `supabase/functions`, `supabase/migrations`, and `supabase/sql`.
- Existing GitHub Actions workflows include APK build and Supabase/Edge Function checks.

This is an inventory snapshot, **not a complete code audit**. Re-check the live repository before each task. File names and line counts can change.

## Current execution state

The architecture blueprint and AI handoff documentation are being established first. No application source code, Gradle configuration, Android resources, or Supabase schema should be changed as part of this documentation-only setup.

**Current phase:** Phase 0 — baseline audit and safety setup  
**Current status:** NOT STARTED / documentation foundation only  
**Next required task:** Complete the Phase 0 audit checklist in `docs/WORK_LOG.md` and record evidence. Do not begin architecture migration until Phase 0 exit criteria pass.

## Non-negotiable project goals

- Preserve existing app behavior, UI, resource IDs, navigation, database contracts, and user data unless an explicitly approved change requires otherwise.
- Migrate incrementally. No rewrite-from-scratch.
- One active task at a time. Finish, verify, document, and commit it before starting the next.
- No shortcuts, fake tests, guessed APIs, placeholder implementations, or undocumented breaking changes.
- Every AI handoff must leave a clean, truthful, committed checkpoint and update the handoff documents.
- Never claim a build/test passed unless it was actually run and its result observed.

## What to do at the start of every session

1. Inspect `git status`, current branch, latest commits, and the remote repository state.
2. Read the mandatory documents above.
3. Compare the working tree with the last checkpoint. Preserve and understand any uncommitted user changes.
4. Identify the **first unfinished task** in `WORK_LOG.md`.
5. Inspect all relevant callers, callees, resources, Gradle configuration, database migrations, and tests before editing.
6. State the exact task and acceptance criteria in the work log before implementation.
7. Implement only that task.
8. Run the required checks, review the diff, update docs, and commit.
9. Start the next task only after every completion gate passes.

## End-of-session handoff

Before stopping, update `docs/WORK_LOG.md` with:
- completed task IDs and commit SHA(s)
- files changed and why
- exact commands/checks run and actual results
- checks not run and why
- known risks, failures, and blockers
- next single task and its acceptance criteria
- whether the working tree is clean

Then update `docs/AI_HANDOFF.md` with a short copy-ready continuation prompt. Never leave an in-progress task marked complete.

## Important links

- [Architecture Blueprint](docs/ARCHITECTURE_BLUEPRINT.md)
- [AI Agent Rules](docs/AI_AGENT_RULES.md)
- [Work Log / Current State](docs/WORK_LOG.md)
- [Decision Log](docs/DECISION_LOG.md)
