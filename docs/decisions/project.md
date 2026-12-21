# Project, build and release decisions

Stack choice, code conventions, CI, signing, releases, license, roles and docs layout. Newest first. Each entry records what we decided and why, so we don't relitigate it. Other areas: [decisions index](README.md).

## 2026-12-21: Releases also build a Play bundle

The release workflow runs `bundleRelease` too and attaches `heirloom-X.Y.Z.aab`. Same release key as the APK, so Play can keep it and APK users can update.

## 2026-12-12: A PRD is final only after its tech spec

A feature runs PRD, design, tech spec, then build. Justin approves the PRD tentatively, which starts design; the spec's tradeoffs can still change product behavior, so the PRD is final only when the spec is approved. The architect puts each such tradeoff to Justin as a question with options and a recommendation, writes the spec to the recommendation meanwhile, and updates the PRD doc once he decides. Build size and PR count live in the spec. Alternative: freeze the PRD before design, rejected because engineering limits found in the spec (such as a gesture that would delay every tap) then reach Justin as surprises after the PRD is "done".

## 2026-12-11: Heirloom dev build

Debug builds are now a second app, so testing on the Pixel never touches the garden in the release app.

- **Debug gets `applicationIdSuffix = ".dev"` and `versionNameSuffix = "-dev"`.** Release is untouched. The namespace and source package stay `com.gardeningapp`. Alternative: a separate `dev` product flavor. Rejected, because it renames every build task and CI command for no extra isolation over a build-type suffix.
- **The dev label is a debug-only `dev_launcher_label` set on the manifest, not an `app_name` override,** because the welcome screen and its tests read `app_name` as the brand name.
- **Auto Backup is off for debug, and its backup rules (`dev_backup_rules`, `dev_data_extraction_rules`) exclude everything (lint requires them on Android 12+)** (debug manifest, `tools:replace`), so test data can't be restored into a real install or leak to the cloud.
- **Test steps target `com.gardeningapp.dev`** (`am start`, `pm clear`, logcat). Nothing installs, clears or uninstalls `com.gardeningapp` on the phone.

## 2026-12-12: Brand design calls get their own log

`design.md` passed the 10 KB budget after the Heirloom rebrand, and CI went red on main. The brand calls (name, mark, launch, the Heirloom look and the dev icon) are a separate subject from the map and screen calls, so they moved, whole and unedited, to `docs/decisions/identity.md`. `design.md` keeps the map, screens and restyle calls and is now 7 KB. Alternative: raise the budget, rejected because it would let the next file grow past the limit that exists to keep sessions from loading too much.

## 2026-12-11: Docs layout and the organizer role

`docs/` had grown to 14 loose files plus design folders, and `decisions.md` had reached 35 KB, which every architect and builder session loaded whole before touching data. Shipped specs sat beside current reference with nothing marking them as history.

**Decision.** Docs are filed by what a session needs to load:

- `docs/README.md` indexes every doc with its size and when to read it. `CLAUDE.md` points there instead of naming individual docs.
- Engineering decisions are split by area into `docs/decisions/` (data, yard map, screens, theme, project), with design calls in `docs/decisions/design.md`. A data change now loads 8 KB instead of 35 KB. Alternative: keep one log with a table of contents, rejected because a session still loads the whole file.
- A feature's PRD, tech spec and design source live together in `docs/in-progress/<feature>/` on its feature branch, then move to `docs/shipped/<feature>/` with `Status: Shipped` before it merges to `main`. Alternative: folders by doc type (`prds/`, `specs/`), rejected because a feature's docs are read together and type folders don't separate current from shipped.
- `code-style.md`, `design-system.md`, `backlog.md` and `brand/` stay at the top of `docs/`: they describe the app as it is now, and moving them would only churn links.

**Enforcement.** Writers file their own docs using the "Where things go" list in `CLAUDE.md`. `scripts/check-docs.py` runs in CI as its own job (Python, no Gradle, a few seconds) and fails on a misplaced or unindexed doc, a broken link or named path, or a file over its budget. The `organizer` agent runs only on triggers (a feature ships, the check fails on size or layout, a new kind of doc, or Justin asks), not on a schedule. It runs on Sonnet: the work is mechanical moves and link fixes, but it has to judge subject boundaries when it splits a file. Alternative: a periodic cleanup thread, rejected because it would spend tokens rediscovering the layout each time and still let drift build up between runs.

## 2026-12-07: APK releases on request

Justin wants a downloadable APK on GitHub, published when he says so.

- **A manual workflow (`release.yml`), not a build per merge.** Per-merge releases would pile up near-identical APKs that nobody can tell apart. A tag-push trigger was left out: one way to release is enough, and the workflow creates the tag.
- **The version is typed at release time** and passed as `-PappVersion`. `versionCode` is computed from it, so no version-bump PR is needed and codes only go up. Local and CI debug builds stay at 0.1.0.
- **A permanent release key, held outside the repo** and in two Actions secrets. Justin creates it with `scripts/create-release-key.ps1` and keeps the backup. Android won't update an app signed with a different key, so losing it forces every user to uninstall and lose their garden. The public debug key never signs a release. A protected GitHub environment for the secrets was skipped: only the owner can push to this repo, and fork pull requests don't get secrets.
- **R8 stays off.** A smaller APK isn't worth debugging shrinker problems yet.
- **The app has now shipped** once the first release is out: every schema change needs a migration.

## 2026-12-07: License for the public repo

Justin chose the **PolyForm Noncommercial License 1.0.0** so the repo can be public as a portfolio piece that people can download and use, while commercial use stays his. Alternatives: no license (all rights reserved; people couldn't legally build or install it), GPL-3.0 (open source, but allows commercial use and resale) and Apache-2.0 (allows closed commercial clones).

- **The notice lives in `LICENSE.md`, `NOTICE` and the README, not in file headers.** Headers on every file add noise and need a CI check to stay complete. One license for the whole repo makes them unnecessary.
- **Gabarito stays under the OFL**, listed in `NOTICE`. Its license text already ships in the APK under `assets/licenses`.
- **The name and icon are excluded** from the license in `NOTICE`. Copyright licenses don't grant trademark rights, so this just says so plainly.

## 2026-12-06: Standing designer, architect and builder roles

Fresh threads kept relearning the same setup: the local check, merge rules, adb on the phone and the copy tone. Each role is now an agent file in `.claude/agents/`, its repeatable jobs are skills in `.claude/skills/`, and design calls get their own log in `docs/decisions/design.md`.

**Shared logs, not per-agent memory.** Claude Code can give each agent a private memory folder. Rejected: it hides one role's decisions from the others and from review. Every role reads both logs, and changes show up in PRs.

**Roles are started by name.** Project threads and Remote Control sessions don't load an agent file on their own, so each role thread is told to read and follow its file. The files' `model` and `skills` fields apply when a session hands work to a role as a subagent.

**Sign-offs.** The designer signs off only on PRs that change UI, functionality or behavior, from the builder's phone screenshots, because the designer runs in the cloud and can't reach the phone. The architect reviews PRs that implement a spec or touch the data layer. Every merge to `main` needs Justin's OK or an explicit waiver.

## 2026-12-06: One committed debug keystore

Debug APKs were signed with whichever debug key the machine had: Android Studio uses `~/.android/debug.keystore`, and each CI runner generates a new one. Android won't update an app over one signed with a different key, so the CI `app-debug.apk` wouldn't install over an Android Studio build, or the reverse.

**Decision.** `app/debug.keystore` is committed, and `signingConfigs.debug` points at it with the standard `android` passwords. Local and CI debug builds now share one signature. It is public on purpose: it only signs debug builds. Alternatives: a CI secret (keeps CI and local different, defeats the purpose); asking the developer to copy their own key into CI (fragile). Release signing is separate and not set up yet, so this key must never sign a release.

**Cost.** An install signed with any other key must be uninstalled once, which clears its data.

## 2026-12-05: Code conventions and CI enforcement

Conventions live in `docs/code-style.md`, and `CLAUDE.md` imports them so every coding session loads them. CI fails on formatting (Spotless + ktlint 1.8 with the `io.nlopez` Compose rules), Android lint warnings, and Kotlin compiler warnings. Machine-checkable rules are checked by machines, so review can focus on design.

detekt isn't used. Its stable 1.x line targets Kotlin 2.0 and 2.x is still alpha, so it would add a second rule set that lags the compiler. File and function size limits are review rules for now. Revisit when detekt 2.0 is stable.

A bed's size was renamed from `widthSquares`/`lengthSquares` to `rowCount`/`columnCount` so the table, model and UI use one vocabulary. Schema v1 was edited in place because no build with data has shipped. From the first install on, schema changes need migrations.

## 2026-12-05: Native Android in Kotlin, no cross-platform

This is a personal app and everyone using it is on Android. iOS might come up months or years from now, and if it does we'll deal with it then. Kotlin + Jetpack Compose is the standard Android stack and avoids the overhead of a cross-platform framework.
