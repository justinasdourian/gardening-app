# Gardening App

Personal Android app (Kotlin, Jetpack Compose, Room) for tracking a home garden. Product scope is in `docs/prd-v1.md`. Past technical decisions are in `docs/decisions.md`, so read them before changing the data layer.

## Code conventions

Follow these on every change. CI enforces most of them.

@docs/code-style.md

## Roles

Work is split across three agents in `.claude/agents/`: `designer` (designs, copy, UX sign-off), `architect` (specs, data model, review) and `builder` (implements and ships). Repeatable jobs are skills in `.claude/skills/`. Design calls are logged in `docs/design-decisions.md`, engineering calls in `docs/decisions.md`. The visual design system (colors, type, components) is `docs/design-system.md`. When a role misses a rule or hits a new trap, fix its file in the same PR.

## Working here

- **The repo is public: keep personal info out** (Justin, 2026-12-07). Commits, code, docs and PR bodies never contain a local path or Windows username (write `<repo>` or `C:\Users\<user>`), IP addresses, device serials or other personal details. Justin's own commit email is fine. Check `git diff --cached` for these before each commit.
- Before pushing, run the full local check (Windows, PowerShell, repo root). Don't use CI for trial and error:

  ```
  $env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"; .\gradlew.bat spotlessApply spotlessCheck assembleDebug lint testDebugUnitTest
  ```

  It needs the Android SDK and a gitignored `local.properties` containing `sdk.dir=C\:\\Users\\<user>\\AppData\\Local\\Android\\Sdk` (the escaping matters). If lint reports a stale `local.properties` error after you fix it, add `--rerun-tasks`. Where the SDK isn't available, CI (`.github/workflows/build.yml`) is the source of truth.
- **Release only when Justin asks** (Justin, 2026-12-07): `gh workflow run release.yml -f version=X.Y.Z` builds the signed APK from `main` and publishes it to GitHub Releases. He picks the version. The signing key lives outside the repo and in Actions secrets; `scripts/create-release-key.ps1` is for him to run, since he holds its password.
- A Room schema change edits `app/schemas` and needs a migration and a migration test once the app has shipped. See `docs/decisions.md`.
- **Delete your branch after it merges** (Justin, 2026-12-07), local and remote, so merged branches don't pile up. The repo also auto-deletes head branches on merge. See `ship-pr`.
- Record any decision with real alternatives in `docs/decisions.md`, in the same PR.
- **Feature branches hold a feature's docs until it ships** (Justin, 2026-12-06). Once Justin approves a feature's PRD, design and tech spec, commit them in one docs PR on the feature branch: PRD, tech spec, design source under `docs/design/<feature>/`, the `docs/design-decisions.md` entry, and `docs/backlog.md` synced from the [backlog doc](https://claude.ai/artifact/Fi4Ht7ugv2okryRDHJWagd). Don't merge that PR to `main`. Build PRs branch from the feature branch and merge back into it (no sign-off needed off `main`). When the feature is built, the feature branch merges to `main` in one PR, with Justin's OK.
