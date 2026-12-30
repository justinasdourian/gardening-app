# Tech spec: Accounts server

Status: Approved (Justin, 2026-12-28) · Owner: Justin · [Review doc](https://claude.ai/artifact/4StL2ZThbJMqq4YwokQi21)

The server side of accounts and online storage: it checks who is asking, saves gardens, keeps 30 days of history, keeps deleted items recoverable and deletes an account on request. It extends the Worker that [crop timing](../../shipped/crop-timing/tech-spec.md) sets up. The phone side is in the [accounts spec](../accounts/tech-spec.md), and the product is in the [PRD](../accounts/prd.md).

## How the parts fit

- **The phone** holds a full copy of the garden, works with no signal and sends only what changed. The server’s copy is the one every phone follows.
- **Firebase** signs her in with Google and holds her email address. The phone gets a signed token from it.
- **Our server** gets the token with each change. It checks it against Google’s [public keys](https://firebase.google.com/docs/auth/admin/verify-id-tokens), so it holds no Firebase secret, and knows her by an ID, never an email.
- **Crop timing** runs in the same Worker and works without an account.

## Shared with crop timing

Both features run in one Cloudflare Worker, `heirloom-api`, separate from the website’s. Its code is TypeScript in `server/`.

| Piece | Set up by | Notes |
| --- | --- | --- |
| Worker, address and deploy workflow | Crop timing | Public address is `api.heirloomgarden.app`. Every path starts with `/v1` |
| Test copy (`heirloom-api-dev`) | Crop timing | Debug builds use it, so testing never touches real gardens |
| App’s internet permission and web client (Ktor) | Crop timing | Accounts adds the token to each request |
| D1 database | Crop timing | Crop timing creates it for its saved answers and usage |
| Token check | Accounts | Required for accounts and gardens. Optional for crop timing, so suggestions work without an account |

Both features use one random phone ID. Once she signs in, her suggestions count toward her account.

## Tables in D1

| Table | Holds |
| --- | --- |
| `accounts` | Our account ID, Firebase’s ID and the created date |
| `collections` | A set of records saved together: a garden, her seeds, or her settings. Holds its ID, kind, format version, latest change number and last saved time |
| `memberships` | Which accounts belong to which collections, and the role. In 2.0 every row says `owner` |
| `devices` | Phone ID, model name, its account if it has one, and whether it’s the active phone |
| `records` | One row per item, such as a bed, planting, harvest or packet: its collection, kind, permanent ID, contents as JSON, change number, deleted or not |
| `record_history` | The earlier contents of each changed record, kept 30 days. A deleted record’s last contents stay until the account is deleted |
| `usage` | One row per person per day: suggestions, tokens and cost |

**Each garden is its own collection.** Seeds (crops and packets) are another, and settings (app settings and reminder timings) a third. Sharing a garden later means giving someone access to one collection and nothing else. A planting is saved with its crop’s name, so a garden makes sense without her seed list. Its links to a packet or a saved reminder are optional.

**Records are stored as JSON, not as copies of the app’s tables.** The app can add a field without a server change, and phones on different versions can share one server. The server checks who is asking, sizes and kinds, but doesn’t interpret a planting. Rejected: matching tables, because every app update would need a server update at the same moment.

**Our own history replaces Cloudflare’s for fixing one garden.** Cloudflare’s [Time Travel](https://developers.cloudflare.com/d1/platform/limits/index.md) restores the whole database, so using it for one gardener would undo everyone else’s changes. `record_history` lets us undo one garden for 30 days on either plan. Time Travel remains the fallback if we damage the whole database.

**Deleted items stay recoverable** (Justin, 2026-12-29). When she deletes something, its row in `records` stays, marked deleted, and `record_history` keeps what it last held for as long as she has the account. To bring one back, we save those contents again as a new change, and her phone picks it up. There’s no button for it in the app. If she asks us to erase one item for good, we erase its contents from both tables by hand and leave it marked deleted, so an old phone can’t send it back.

## Requests

| Request | Does |
| --- | --- |
| `GET /v1/account` | Returns her account, the active phone, and each collection’s last change and last save. Says so if there’s no account, and never creates one |
| `POST /v1/account/activate` | Makes this phone the active one for all her gardens. Creates the account if she has none, and says whether it did |
| `POST /v1/collections` | Starts a collection for a first upload. It stays hidden until the upload finishes |
| `POST /v1/changes` | Saves changed records in one transaction, across collections, and returns the new change numbers |
| `GET /v1/collections/{id}/records` | Returns a collection in pages |
| `DELETE /v1/account` | Deletes everything we hold, if she signed in within the last 5 minutes |

A save from a phone that isn’t active is refused, with the name of the phone that is. So is a save based on an older version of a record than the server has, which happens if we undo a bad save online. The app then downloads the online version and merges, as the [accounts spec](../accounts/tech-spec.md) describes. Repeating a save after a dropped connection changes nothing.

**What a phone gives up.** When a phone [catches up](../accounts/tech-spec.md), some of its unsaved changes can lose to the online copy. It sends those in `POST /v1/changes` marked `isLeftOut`, before it changes anything on the phone. The server keeps their contents in `record_history` and nowhere else: a row in `records` would read as a deletion, and the phone would delete what it still has. They stay for as long as the record isn't live in a garden, and don't count toward the record limit. Sending the same one twice adds nothing.

**Limits per account:** 20,000 records, 32 KB a record and 120 requests a minute. A save holds up to 200 records or 250 KB. A download page holds up to 500 records or about 250 KB. A bed that moves to another garden is added there and removed from the old one in the same request, even if that request has to start early.

## When the free plan runs out

**The size of a garden doesn’t matter.** Cloudflare’s free plan allows [10 ms of computing time per request](https://developers.cloudflare.com/workers/platform/limits/), so what counts is the size of each request. It lets a server go over now and then, but stops one that does so regularly. On 2026-12-30, the slowest requests on the test copy took about 19 ms, most likely its saves of 500 records. The server was sending the records to the database with each of 7 statements. Now it sends them once, and a save holds 200.

| Request | Before | After |
| --- | --- | --- |
| Save of 500 records | 9.3 ms | Not allowed |
| Save of 200 records | 5.0 ms | 1.8 ms |
| Save of one change | 2.8 ms | 0.9 ms |
| Save of 200, first request on a freshly started server | 9.2 ms | 6.0 ms |
| Download of 500 records | 2.2 ms | 1.6 ms |

These are medians from a local copy of the server. Cloudflare’s reading of 19 ms suggests its times run 1.5 to 2 times higher. So we expect 3 to 4 ms for a full save, and 9 to 12 ms when it’s the first request on a fresh server, which is rare enough for the free plan. To be confirmed on the test copy’s CPU chart after accounts PR 6.

**The number of gardeners does matter.** The free plan also allows [100,000 rows written and 5 million read a day](https://developers.cloudflare.com/d1/platform/pricing/), 100,000 requests a day and 500 MB per database. Each new record writes 2 rows, counting its index. So about 50 new gardeners a day can bring 1,000 records each, and roughly 500 such gardeners fit. A garden of 8,400 records uses 17% of one day’s writes when it’s first saved. A small edit reads about 40 rows, whatever the garden’s size.

Past a daily limit, saves fail until midnight UTC, and the app keeps the changes and tries again. We should move to the $5 plan when any limit reaches half, or before promoting the app widely. Switching needs no app change.

## Usage and cost per person

Every suggestion is counted against the person who asked for it, so Justin can see what each one costs before deciding on limits or subscriptions.

- **What we record.** For each person and day: suggestions asked for, how many needed a new answer, how many were stopped by the daily limit, tokens used, and cost. The server works out the cost from the token counts Claude returns. A suggestion we already had an answer for costs nothing.
- **With an account,** usage belongs to the account, across all her phones.
- **Without one,** usage belongs to the phone. When she signs in, that phone’s past usage moves to her account. Reinstalling the app starts a new phone ID, so someone without an account can be counted twice. After 12 months, usage with no account is added to a total with no ID.
- **The daily limit** of $0.01 a person reads the same rows. Crop timing also has a limit of $0.50 a day for everyone together. Both are server settings, so changing them needs no app update. Subscriptions would need Google Play and App Store billing, and their own PRD.
- **Saving gardens** has no cost per person until we pass a plan’s limits. We show each account’s saved records, so he can see who uses the most space.

**Where he sees it.** A private page at `usage.heirloomgarden.app` lists everyone for the month he picks, most expensive first: suggestions, cost this month, total cost, saved records and last active day. Totals and the average per person sit on top, and he can download it as a spreadsheet file. He signs in through [Cloudflare Access](https://developers.cloudflare.com/workers/configuration/cloudflare-access/), which is [free for up to 50 users](https://www.cloudflare.com/plans/sase-zero-trust.md), and only his email address is let in. The page shows each account’s Firebase ID, or “No account” with the phone ID, and never an email. To see who an account belongs to, look up its ID in Firebase. The Claude Console still shows the actual bill.

**Who builds what.** Crop timing sets up the database, the `devices` and `usage` tables, the daily limit and the page, so he can watch costs from its first release. Accounts adds the link from phone to account, and saved records.

Rejected: a report from GitHub Actions, because the repo is public and so are its logs.

## Room for shared gardens

- **Several people in one garden:** add `memberships` rows for that garden with other roles, and let each person have an active phone.
- **Each person’s own seeds:** crop names travel with the plantings, so another phone can match them to its own crop list.
- **Two people changing the same thing:** the merge for one person’s two phones is the starting point. Rules for two people editing at once belong in the sharing PRD.
- **For that PRD:** does a household share its seeds too? The storage allows either.

## Deleting an account

1. The request needs a sign-in from the last 5 minutes. Only the active phone can delete, so an old phone signs in first. The web page has no phone and can delete, and so can an app too old to save.
2. The server erases the account, gardens, history, items she deleted earlier and phones at once. This is a real delete, not a soft one. Her usage is added to a total with no ID, so monthly costs still add up.
3. Cloudflare’s recovery copies last [7 days](https://developers.cloudflare.com/d1/platform/limits/index.md) on the free plan and 30 on the $5 plan.

The phone then deletes the Firebase user.

Both stores require this. Google Play says that when an account is deleted, its data must be deleted too, and that [deactivating or freezing the account doesn’t count](https://support.google.com/googleplay/android-developer/answer/10144311?hl=en). Apple requires deleting [the entire account record and the personal data with it](https://developer.apple.com/support/offering-account-deletion-in-your-app), and says offering only to deactivate is insufficient. Each allows keeping data for legal reasons, and Google also for security and fraud prevention, if the policy says so. Being able to undo isn’t one of those reasons. Checked 2026-12-29.

## Protections

- Every request checks that the account belongs to the collection it names. Tests cover each request with someone else’s ID.
- Server logs leave out record contents, tokens and emails.
- The repo is public. Firebase’s app config files can be public, but we restrict their keys to our apps. We never create a Firebase service key.

## Test plan

- **Server:** every request with no token, an expired token, someone else’s garden, an inactive phone, a repeated save and an oversized save. Deleting an account leaves no rows in any table, including for items deleted earlier. A deleted record’s last contents outlive the 30 days, and older versions don’t.
- **Usage:** a new answer, a repeated one and a stopped one, with and without an account. Signing in moves the phone’s usage once, even if the request repeats. The usage page refuses anyone but Justin.

## Build PR

One PR into the accounts feature branch, once crop timing’s server PR is in its own feature branch and merged across. It needs no setup from Justin. The line count is an estimate and leaves out tests.

| PR | What it delivers | Files | Lines |
| --- | --- | --- | --- |
| **1. Server** | Token check, accounts, collections, saving, history, deletion, usage by account | `server/src/auth.ts`, `accounts.ts`, `collections.ts`, `records.ts`, `cleanup.ts`; `server/migrations/`; `server/wrangler.jsonc`; tests; `server/README.md`; `docs/decisions/server.md` | 1,300 |

### Traps for the builder

- The server gets 10 ms of computing time per request on the free plan. Send a save’s records to the database once, through `incoming_save`, and let every statement read them from there.
- `GET /v1/account` never creates an account. Otherwise a deleted account would come back the next time another phone was opened.
- The daily tidy-up forgets phones not seen for 12 months. It must skip phones that belong to an account, or a gardener who takes a year off is signed out for no reason.
- The delete page calls `GET` and `DELETE /v1/account` from the browser. Allow `https://heirloomgarden.app` on those two requests only.
- One test copy serves every branch. The accounts branch publishes it now that crop timing is on `main`.
- Moving a phone’s usage to an account happens once, even if the request repeats.
