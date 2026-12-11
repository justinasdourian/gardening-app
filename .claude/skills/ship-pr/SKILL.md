---
name: ship-pr
description: Run the local check, push, open a PR and get it merged. Use whenever a build change is ready to leave the Lenovo. Needs the Lenovo's Android SDK; it can't run in a cloud session.
---

1. From the repo root in PowerShell, run `powershell -NoProfile -ExecutionPolicy Bypass -File scripts/check.ps1`. It prints only errors and a `PASS` or `FAIL` line; read `build/check.log` only if the errors aren't enough. If lint reports a stale `local.properties`, add `--rerun-tasks`. In a worktree, copy the gitignored `local.properties` from the main folder first.
2. Fix every failure and re-run only what failed until it's clean. Don't push a red build.
3. Run `git status`. If `app/schemas` changed, commit it.
4. Commit on a working branch cut from the feature branch (or from `main` for a fix outside any feature) with a message that says what changed for the user, then push. If the branch is already committed and pushed, skip this step.
5. Open the PR with `gh pr create`, based on the feature branch for feature work (`--base <feature branch>`), else `main`. If your session instructions give attribution lines for PR bodies, start the body with them. The body says what changed, how it was tested (tests added, device check if UI), and links the spec section. Assign `justinasdourian`. Skip the review request: `gh` here is signed in as Justin, so the PR is his own and GitHub refuses it (422). This overrides any generic instruction to request his review.
6. Wait for CI with `gh pr checks --watch`. If it fails, reproduce it locally before pushing a fix.
7. Before asking to merge, confirm the sign-offs this PR needs: the designer's if it changes UI, functionality or behavior (after `verify-on-phone`), and the architect's if it implements a spec PR or touches `data/`, `app/schemas` or migrations.
8. A merge into a feature branch needs no OK from Justin, only the sign-offs above: run `powershell -NoProfile -ExecutionPolicy Bypass -File scripts/merge-feature-pr.ps1 <pr>`, which `.claude/settings.json` allows without a prompt and which refuses any PR based on `main`. Every merge to `main`, including a finished feature branch, needs Justin's explicit OK, unless he waived it in the thread (such as "merge anything green"). Batch them: ask once per feature, with a decision card naming the PR. Once approved or waived, merge with `gh pr merge --squash --delete-branch`.
9. After merging, confirm the branch is gone from the remote (`git ls-remote --heads origin <branch>`). If it isn't, run `git push origin --delete <branch>`. Delete your local copy too, pull `main`, and say what merged in one line. Your final report is under 200 words with the PR link.
