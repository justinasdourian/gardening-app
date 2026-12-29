# heirloom-api

The app's online service: a Cloudflare Worker with a D1 database. [Why it's built this way](../docs/decisions/server.md).

| Address | Copy | Deployed from |
| --- | --- | --- |
| `api.heirloomgarden.app` | Live | `main` |
| `usage.heirloomgarden.app` | Live, the private usage page | `main` |
| `api-dev.heirloomgarden.app` | Test, for debug builds | The crop timing feature branch |

Accounts aren't deployed yet, and every account request answers 503 until `FIREBASE_PROJECT_ID` is set in `wrangler.jsonc`.

## Suggestions

`POST /v1/timing` with exactly these fields:

```json
{ "crop": "Tomato", "variety": "Sungold", "sowing": "planted", "zone": 7, "phoneId": "a UUID" }
```

A Firebase token is optional here. A valid one counts the suggestion toward the account, and anything else toward the phone.

`variety` may be empty, null or left out. `sowing` is `sown` or `planted`. `zone` is the number without its letter.

| Status | Body |
| --- | --- |
| 200 | `daysToHarvest`, `thinAtDays`, `fertilizeStartDays`, `fertilizeEveryDays`; the last three may be null |
| 400 | `{"error":"bad_request"}` |
| 422 | `{"error":"not_a_crop"}` |
| 429 | `{"error":"daily_limit"}` |
| 503 | `{"error":"unavailable"}` |

## Accounts and saving

Each request needs `Authorization: Bearer <Firebase ID token>`. The app also sends `Phone-Id: <UUID>`, and the website doesn't.

| Request | Body | Answer |
| --- | --- | --- |
| `GET /v1/account` | | `accountId`, `activePhone` (`model`, `isThisPhone`) or null, and `collections` (`id`, `kind`, `formatVersion`, `lastChange`, `lastSavedAt`, `records`). A shared one adds `role`, `householdId` and `sharedBy`, and a copy adds `role: "copy"` and `copyOf` |
| `POST /v1/account/activate` | `{"model":"Pixel 9"}`, which may be empty | `accountId`, `isNew` |
| `DELETE /v1/account` | Nothing, or `{"nextOwner":"a member ID"}` | 204 |
| `DELETE /v1/collections/{id}` | | 204. Only for a copy, once the phone has saved it as her own |
| `POST /v1/collections` | `{"id":"a UUID","kind":"garden","formatVersion":1}`, with `kind` `garden`, `seeds` or `settings` | `id` |
| `POST /v1/changes` | See below | `saved`: each record's `collection`, `id` and new `change` |
| `GET /v1/collections/{id}/records?after=0` | | `collection`, `records` (`id`, `kind`, `change`, `contents`, and `changedBy` in a shared one) and `next`, the `after` of the next page or null |

```json
{ "collections": [ { "id": "a UUID", "formatVersion": 1, "isComplete": true,
  "records": [ { "id": "1f0c…", "kind": "bed", "base": 0, "contents": { "name": "A" } } ] } ] }
```

`base` is the record's `change` as the phone last saw it, or 0 for a new one. `contents` is null for a deleted record. A collection stays hidden until a save says `isComplete`. A save is all or nothing, holds at most 500 records (2,000 if any is in a shared collection) and 1 MB, and each record at most 32 KB. `saved` comes with `collections` (`id`, `lastChange`) for the shared ones listed: what the phone has now seen. That's the collection's latest if this save changed something shared, and otherwise the `seen` it sent, so a repeated save never counts someone else's change as seen. One listed without `seen` is left out. Keep `lastChange`, not the `change` numbers in `saved`, and download everything after it. A save raises `formatVersion` only on collections it changes or completes.

| Status | `error` | Means |
| --- | --- | --- |
| 400 | `bad_request` | The request isn't shaped like the ones above |
| 401 | `sign_in_required` | No token, or a bad or expired one |
| 403 | `sign_in_again` | Deleting needs a sign-in from the last 5 minutes |
| 403 | `owner_only` | Only the household's owner may do that, including removing a shared garden or changing its `garden` record's `kind` |
| 409 | `behind` | Something shared changed. `collections` lists each one the phone hasn't seen all of (`id`, `lastChange`). Catch up and try again |
| 404 | `no_account`, `not_found` | No account yet, or no such collection of hers |
| 409 | `not_active` | Another phone is active. `activePhone` is its model |
| 409 | `old_version` | `records` lists what changed online since `base`. Download and merge |
| 409 | `newer_format` | A newer app saved this collection |
| 409 | `already_exists` | She has seeds or settings already, under `id` |
| 409 | `too_many_records` | Past 20,000 records of her own, or 20,000 in the household |
| 413 | `too_large` | Past a size limit above |
| 429 | `too_many_requests` | Past 60 requests a minute |
| 503 | `unavailable` | Try again later |

## Households

[What it does](../docs/in-progress/shared-gardens/prd.md) and [the server spec](../docs/in-progress/shared-gardens-server/tech-spec.md). Every request needs the token, and all but the two marked also need the account's active phone.

| Request | Body | Answer |
| --- | --- | --- |
| `GET /v1/household` (no phone needed) | | The household, below. 404 `no_household` |
| `POST /v1/household` | `{"name":"Tess"}` | The household |
| `DELETE /v1/household` | | 204, once one person is left |
| `PATCH /v1/household/me` | `{"name":"Tess"}` | 204 |
| `POST /v1/household/owner` | `{"memberId":"…"}` | 204 |
| `DELETE /v1/household/members/{memberId}` | Nothing, or `{"nextOwner":"…"}` when the owner leaves | 204. She leaves, or the owner removes someone |
| `POST /v1/household/gardens` | `{"id":"a collection ID"}` | 204 |
| `DELETE /v1/household/gardens/{id}` | | 204. Stops sharing |
| `POST /v1/household/invitations` | | `id`, `code`, `createdAt`, `expiresAt` |
| `DELETE /v1/household/invitations/{id}` | | 204 |
| `POST /v1/invitations/preview` (no phone or account needed) | `{"code":"…"}` | `owner`, `people`, `gardens`, `seeds` |
| `POST /v1/invitations/join` | `{"code":"…","name":"Sam"}` | The household |

The household is `id`, `memberId` (hers), `members` (`id`, `name`, `role`, `joinedAt`, `hasLeft`), `collections` (`id`, `kind`, `formatVersion`, `lastChange`, `sharedBy`) and, for the owner, `invitations` (`id`, `code`, `createdAt`, `expiresAt`). `name` is null once that person deletes their account. Names are up to 30 characters, and unique in the household whatever the capitals. Repeating a request after a dropped connection is safe, except that a new invitation makes another one. Repeating `DELETE` on a member who has left answers 204. A 503 means something changed as the request arrived, so try again.

| Status | `error` | Means |
| --- | --- | --- |
| 403 | `owner_only` | Only the owner may do that |
| 409 | `in_household` | She's in a household already |
| 409 | `name_taken` | Someone in it has that name |
| 409 | `household_full` | It has 10 people |
| 409 | `not_alone` | Others are still in it |
| 409 | `last_member` | Nobody would be left. End the household instead |
| 409 | `too_many_invitations` | 10 are unused |
| 410 | `invitation_gone` | The link is damaged, expired, used or canceled, the household ended, or it was made before this person left or was removed |

A link is canceled when whoever made it leaves, is removed or deletes their account.

### What a phone has to do

- **Saving.** A save that changes anything shared lists every collection in the household with `seen`, the last change it has downloaded, even those with no records to save. Shared collections use `formatVersion` 2.
- **Joining.** Joining sets her own seed list aside, so add the packets she chose to the household's. A seeds `POST /v1/collections` answers `already_exists` with its ID.
- **Copies.** `GET /v1/account` lists them. Their records keep the original IDs. Save each one as a new collection with new IDs, then `DELETE` the copy. A 404 on a shared collection means she has lost access: look here.

### Fields the server reads

Everything else in a record is stored and returned untouched. [test/sample-garden.json](test/sample-garden.json) is the example, and the phone's tests must read the same file.

| `kind` | Fields |
| --- | --- |
| `garden` | `name`, `removedDate` (only the owner may change it, or delete the record) |
| `bed` | `name`, `rowCount`, `columnCount`, `yardX`, `yardY`, `quarterTurns`, `archivedDate` |
| `planting` | `bedId` (the bed's record ID), `cropName`, `variety`, `areaLeft`, `areaTop`, `areaWidth`, `areaHeight`, `sowing`, `plantCount`, `isPlanned`, `removedDate` |
| `crop` | `name` |
| `packet` | `cropId` (the crop's record ID), `variety`, `year` |

## Working on it

```
npm ci
npm test            # Claude is faked, so tests cost nothing
npm run typecheck
```

To run the accuracy test, add the label `run-accuracy` to a pull request. Do this after any change to the prompt, model or effort, and raise `PROMPT_VERSION` in `src/prompt.ts` with it.

## Settings

The daily limits, the requests-per-minute limits and `FIREBASE_PROJECT_ID` are in `wrangler.jsonc`. The $5 monthly cap is in the Claude Console.

The live copy has three secrets, added in Cloudflare and never in the repo: `ANTHROPIC_API_KEY`, `ACCESS_TEAM` and `ACCESS_AUDIENCE`. Deploys keep them.

The first deploy of each copy also makes `INVITE_SECRET`, which signs invitation links. Replacing it breaks every open invitation.
