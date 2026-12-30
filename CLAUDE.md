# Gardening App

Personal Android app (Kotlin, Jetpack Compose, Room) for tracking a home garden. Find docs through the index, `docs/README.md`, and load only the files the task needs.

## Code conventions

Follow these on every change. CI enforces most of them.

@docs/code-style.md
@docs/glossary.md

## Roles

Work is split across five agents in `.claude/agents/`: `designer` (designs, UX sign-off), `copywriter` (every word the gardener reads), `architect` (specs, data model, review), `builder` (implements and ships) and `organizer` (repo and docs layout). Repeatable jobs are skills in `.claude/skills/`. Every role designs for the primary persona in `docs/personas/`; user-facing text follows `docs/voice.md`. Anything Justin will review goes through the `ready-for-justin` skill first. When a role misses a rule or hits a new trap, fix its file in the same PR.

## Build the right thing

Propose what is best for the gardener, whole. Never cut, split or postpone it because of effort, dates or a release (Justin, 2026-12-29). Say no to what doesn't help her, however cheap it is. Read `docs/build-the-right-thing.md` before any work on scope: a PRD, design, spec, backlog or roadmap.

## Where things go

Every PR files its own docs; the organizer only runs on the triggers in its file. `scripts/check-docs.py` (in CI) fails on unindexed or misplaced docs, broken links and oversized files.

- `docs/README.md` indexes every doc. Add a line there for any new file.
- `docs/decisions/<area>.md`: decisions with real alternatives, newest first, in the area's file. Design calls go in `design.md`.
- `docs/in-progress/<feature>/`: an approved feature's `prd.md`, `tech-spec.md`, `release-notes.md` draft and `design/` source, on its feature branch. They move to `docs/shipped/<feature>/` before the feature merges to `main`.
- `docs/shipped/`: history. The code, `docs/decisions/` and `docs/design-system.md` describe the app as it is now.
- `.claude/agents/` roles, `.claude/skills/<skill>/SKILL.md` repeatable jobs, `scripts/` tools (each opens with a comment saying what it does).

## Working here

- **The repo is public: keep personal info out** (Justin, 2026-12-07). Commits, code, docs and PR bodies never contain a local path or Windows username (write `<repo>` or `C:\Users\<user>`), IP addresses, device serials or other personal details. Justin's own commit email is fine. Check `git diff --cached` for these before each commit.
- Before pushing, run the local check from the repo root. Don't use CI for trial and error. The iPhone job (`.github/workflows/ios.yml`) is the exception, since the Lenovo can't run a simulator (Justin, 2026-12-24):

  ```
  powershell -NoProfile -ExecutionPolicy Bypass -File scripts/check.ps1
  ```

  It prints only errors and a `PASS` or `FAIL` line (full log in `build/check.log`). It needs the Android SDK and a gitignored `local.properties` with `sdk.dir=C\:\\Users\\<user>\\AppData\\Local\\Android\\Sdk` (the escaping matters). After fixing a stale `local.properties`, add `--rerun-tasks`. Where the SDK isn't available, CI (`.github/workflows/build.yml`) is the source of truth.
- **Release only when Justin asks** (Justin, 2026-12-07): `gh workflow run release.yml -f version=X.Y.Z` builds the signed APK from `main` and publishes it to GitHub Releases. He picks the version. Follow the `release` skill. The signing key lives outside the repo and in Actions secrets; `scripts/create-release-key.ps1` is for him to run, since he holds its password.
- A Room schema change edits `shared/schemas` and needs a migration and a migration test once the app has shipped. See `docs/decisions/data.md`.
- **Delete your branch after it merges** (Justin, 2026-12-07), local and remote, so merged branches don't pile up. The repo also auto-deletes head branches on merge. See `ship-pr`.
- **A feature runs PRD, design, tech spec, then build** (Justin, 2026-12-12). A PRD stays tentative until its tech spec is approved, because the spec's tradeoffs can change product behavior. The architect puts each such tradeoff to Justin as a question with options and a recommendation, and updates the PRD doc once he decides. Justin then approves all three together. Build PRs run about 1,500 lines; the phone check and designer sign-off run once per finished feature, and the architect reviews `data/` PRs after they merge into the feature branch (Justin, 2026-12-12; see `docs/decisions/process.md`).
- **Feature branches hold a feature's docs until it ships** (Justin, 2026-12-06). Once Justin approves a feature's PRD, design and tech spec, commit them in one docs PR on the feature branch: PRD, tech spec and design source under `docs/in-progress/<feature>/`, the `docs/decisions/design.md` entry, and `docs/backlog.md` synced from the [backlog doc](https://claude.ai/artifact/Fi4Ht7ugv2okryRDHJWagd). Don't merge that PR to `main`. Build PRs branch from the feature branch and merge back into it with `scripts/merge-feature-pr.ps1` (no OK needed off `main`). The finished feature merges to `main` in one PR, with Justin's OK, after its docs move to `docs/shipped/<feature>/`.
