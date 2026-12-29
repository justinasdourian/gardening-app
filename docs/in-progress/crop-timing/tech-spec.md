# Tech spec: Crop timing suggestions

Status: Approved (Justin, 2026-12-28) · Owner: Justin · [Review doc](https://claude.ai/artifact/9FFAVp6F3xLpfQhpMSePGK)

She taps Suggest timing, the app asks our server, and the server asks Claude Haiku 5.5 only if nobody has asked the same thing before. The answer fills in her harvest, thin and fertilize dates. The build is three PRs, and the server can start before the iPhone fixes merge.

This implements the [PRD](prd.md) and the approved [design](design/) ([canvas](https://claude.ai/artifact/CGQQQptdLSgrPDRAQwdQ9S)). It also sets up the server, daily limit and usage page that [accounts](https://claude.ai/artifact/4StL2ZThbJMqq4YwokQi21) will reuse.

## Small behaviors

Three small behaviors follow from the build:

- If she picks a different zone by hand, the app keeps her ZIP code. The prototype cleared it.
- Changing her zone later doesn’t move dates she already has.
- The daily limit resets at midnight UTC, which is afternoon or evening in the US. “Try again tomorrow” stays true.

## Setup only Justin can do

The steps are in the review doc. He said the first two were done on 2026-12-28, and the first server deploy will prove them.

1. Before the server deploys: D1 edit access on the deploy token.
2. Before the usage page works: a Cloudflare Access application on `usage.heirloomgarden.app` only.
3. After the first live deploy: the secrets `ANTHROPIC_API_KEY`, `ACCESS_TEAM` and `ACCESS_AUDIENCE` on `heirloom-api`, entered in Cloudflare and never in chat or the repo.
4. Before release: approve the privacy policy and update Play's Data safety form.

The test copy uses the `ANTHROPIC_API_KEY` already in GitHub Actions secrets.

## Server

One Cloudflare Worker, `heirloom-api`, written in TypeScript in `server/`. The live copy answers at `api.heirloomgarden.app`. Debug builds use a test copy, `heirloom-api-dev`, with its own database.

### How a suggestion works

1. The app looks in its own saved answers. If this crop, variety, planting method and zone are there, it fills them in without going online.
2. Otherwise it sends `POST /v1/timing` with the crop, variety, method, zone and a random phone ID. It never sends her ZIP code.
3. The server checks the request’s shape and looks in its saved answers. A saved answer is free and doesn’t count toward her limit.
4. For a new answer, it checks her daily limit and the daily limit for everyone, then asks Claude.
5. It checks Claude’s numbers, saves the answer for a year, records the cost and replies.

| Result | Reply | What she sees |
| --- | --- | --- |
| Timing found | 200 with four numbers | Dates filled in, with Undo |
| Not a crop | 422 `not_a_crop` | “Couldn’t find timing for…” |
| Her daily limit is used up | 429 `daily_limit` | “You’ve reached today’s limit…” |
| Limit for everyone or monthly cap reached, too many requests at once, Claude is down, or the answer failed its checks | 503 `unavailable` | “Couldn’t get suggestions…” |
| No connection | None | “You’re offline…” |

### Claude request

- The model is `claude-haiku-5-5` at medium effort, called through Anthropic’s SDK, with answers forced into a fixed set of fields. Low effort failed the accuracy test for fertilizing.
- The prompt, model and prompt version live on the server, so we can improve answers without an app update. A new prompt version ignores the old saved answers.
- The prompt uses the whole zone number (7, not 7b), as tested. The app still shows “Suggested for zone 7b”.
- The server uses an answer only if Claude finished normally and the numbers are plausible: harvest in 10 to 999 days, thinning in 1 to 90. Thinning is always dropped for a crop marked Planted.
- The server allows 10 seconds with at most one retry, and the app waits 12. In the test, half of the answers took under 1.8 seconds and 90% took under 3.1.

### Limits and cost

A new answer costs about $0.0002, so $5 covers roughly 25,000 a month.

| Limit | Starting value | Where it’s changed |
| --- | --- | --- |
| Per person per day | $0.01, about 47 new answers | Server setting |
| Everyone per day | $0.50 | Server setting |
| Requests per minute from one connection | 20 | Server setting |
| Everyone per month | $5 | Claude Console |

[server.md](../../decisions/server.md) says why there is a limit for everyone. Two requests at the same moment can both pass the check, so a person can go over by an answer or two.

### Database

All server data is in one Cloudflare D1 database.

| Table | One row per | Holds |
| --- | --- | --- |
| `answers` | Crop, variety, method, zone number and prompt version | The four numbers or “not a crop”, and the date. Nothing about who asked |
| `devices` | Phone | Random ID, first and last day seen |
| `usage` | Person and day | Suggestions, new answers, times stopped by the limit, tokens, cost |

Accounts later adds sign-in and moves a phone’s usage to her account. For that, each `usage` row has a text person ID, the day, and whether the ID is a phone or an account. A daily job deletes expired answers and folds no-account usage older than 12 months into a total with no ID. Accounts will add steps to the same job.

### Usage page

`usage.heirloomgarden.app` lists everyone for the month you choose, most expensive first. It shows suggestions, cost that month, cost to date, last active day, totals and the average, with a spreadsheet download. Until accounts ship, each person appears as “No account” and a phone ID.

The page checks Cloudflare Access’s signed pass itself and refuses to load without it. Costs are worked out from Claude’s token counts. The Claude Console is still the real bill.

### Deploys

`.github/workflows/server.yml` runs the server tests on every PR that touches `server/`. It deploys the test copy from the feature branch and the live copy from `main`, following `website.yml`. The live server has no key until step 3 above, so it answers “unavailable” until then.

## Phone data

The garden database goes to version 9. Nothing in her garden changes when she updates.

| Where | New | Meaning |
| --- | --- | --- |
| `timing_suggestions` table | Crop, variety, `sowing`, zone number, `daysToHarvest`, `thinAtDays`, `fertilizeStartDays`, `fertilizeEveryDays` | Answers this phone has received. They don’t expire, so the same crop next year works offline |
| `plantings.suggestedZone` | Text, null | The zone her suggestion was for, such as “7b”. Null means she has no suggestion on this planting |
| `ReminderSource` | `Suggested` | A date that came from a suggestion |
| Settings, backed up | Suggestions on or off, ZIP code, zone | Accounts copies the ZIP code and zone to her first garden |
| Settings, not backed up | Random phone ID | Made at the first request. A new phone gets a new one |

**First migration on both phones.** Earlier migrations are Android code. This one is shared, and a test opens a version 8 garden on each phone and checks it. Accounts then takes version 10.

## Timing rules

These are plain functions in `shared/`, tested without a phone.

- **What gets replaced.** A suggestion replaces the usual Thin and Fertilize timing and fills an empty harvest date. Packet dates, dates she set and anything already marked done stay as they are.
- **What counts as hers.** A reminder is hers if she changed its date or repeat, or finished a round of it.
- **Nothing to suggest.** If Claude says a crop needs no thinning or fertilizer, an untouched reminder of that type is removed without a message.
- **Fertilize off in Settings.** Fertilize is offered with an Add button and isn’t added for her.
- **Dates already past.** A past thinning, harvest or one-time fertilizing date shows in the planting’s details but never as late in To do. Repeating fertilizer starts at its next round.
- **Planned crops.** Dates are kept as days after planting and set when she marks it planted.
- **A packet added later.** Its days to maturity replace an untouched suggested harvest date. A packet without that number leaves the suggestion alone.
- **Undo.** This restores every reminder and clears `suggestedZone`. The answer stays saved on the phone.
- **Changed crop, variety or method.** Suggested dates she hasn’t touched are removed, Thin and Fertilize go back to her usual timing, and Suggest timing comes back. Dates she changed stay.

If she leaves the screen while it’s loading, the request finishes and the dates are saved. The app checks the planting again first, so nothing is added if she has cleared it or changed its crop. The app never asks in the background or retries by itself.

## Zone lookup

The app includes a table from ZIP code to zone, so the lookup is instant and works offline. The data is Oregon State University’s PRISM file for the 2023 USDA map. A script in `scripts/` packs it, at an estimated 250 KB or less.

Its terms allow this with credit ([suggestions.md](../../decisions/suggestions.md)). The credit goes in the README, the website’s Help page and beside the data file.

ZIP code entry is one shared component, `ZoneForm`, which takes its title and button text from the screen using it. The first-use sheet and Settings use it now. Edit garden uses it once each garden has its own ZIP code. Screens read the ZIP code and zone through one small class, so accounts can move them to the garden by changing one place.

## Screens

Every screen follows the approved design. View models get suggestions through a new `TimingSuggestions` class, which owns the lookup, the request and saving the result.

| Screen | Change | State it needs |
| --- | --- | --- |
| Map tray | “No harvest date yet” and Suggest timing, for a growing or planned crop with no harvest date | `SuggestionState`: Hidden, Ready, Loading or Failed with a reason |
| Planting details | Suggest timing under the reminders until answered, then the Fertilize offer if that reminder is off | The same, plus the offer’s first date and repeat |
| First-use sheet | ZIP code, the zone found, Change zone, Get suggestions | `ZoneFormState`: ZIP text, zone, whether the ZIP is unknown |
| Edit reminder | “Suggested for zone 7b” and Use suggested timing | The saved suggestion for this planting |
| Settings | Timing suggestions switch and Your zone. The zone row hides when the switch is off | `suggestionsOn`, `zipCode`, `zone` |
| To do | “Add a harvest date for…” opens the planting | None |

The button is hidden when the switch is off and on crops she is harvesting or has cleared.

**iPhone.** All of this is shared code. The iPhone needs only its own network engine and the migration hookup, plus new steps in the screenshot tour. The phone PRs start after the iPhone fixes reach `main`.

**Web client.** The app uses Ktor (3.6.3 is the newest release), with Android’s built-in connection code and Apple’s on iPhone. The builder confirms it works with our Kotlin version first.

## Privacy

**What leaves the phone.** Crop, variety, planting method, zone and a random phone ID go to our server. Claude gets the same without the phone ID. The server doesn’t store internet addresses or log what was asked. Her ZIP code stays on her phone until accounts save it for her.

**ML Kit usage reports.** Google’s packet-scanning library tries to send usage reports to Google. The internet permission would let them out, so we block them.

The fix removes the sending service from the Android manifest ([scanning.md](../../decisions/scanning.md)). The builder must record the app’s network traffic during scans to prove it works, and a test keeps the service out. If reports still get through, we disclose them in the policy and the Play form. The iPhone uses Apple’s text reader and isn’t affected.

**Text that changes at release.** The privacy policy, the Play Data safety form, and the website’s Help, AI and home pages now say the app doesn’t go online. The copywriter reviews the new text before Justin sees it. The website publishes on merge to `main`, so these changes merge with the release.

## Accuracy retest

The prompt has to change, so the test runs again before any phone work. It costs a few cents.

- “Started indoors” comes out of the prompt.
- “Planted” now has to cover garlic cloves, onion sets, seed potatoes and crowns. The first test only covered seedlings and crowns.
- Every case so far was in zone 7. The new set adds a cold zone (4) and a warm one (9).

The bar is Justin’s: 90% for each type, and no harvest off by more than a third. If a type or zone misses it after prompt fixes, he gets the numbers and decides. The test moves to `server/accuracy/` and runs only when someone starts it.

## Tests

| Area | What is tested |
| --- | --- |
| Server | Saved and new answers, not a crop, odd numbers, refusals and cut-off replies, both daily limits, day change, bad requests, concurrent requests. Claude is faked, so tests cost nothing |
| Usage page | Refused without a valid pass, and never served from the `api` address. Totals, month change, and a month with no usage |
| Migration | Version 8 to 9 on both phones, with a full garden and an empty one |
| Timing rules | Each rule above for Sown and Planted, growing and planned, plus Undo |
| Zone lookup | Known ZIP codes in each region, leading zeros, an unknown ZIP code |
| Web client | Each reply, offline, timeout, leaving mid-request |
| Screens | First use with no zone, loading, each error, no harvest date, Fertilize offer, switch off, largest text size |
| Manifest | Internet permission present, ML Kit’s sender absent |

## Build order

All keys and text are in [strings.md](design/strings.md).

| PR | Contents | Main files | Traps |
| --- | --- | --- | --- |
| 1. Server | Timing endpoint, limits, database, usage page, deploys, accuracy retest | `server/`, `.github/workflows/server.yml`, `docs/decisions/server.md` | Access must cover only the `usage` address. The API can’t be reachable at a `workers.dev` address. A deploy must not erase the dashboard secrets. The retest passes before PR 2 starts |
| 2. Phone data | Version 9 and its migration, zone table, web client, timing rules, manifest, ML Kit proof | `shared/…/data/`, `shared/…/data/timing/`, `scripts/`, `app/src/main/AndroidManifest.xml` | Undo has to carry the new fields. `withPacketDays` must treat an untouched suggestion as replaceable. A missing web engine on iPhone fails only when the app runs |
| 3. Screens and wrap-up | Every screen above, iPhone tour steps, README, release notes draft, privacy and website text | `shared/…/ui/planting/`, `ui/yard/`, `ui/reminders/`, `ui/settings/`, `ui/todo/`, `ui/components/ZoneForm.kt`, `strings.xml`, `site/` | The tray must still fit at the largest text size. Keep loading state outside the sheet so she can leave |

PR 1 needs no app code and can start now. PRs 2 and 3 wait for the iPhone fixes. PR 2 also fixes the known flaky test in `HistoryDetailsViewModelTest` and adds Suggestion, Zone and Phone ID to the glossary.

The finished feature then gets its phone check and designer sign-off, and merges to `main` with Justin’s OK. That deploys the live server, he does setup step 3, and we release after one real suggestion works.
