# Docs index

Load only what the task needs. Sizes are approximate, so you can judge the cost before you open a file. The code, `decisions/` and `design-system.md` describe the app as it is now; `shipped/` is history.

## Current reference

| File | What it holds | When to read it |
| --- | --- | --- |
| [personas/](personas/README.md) | Who we build for, and which persona is primary (1 KB) | Start here for product, design, spec or copy work |
| [personas/home-gardener.md](personas/home-gardener.md) | The primary persona: an amateur home gardener (3 KB) | After the personas index |
| [build-the-right-thing.md](build-the-right-thing.md) | How we decide scope and order: what counts as a reason, and when to say no (3 KB) | Before a PRD, design, spec, backlog or roadmap |
| [voice.md](voice.md) | How the app's copy sounds: principles, words, mechanics, brand promise (5 KB) | Writing or reviewing any user-facing text |
| [code-style.md](code-style.md) | Naming, structure, CI checks (6 KB) | Always loaded through `CLAUDE.md` |
| [glossary.md](glossary.md) | One name per concept, database to UI (5 KB) | Always loaded through `CLAUDE.md` |
| [design-system.md](design-system.md) | Heirloom colors, type, icons, components, brand rules (9 KB) | Any UI or brand work |
| [backlog.md](backlog.md) | Ideas out of scope for now, synced from the backlog doc (4 KB) | Planning the next feature |
| [brand/heirloom/](brand/heirloom/) | Master SVGs: mark, wordmark, packet, launcher preview; `ios/` builds the iPhone's icon and launch picture | Brand surfaces, README, store art |
| [media/](media/) | README screenshots and trailer, made from recordings of the app with sample data | Updating the README images |

## Decisions

One file per area, newest first. Log a decision in the file for the area it changes. See the [decisions index](decisions/README.md).

| File | Area |
| --- | --- |
| [decisions/data.md](decisions/data.md) | Room schema, migrations, repository rules (7 KB) |
| [decisions/move.md](decisions/move.md) | Handing the garden to the renamed app (1 KB) |
| [decisions/planting-areas.md](decisions/planting-areas.md) | Planting areas and sowing: units, overlap, the v6 migration (2 KB) |
| [decisions/reminders.md](decisions/reminders.md) | Harvest dates, reminders and notifications (4 KB) |
| [decisions/suggestions.md](decisions/suggestions.md) | Crop timing suggestions: asking, zone, limits (2 KB) |
| [decisions/server.md](decisions/server.md) | The online service: hosting, storage, limits, the usage page (3 KB) |
| [decisions/accounts.md](decisions/accounts.md) | Accounts, online saving and several gardens (5 KB) |
| [decisions/harvests.md](decisions/harvests.md) | Logging harvests, clearing and undoing a clear (2 KB) |
| [decisions/seeds.md](decisions/seeds.md) | Seed packets, names and renames, the packet form (6 KB) |
| [decisions/scanning.md](decisions/scanning.md) | Packet scanning, the text parser, growing info and ready dates (4 KB) |
| [decisions/yard-map.md](decisions/yard-map.md) | Map rendering, gestures, editing and removing beds (8 KB) |
| [decisions/screens.md](decisions/screens.md) | App shell, bed grid, forms, notes, History (8 KB) |
| [decisions/theme.md](decisions/theme.md) | How the theme and brand are built (6 KB) |
| [decisions/process.md](decisions/process.md) | Build PR size, phone checks, review gates, the copywriter role, design session cost, checks before review, scope without a calendar (8 KB) |
| [decisions/website.md](decisions/website.md) | The website: build, hosting, copy file, domain setting, local server, analytics and consent (5 KB) |
| [decisions/project.md](decisions/project.md) | Stack, conventions, CI, signing, releases, roles, docs layout (6 KB) |
| [decisions/design.md](decisions/design.md) | Approved design calls since planting areas (6 KB) |
| [decisions/design-seeds.md](decisions/design-seeds.md) | Approved design calls for the seed inventory and packet scanning (4 KB) |
| [decisions/design-garden.md](decisions/design-garden.md) | Earlier design calls for the map, screens and restyle (7 KB) |
| [decisions/ios.md](decisions/ios.md) | The iPhone version and the code it shares with Android (2 KB) |
| [decisions/identity.md](decisions/identity.md) | Brand name, voice, mark, palette and the design system's look (5 KB) |

## In progress

An approved feature's docs live on its feature branch in `in-progress/<feature>/`: `prd.md`, `tech-spec.md` and `design/`.

| Feature | Docs |
| --- | --- |
| iPhone version | [tech spec](in-progress/ios/tech-spec.md) |
| User accounts and online storage | [PRD](in-progress/accounts/prd.md), [tech spec](in-progress/accounts/tech-spec.md), [design](in-progress/accounts/design/) with [strings](in-progress/accounts/design/strings.md) |
| Accounts server | [tech spec](in-progress/accounts-server/tech-spec.md) |
| Several gardens | [tech spec](in-progress/several-gardens/tech-spec.md), [design](in-progress/several-gardens/design/) with [strings](in-progress/several-gardens/design/strings.md) |

## Shipped

Specs as approved when each feature was built. Later features may have changed what they describe, so check the decisions files before relying on one.

| Feature | Docs |
| --- | --- |
| V1 bed grid | [PRD](shipped/v1/prd.md) |
| Multiple beds and the yard map | [PRD](shipped/multi-bed/prd.md), [tech spec](shipped/multi-bed/tech-spec.md), [design](shipped/multi-bed/design/) |
| Planting history | [PRD](shipped/history/prd.md), [tech spec](shipped/history/tech-spec.md), [design](shipped/history/design/) |
| Seed inventory | [PRD](shipped/seed-inventory/prd.md), [tech spec](shipped/seed-inventory/tech-spec.md), [design](shipped/seed-inventory/design/) |
| Seed packet scanning | [PRD](shipped/seed-scanning/prd.md), [tech spec](shipped/seed-scanning/tech-spec.md), [design](shipped/seed-scanning/design/) |
| Harvest dates and reminders | [PRD](shipped/harvest-reminders/prd.md), [tech spec](shipped/harvest-reminders/tech-spec.md), [design](shipped/harvest-reminders/design/) with [strings](shipped/harvest-reminders/design/strings.md) |
| Planting areas | [PRD](shipped/planting-areas/prd.md), [tech spec](shipped/planting-areas/tech-spec.md), [design](shipped/planting-areas/design/), [release notes draft](shipped/planting-areas/release-notes.md) |
| Harvest logging | [PRD](shipped/harvest-logging/prd.md), [tech spec](shipped/harvest-logging/tech-spec.md), [design](shipped/harvest-logging/design/) with [strings](shipped/harvest-logging/design/strings.md), [release notes draft](shipped/harvest-logging/release-notes.md) |
| Crop drawings | [tech spec](shipped/crop-drawings/tech-spec.md), [release notes draft](shipped/crop-drawings/release-notes.md) |
| Harvest basket | [PRD](shipped/harvest-basket/prd.md), [tech spec](shipped/harvest-basket/tech-spec.md), [design](shipped/harvest-basket/design/README.md), [release notes draft](shipped/harvest-basket/release-notes.md) |
| Trays and copy polish | [design](shipped/copy-form-polish/design/) |
| Garden Patch restyle | [tech spec](shipped/restyle/tech-spec.md), [design](shipped/restyle/design/) (crop icon source: `CropIcon.dc.html`) |
| Heirloom rebrand | [tech spec](shipped/heirloom/tech-spec.md), [design](shipped/heirloom/design/) |
| Move to the renamed app | [tech spec](shipped/move-garden/tech-spec.md) |
| Crop timing suggestions | [PRD](shipped/crop-timing/prd.md), [tech spec](shipped/crop-timing/tech-spec.md), [design](shipped/crop-timing/design/) with [strings](shipped/crop-timing/design/strings.md), [release notes draft](shipped/crop-timing/release-notes.md) |

Design sources (`*.dc.html`) run 5 to 50 KB each. Open one only to port a drawing or check a detail.

## Outside docs/

| Path | What it holds |
| --- | --- |
| `CLAUDE.md` | Rules for every session, and where things go |
| `.claude/agents/` | Roles: designer, copywriter, architect, builder, organizer |
| `.claude/skills/` | Repeatable jobs: design-proposal, tech-spec, ready-for-justin, self-review, ship-pr, verify-on-phone, release |
| `server/` | The online service `heirloom-api`: see its [README](../server/README.md) |
| `site/` | The website: words in `copy.md`, layout in `src/`, styles and pictures in `static/`, hosting in `wrangler.jsonc` |
| `scripts/build-site.py` | Builds the website, and serves it locally with `--serve` |
| `scripts/check-site.py` | Checks a published copy of the website: links, headers, download button |
| `scripts/check.ps1` | The quiet local build check |
| `scripts/test-ios.sh` | Runs the iPhone UI test, or the tour of every screen, on GitHub's Mac |
| `scripts/make-sample-garden.py` | Builds the sample garden the iPhone tour walks through |
| `scripts/merge-feature-pr.ps1` | Merges a PR into a feature branch, never `main`, once every check passes |
| `scripts/test-merge-feature-pr.ps1` | Tests the merge script against sample `gh` output |
| `scripts/create-release-key.ps1` | Creates the release signing key (Justin runs it) |
| `scripts/check-docs.py` | The docs layout check that CI runs |
| `scripts/pack-zones.py` | Packs the PRISM ZIP code files into the zone table the app carries |
| `scripts/compare-gardens.py` | Compares the app's data before and after an update |
