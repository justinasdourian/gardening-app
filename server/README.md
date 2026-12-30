# heirloom-api

The app's online service: a Cloudflare Worker with a D1 database. [Why it's built this way](../docs/decisions/server.md).

| Address | Copy | Deployed from |
| --- | --- | --- |
| `api.heirloomgarden.app` | Live | `main` |
| `usage.heirloomgarden.app` | Live, the private usage page | `main` |
| `api-dev.heirloomgarden.app` | Test, for debug builds | The accounts feature branch |

Accounts run only on the test copy until the accounts branch merges to `main`. Every account request answers 503 if `FIREBASE_PROJECT_ID` is empty in `wrangler.jsonc`.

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
| `GET /v1/account` | | `accountId`, `activePhone` (`model`, `isThisPhone`) or null, and `collections` (`id`, `kind`, `formatVersion`, `lastChange`, `lastSavedAt`) |
| `POST /v1/account/activate` | `{"model":"Pixel 9"}`, which may be empty | `accountId`, `isNew` |
| `DELETE /v1/account` | | 204 |
| `POST /v1/collections` | `{"id":"a UUID","kind":"garden","formatVersion":1}`, with `kind` `garden`, `seeds` or `settings` | `id` and `lastChange`, which is 0 for a new one |
| `POST /v1/changes` | See below | `saved`: each record's `collection`, `id` and new `change` |
| `GET /v1/collections/{id}/records?after=0` | | `collection`, `records` (`id`, `kind`, `change`, `contents`) and `next`, the `after` of the next page or null |

```json
{ "collections": [ { "id": "a UUID", "formatVersion": 1, "isComplete": true,
  "records": [ { "id": "1f0c…", "kind": "bed", "base": 0, "contents": { "name": "A" } } ] } ] }
```

`base` is the record's `change` as the phone last saw it, or 0 for a new one. `contents` is null for a deleted record. A collection stays hidden until a save says `isComplete`. A save is all or nothing, holds at most 200 records and 250 KB, and each record at most 32 KB.

With `"isLeftOut": true` the records are what a phone gives up when it catches up: their contents are kept in history and never put in a garden, whatever their `base`. A record the collection never had is added already deleted. Sending the same one twice adds nothing.

| Status | `error` | Means |
| --- | --- | --- |
| 400 | `bad_request` | The request isn't shaped like the ones above |
| 401 | `sign_in_required` | No token, or a bad or expired one |
| 403 | `sign_in_again` | Deleting needs a sign-in from the last 5 minutes |
| 404 | `no_account`, `not_found` | No account yet, or no such collection of hers |
| 409 | `not_active` | Another phone is active. `activePhone` is its model |
| 409 | `old_version` | `records` lists what changed online since `base`. Download and merge |
| 409 | `newer_format` | A newer app saved this collection |
| 409 | `already_exists` | She has seeds or settings already, under `id` |
| 409 | `too_many_records` | Past 20,000 records |
| 413 | `too_large` | Past a size limit above |
| 429 | `too_many_requests` | Past 120 requests a minute |
| 503 | `unavailable` | Try again later |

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
