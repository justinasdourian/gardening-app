# heirloom-api

The app's online service: a Cloudflare Worker with a D1 database. [Why it's built this way](../docs/decisions/server.md).

| Address | Copy | Deployed from |
| --- | --- | --- |
| `api.heirloomgarden.app` | Live | `main` |
| `usage.heirloomgarden.app` | Live, the private usage page | `main` |
| `api-dev.heirloomgarden.app` | Test, for debug builds | The crop timing feature branch |

## The request

`POST /v1/timing` with exactly these fields:

```json
{ "crop": "Tomato", "variety": "Sungold", "sowing": "planted", "zone": 7, "phoneId": "a UUID" }
```

`variety` may be empty, null or left out. `sowing` is `sown` or `planted`. `zone` is the number without its letter.

| Status | Body |
| --- | --- |
| 200 | `daysToHarvest`, `thinAtDays`, `fertilizeStartDays`, `fertilizeEveryDays`; the last three may be null |
| 400 | `{"error":"bad_request"}` |
| 422 | `{"error":"not_a_crop"}` |
| 429 | `{"error":"daily_limit"}` |
| 503 | `{"error":"unavailable"}` |

## Working on it

```
npm ci
npm test            # Claude is faked, so tests cost nothing
npm run typecheck
```

To run the accuracy test, add the label `run-accuracy` to a pull request. Do this after any change to the prompt, model or effort, and raise `PROMPT_VERSION` in `src/prompt.ts` with it.

## Settings

The daily limits and the requests-per-minute limit are in `wrangler.jsonc`. The $5 monthly cap is in the Claude Console.

The live copy has three secrets, added in Cloudflare and never in the repo: `ANTHROPIC_API_KEY`, `ACCESS_TEAM` and `ACCESS_AUDIENCE`. Deploys keep them.
