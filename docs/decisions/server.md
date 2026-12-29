# Server decisions

The app's online service, `heirloom-api`, shared by crop timing suggestions and accounts. Newest first. Other areas: [decisions index](README.md).

## 2026-12-28: Shape of the server

Approved in the [crop timing tech spec](../in-progress/crop-timing/tech-spec.md). Not built yet.

- **One Cloudflare Worker and one D1 database** for every online feature, with a separate test copy for debug builds.
- **Saved answers are in D1.** Rejected: Cloudflare KV. Its free plan allows 1,000 writes a day where [D1's](https://developers.cloudflare.com/d1/platform/pricing/) allows 100,000, and it would be a second service to run.
- **The server owns the prompt and model,** so answers improve without an app update. A new prompt version ignores old saved answers.
- **A daily limit for everyone, $0.50, beside the $0.01 per person.** Phone IDs are random, so a script could invent new ones and spend the month's $5. Checking that requests come from a real copy of the app (Play Integrity) can follow once the Play listing is live.
- **The usage page sits behind Cloudflare Access and checks its signed pass itself,** so a mistake in the Access setup can't expose it. Access covers only the `usage` address, never `api`. Rejected: a report in GitHub Actions, whose logs are public.
