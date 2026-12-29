# Server decisions

The app's online service, `heirloom-api`, shared by crop timing suggestions and accounts. Newest first. Other areas: [decisions index](README.md).

## 2026-12-29: Shared gardens server build

- **A frozen copy keeps its record IDs, and each phone gives them new ones** when it saves the copy as its own. Records point at each other by ID, which the server doesn't read. Rejected: rewriting them on the server.
- **A membership can be `released`:** a joiner's own seed list, or a copy the phone has saved. Nothing shows it to her, and it's erased with her account. Rejected: deleting it, which would break the soft delete.
- **`DELETE /v1/collections/{id}` releases a copy,** so a phone isn't offered it again. The approved spec had no request for this.
- **Deleting an account erases only what nobody else holds,** so a household's data goes with its last member.
- **A save that changes anything shared lists the whole household.** One left out counts as unseen, which catches a garden shared since the phone last looked.
- **A save that changes nothing isn't refused as behind,** so a retry after a dropped connection succeeds.
- **The statements that write are a fixed number,** because a Worker may only run 50 queries a request.

## 2026-12-29: Deleted items stay recoverable

Justin's call. When someone with an account deletes something, the server keeps what it last held until she deletes her account, so we could bring it back by hand. Before, it was gone after 30 days.

- **Only the last version is kept past 30 days,** in `record_history`. Rejected: keeping every version, which grows with each edit.
- **Deleting the account erases everything,** because Google Play and the App Store both require it.
- **The cost:** the privacy policy has to say deleted items are kept, and we erase one by hand if she asks.

## 2026-12-29: Accounts build

- **The phone picks each collection's ID,** a new UUID, so starting one twice after a dropped connection is harmless. Rejected: the server picking it, which would leave a second empty collection behind.
- **A repeated save is recognized by its contents.** A record that already holds what was sent is left alone, whatever version it was based on. Rejected: a stored ID for each request, which is one more table to tidy.
- **Each change to a record takes its collection's next number,** so reading in pages is "everything after number N".
- **The database writes each page's JSON and unpacks each save's,** which keeps the Worker inside its 10 ms.
- **A first upload is finished by `isComplete` on a save,** and one left unfinished for 7 days is deleted.

## 2026-12-29: Server build

- **The test copy is at `api-dev.heirloomgarden.app`,** so neither copy has a `workers.dev` address.
- **The accuracy test runs the server's own request code,** so it tests what ships. Rejected: keeping the Python script, which copied the prompt and the checks. It starts from a `run-accuracy` label on a pull request, because a manual workflow button only appears once the workflow is on `main`.
- **The deploy finds or creates each database by name,** so no database ID is kept in the repo.
- **The connection limit uses Cloudflare's rate limiting binding,** which counts per location without storing addresses.

## 2026-12-28: Storing gardens

Approved in the [accounts server spec](../in-progress/accounts-server/tech-spec.md). The server is built. Why Firebase handles sign-in is in [accounts.md](accounts.md).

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
