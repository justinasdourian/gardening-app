# Server decisions

The app's online service, `heirloom-api`, shared by crop timing suggestions and accounts. Newest first. Other areas: [decisions index](README.md).

## 2026-12-29: Server build

- **The test copy is at `api-dev.heirloomgarden.app`,** so neither copy has a `workers.dev` address.
- **The accuracy test runs the server's own request code,** so it tests what ships. Rejected: keeping the Python script, which copied the prompt and the checks. It starts from a `run-accuracy` label on a pull request, because a manual workflow button only appears once the workflow is on `main`.
- **The deploy finds or creates each database by name,** so no database ID is kept in the repo.
- **The connection limit uses Cloudflare's rate limiting binding,** which counts per location without storing addresses.

## 2026-12-28: Storing gardens

Approved in the [accounts server spec](../in-progress/accounts-server/tech-spec.md). Not built yet. Why Firebase handles sign-in is in [accounts.md](accounts.md).

- **Records are stored as JSON.** The app can add a field without a server change, and phones on different versions share one server. Rejected: tables that match the app's, because every app update would need a server update at the same moment.
- **A garden, her seeds and her settings are separate collections,** each with its own list of who can open it. Sharing one garden later gives access to nothing else.
- **We keep our own 30 days of changes.** Rejected: relying on Cloudflare's [Time Travel](https://developers.cloudflare.com/d1/platform/limits/), which restores the whole database and would undo everyone else's changes.
- **Reading an account never creates one,** so a phone opened after she deletes her account can't bring it back.

## 2026-12-28: Shape of the server

Approved in the [crop timing tech spec](../in-progress/crop-timing/tech-spec.md). Built in [`server/`](../../server/README.md).

- **One Cloudflare Worker and one D1 database** for every online feature, with a separate test copy for debug builds.
- **Saved answers are in D1.** Rejected: Cloudflare KV. Its free plan allows 1,000 writes a day where [D1's](https://developers.cloudflare.com/d1/platform/pricing/) allows 100,000, and it would be a second service to run.
- **The server owns the prompt and model,** so answers improve without an app update. A new prompt version ignores old saved answers.
- **A daily limit for everyone, $0.50, beside the $0.01 per person.** Phone IDs are random, so a script could invent new ones and spend the month's $5. Checking that requests come from a real copy of the app (Play Integrity) can follow once the Play listing is live.
- **The usage page sits behind Cloudflare Access and checks its signed pass itself,** so a mistake in the Access setup can't expose it. Access covers only the `usage` address, never `api`. Rejected: a report in GitHub Actions, whose logs are public.
