# Git Branch, Backup & Checkpoint Procedure — P0.4

**Status:** Procedure documented and remote branch traceability verified. Local execution is NOT RUN because this environment has no local checkout.  
**Applies to:** User, every AI agent, and any developer working on MM Bazaar Admin Panel.

## 1. Non-negotiable operating model

- Work on one dedicated task branch at a time. Never make task changes directly on `main`.
- Only one active writer may modify a task branch/worktree at a time.
- Start each task from the approved current project checkpoint and record the starting SHA in Work Log.
- Keep commits small and task-scoped. Commit code and its Work Log/Handoff checkpoint together where possible.
- Push only the intended task branch. Open a PR for review; merge only with explicit user approval.
- Never use `git reset --hard`, `git clean -fd`, force-push, history rewrite, or branch deletion as a routine recovery method.
- Never assume a remote branch tells you whether the user's local worktree is clean.

## 2. Arrival checks (run in the real local checkout)

Run these before editing:

```bash
git status --short --branch
git branch --show-current
git remote -v
git fetch origin
git log -8 --oneline --decorate --all
git status --short
git diff --stat
git diff
git diff --cached --stat
git diff --cached
```

Interpretation:
- If status is dirty, identify every changed/untracked file and preserve it before switching branches or editing.
- If the current branch is not the active task branch, do not switch until the dirty-worktree preservation step is complete.
- If local HEAD differs from remote, inspect `git log --graph --oneline --decorate --all -20` and compare diffs before pulling/rebasing.
- Use fast-forward-only updates when the branch is known to be behind and has no divergent local work: `git pull --ff-only origin <task-branch>`.
- If branch ownership or commit provenance is unclear, stop and reconcile; do not overwrite.

## 3. Create or resume a task branch

For a new task, first ensure the current worktree is clean or all local work is safely preserved. Then:

```bash
git fetch origin
git switch -c <task-branch> <approved-base-branch>
git push -u origin <task-branch>
```

For an existing remote task branch with no local branch:

```bash
git fetch origin
git switch --track origin/<task-branch>
```

For an existing local branch:

```bash
git switch <task-branch>
git status --short --branch
```

Do not create a second task branch for the same active task unless the Work Log records why and the user approves the split.

## 4. Safe backup before handoff or risky edits

A Git bundle backs up committed refs only. It does **not** contain uncommitted or untracked files.

From the repository root, after choosing a timestamp label:

```bash
BACKUP="../mmbazaar-backup-YYYYMMDD-HHMMSS"
mkdir -p "$BACKUP"
git bundle create "$BACKUP/repository.bundle" --all
git diff --binary > "$BACKUP/unstaged.patch"
git diff --cached --binary > "$BACKUP/staged.patch"
git status --short > "$BACKUP/status.txt"
git ls-files --others --exclude-standard > "$BACKUP/untracked-files.txt"
```

Then manually copy every file listed in `untracked-files.txt` into a matching directory under the backup folder. Review the list for secrets/local configuration before copying or sharing. Keep the backup outside the repository so it cannot be accidentally committed.

Important:
- Do not assume the bundle contains uncommitted work.
- Do not assume patch files contain untracked file contents.
- Do not upload secrets, keystores, local.properties, tokens, or user data to GitHub.
- Never delete the original working files until the backup has been checked.
- If a patch cannot be safely applied or untracked files cannot be preserved, leave the worktree untouched and ask for help.

## 5. Checkpoint and commit protocol

Before committing:

```bash
git status --short
git diff --check
git diff
git diff --cached
```

Stage only intended paths, never blindly stage the whole repository:

```bash
git add <specific-file-or-directory>
git diff --cached --check
git diff --cached --stat
git diff --cached
git commit -m "type(scope): concise task checkpoint"
```

After committing:

```bash
git rev-parse HEAD
git status --short --branch
git log -3 --oneline --decorate
git push -u origin <task-branch>
```

Then update `docs/WORK_LOG.md` and `docs/AI_HANDOFF.md` with:
- task ID/status and acceptance criteria
- branch and starting/resulting SHA
- files changed and why
- actual checks/results and NOT RUN checks
- blockers/risks
- exact next action
- local worktree status (verified clean / dirty with paths / not available)

A commit is a checkpoint, not proof that tests passed or the task is complete.

## 6. Incoming/outgoing AI replacement

Outgoing agent:
1. Stop at a safe boundary.
2. Preserve all local work; commit a checkpoint if possible.
3. Update Work Log and Handoff.
4. Provide branch and latest SHA to the user.
5. State whether local worktree is clean, dirty, or not verified.

Incoming agent:
1. Fetch live remote refs and verify the latest branch SHA.
2. Run the arrival checks in Section 2 in its actual checkout.
3. Inspect commits/diffs since the last Work Log checkpoint.
4. Reconcile local changes before editing.
5. Continue the first eligible task from the committed Work Log.

Never let two AI sessions write to the same branch simultaneously.

## 7. Remote verification and known limitations

Verified remotely during P0.4:
- Repository: `rummon4443-cmyk/MM-Bazaar-Admin-Panel`.
- Active branch: `audit/p0.1-baseline-inventory`.
- The branch is traceable from `main` and its latest commit can be verified via GitHub refs.
- The current branch has not been merged into `main`.

Not verified:
- User's local current branch, remotes, staged/unstaged changes, untracked files, and local backup state. GitHub remote APIs cannot reveal these.
- GitHub branch protection/ruleset settings. The available GitHub integration returned HTTP 403 (resource not accessible by integration); this is unknown, not proof that protection is disabled or enabled.
- The local backup commands above have not been executed in the user's checkout.

## 8. P0.4 exit criteria

- [x] Non-destructive branch and checkpoint procedure documented.
- [x] Local dirty-worktree preservation and backup limitations documented.
- [x] Remote task branch/commit traceability verified.
- [x] Branch-protection visibility limitation recorded accurately.
- [x] Local-only execution explicitly marked NOT RUN.
- [x] No source, build, resource, test, or backend implementation changed.

**P0.4 status:** DONE for procedure definition and remote traceability. Local checkout/backup execution remains an explicit environment-dependent follow-up and must not be claimed as tested.
