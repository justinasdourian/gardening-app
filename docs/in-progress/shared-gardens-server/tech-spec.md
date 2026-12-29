# Tech spec: Shared gardens server and build plan

Status: Approved (Justin, 2026-12-29) · Owner: Justin · [Review doc](https://claude.ai/artifact/754Mv4NTXHjhdKnWjrWrBL)

The server side of [shared gardens](../shared-gardens/tech-spec.md): households, invitations, frozen copies and safe account deletion. It extends the [accounts server](../accounts-server/tech-spec.md). The test plan and build plan here cover the phone too. The product is in the [PRD](../shared-gardens/prd.md).

## Invitations

**What someone with the link can see before joining**

|  | They see | They don’t see |
| --- | --- | --- |
| Link only, not signed in | That it’s an invitation to share a garden | Any names, or anything about the garden |
| Signed in, link still works | First names, each shared garden’s name and map with what’s growing or planned, and the crop, variety and year of each seed packet | Notes, harvests, reminders, history, ZIP code, how much seed is left, and email addresses |
| Link expired, used or canceled | That it doesn’t work anymore | Anything else |

So anyone the link is forwarded to can sign in and look. The server builds this preview itself, so a modified app can’t ask for more. Seed names are included because the app uses them to find possible duplicates. The larger risk is the wrong person joining: if the owner removes them, they keep a copy, ZIP code and notes included, as the PRD already accepts.

**When a link stops working.** The server checks each of these when someone opens a link and again when they join:

- 7 days have passed since the owner made it. Sending it again doesn’t extend that.
- Someone joined with it. Looking doesn’t use it up.
- The owner canceled it. Someone looking at the preview then can’t join.
- The household ended.
- Whoever made it left, was removed or deleted their account.
- The person using it left or was removed after it was made. Coming back takes a new invitation.

If ownership changes, the new owner sees the unused invitations and can cancel them. A household can have up to 10 unused at once.

**The link itself** ends in a long random code that can’t be guessed. We don’t store it, so a leak of our database wouldn’t reveal working links. The code sits after a # in the address, which browsers don’t send to websites. The invitation page won’t load Google Analytics, because that could pick it up.

## Copies and deleting

**Copies.** The server freezes one copy at that moment, however many people need it. Each phone turns it into a garden of its own the next time it’s opened. This works even if that phone was off for weeks. The phone gives a copy new record IDs as it saves it, so someone who rejoins doesn’t end up with two records claiming to be the same bed. The app tells them the next time they open it.

**Deleting an account.** Today the server erases every garden linked to an account. PR 1 changes that first, so shared gardens are erased only when the last person’s account goes. Someone who deletes the account on the website can’t pick a new owner, so whoever has been in the household longest takes over.

**Soft delete.** Whatever anyone deletes in a shared garden or the seed list stays recoverable by hand, as in 2.0, until the last person deletes their account.

## Tables

| Table | Change |
| --- | --- |
| `households` | New. ID, start date, end date |
| `household_members` | New. Member ID, account, name, owner or editor, date joined, date and time left. The database allows one current household per account, one owner per household and no repeated names |
| `household_invitations` | New. ID, who made it, and the dates it was made, expires, was used and was canceled |
| `collections` | Adds the household it belongs to, who shared it, and whether it’s a frozen copy |
| `memberships` | Unchanged shape. The role can now be owner, editor or copy. This stays the only place that decides who can open a garden |
| `records`, `record_history` | Add the member who made the change |

## Requests

| Request | Does |
| --- | --- |
| `GET /v1/household` | People, what’s shared and each latest change number. The owner also gets invitations. This is the 20-second check |
| `POST /v1/household`, `DELETE /v1/household` | Start one, or end it when only one person is left |
| `PATCH /v1/household/me` | Change her name |
| `POST /v1/household/invitations`, `DELETE /v1/household/invitations/{id}` | Invite, cancel |
| `POST /v1/invitations/preview`, `POST /v1/invitations/join` | Look, join. The code goes in the body, so it stays out of addresses and logs |
| `POST /v1/household/gardens`, `DELETE /v1/household/gardens/{id}` | Share a garden, stop sharing it |
| `POST /v1/household/owner` | Hand over ownership |
| `DELETE /v1/household/members/{id}` | Leave, or remove someone. An owner who leaves names the next one |
| `POST /v1/changes` | Adds the last change seen per garden, and a new refusal, `behind`. The answer moves what the phone has seen only when the save changed something shared, and the format version rises only on gardens the save changes or completes |
| `DELETE /v1/account` | Adds the next owner |

Records stay JSON the server mostly doesn’t read. There are two exceptions: the fields the preview shows, and the field that marks a garden removed, which only the owner may set. A test reads the same sample garden on the phone and the server, so a renamed field fails the build.

**Free plan.** Checking every 20 seconds is about 30 requests for 10 minutes in the app. Cloudflare allows [100,000 requests](https://developers.cloudflare.com/workers/platform/pricing/) and [100,000 rows written](https://developers.cloudflare.com/d1/platform/pricing/) a day. Freezing a copy of a 3,000-record garden writes roughly 9,000 of those rows, so the server freezes one copy for everyone instead of one each. The person’s phone then saves its own copy, which costs about the same again. This doesn’t change when we’d need the $5 plan.

## Changes to earlier work

| Change | Lands in | Why there |
| --- | --- | --- |
| Timing suggestions and Animations become rows in Settings that open their own page | Crop timing PR 3 | Those screens aren’t built yet, so they’re built once |
| Remove garden gets “Delete its history too” | Accounts PR 3 (several gardens) | It’s useful without a household, and that dialog isn’t built yet |
| Sign-out and delete-account messages gain lines for households, in the app and on the web page | Sharing PR 3 for the app, PR 5 for the web page | Nobody sees them until there are households |
| A notification switch for each garden | Sharing PR 5 | The design shows it to anyone with two gardens, but 2.0 doesn’t need to wait for it |

**Worth doing in accounts PR 4,** which isn’t built yet. Each is small now and means converting saved gardens later:

- Save each planting with its crop’s name. The accounts spec already says this.
- Keep a link to a packet or saved reminder the phone doesn’t recognize.
- Save the [personal choices](../shared-gardens/tech-spec.md#notifications-and-names) with her settings instead of the garden. This includes the sowing method the app remembers for each crop. Clear reminders can wait for the sharing build, because it also needs a new date.
- Leave out the date the app last asked how much seed is left. It only matters on that phone.

## Test plan

- **Two people at once:** every row of the [PRD’s](../shared-gardens/prd.md) conflict table, with two test phones and one server. Two plantings sent for the same ground at the same moment: exactly one is saved.
- **Dropped connections:** cut before the server saves, after it saves, and before the phone hears back. Then try again, with and without editing the form. Nothing is saved twice or lost.
- **The gate:** a test runs every function that changes data on a shared garden while offline and expects a refusal. A new function without a test fails the build.
- **Access:** each request as a stranger, a former member, an editor doing an owner’s job, and someone whose invitation just expired. The preview contains only the listed fields.
- **Invitations:** expired, used, canceled, damaged, full household, already in one, the owner’s own link, and two people joining with one link at the same moment.
- **Joining:** each combination of gardens and seeds, including none. Closing the app after each step and finishing later.
- **Leaving:** every row of the [leaving table](../shared-gardens/tech-spec.md#leaving-removing-and-ending), with the other phone off for the change. Rejoining afterward. Deleting an account never touches a garden someone else still has.
- **Personal choices:** one person’s switches change nothing on the other phone.
- **Mixed versions:** an older app edits a record with a field it doesn’t know, and the field survives.
- **Empty states:** a household of one with nothing shared, a shared garden with no beds, and a household with no seeds.
- **By hand, once, at the end:** the Pixel and an emulator with two Google accounts. Invitation to garden in under two minutes, a change showing up within a minute, and airplane mode.

## Build plan

**On `main` first:** all of version 2.0, which means the iPhone fixes, crop timing, and accounts with several gardens. Sharing changes how accounts save and delete, so it should start after 2.0 has been tested. Release 2.0 first too, so we see online saving work for one person before two people share a garden.

The five PRs merge into one feature branch in this order. Line counts are estimates and leave out tests and schema files.

| PR | What it delivers | Main files | Lines |
| --- | --- | --- | --- |
| **1. Server** | Households, invitations, preview, joining, copies, the up-to-date check, safe account deletion | `server/src/households.ts`, `invitations.ts`, `copies.ts`, `accounts.ts`, `collections.ts`, `records.ts`, `cleanup.ts`; `server/migrations/`; `server/scripts/deploy.mjs` | 1,500 |
| **2. Phone data** | Version 11, the gate, catching up, comparing edits, turning a frozen copy into her own garden. Nothing visible | `data/online/`, `data/*Repository.kt`, `data/UndoRepository.kt`, `data/entity/*`, `shared/schemas` | 1,700 |
| **3. Household** | Starting one, the Household page, “Your name” in Settings, inviting, sharing a garden, ownership, leaving, sign-out and delete messages | New `ui/household/`, `ui/settings/*`, `ui/gardens/*`, `ui/account/*` | 1,500 |
| **4. Joining** | Opening the link, the web page, Google Play hand-off, the joining steps, duplicate seeds | New `ui/joining/`, `data/SeedMatch.kt`, `ui/components/CropMatcher.kt`, `app/` manifest and link handling, `site/` | 1,600 |
| **5. Every day, and wrap-up** | Offline notices, Saving, banners, names, personal notifications, README, release notes, privacy and Help text | `ui/yard/*`, `ui/planting/*`, `ui/todo/*`, `ui/seeds/*`, `ui/notes/*`, `ui/history/*`, `notifications/*`, `site/copy.md`, `docs/` | 1,600 |

The phone check and designer sign-off run once, after PR 5. The iPhone app gets the same shared screens, but it can’t open invitation links yet, as in the design.

### Traps for the builders

- Never keep a database transaction open while waiting for the server. Undo the trial first. Let only one change run at a time until it’s applied, so row IDs from the trial are still free.
- The trial compares every record. Measure it on the Pixel with 5,000 records. If it takes over 100 ms, compare only the tables that changed.
- Changing her own usual reminders must never write to a shared garden. `ReminderSettings.setOn` and `updateSaved` do today.
- When a packet’s days to maturity change, each phone updates harvest dates in its own unshared gardens after it catches up.
- After a save, don’t count changes the phone hasn’t downloaded as seen.
- Renaming a crop can touch more than 500 records in one save. Allow 2,000 for a household, still within 1 MB.
- A bed moved into a shared garden needs its mover’s member ID filled in, or its old plantings show the name of whoever shared the garden.
- When someone deletes their account, the shared gardens left on their phone need new IDs before they can be saved to a new account.
- Invitation links open the app only if the website lists the fingerprint of the key that signed it. List our release key and [the Play one](https://developer.android.com/training/app-links/troubleshoot) if they differ. Debug builds need their own test address.
- The code in a link is signed with a secret the deploy script creates once. Replacing that secret breaks every open invitation.
- Website changes go live when they reach `main`, so the invitation page and new privacy text merge with the release.

### Before release

- **Justin:** approve the new privacy policy and update Play’s Data safety form. Both need to cover names, what household members see, and that shared records stay after someone deletes their account. The policy also says Heirloom is meant for people 13 and older, and the target age on Play has to match.
- **Play listing:** the Google Play hand-off can only be tested once Heirloom is on Play. Opening the link again works without it.
- **Children:** parents can [control which outside apps](https://support.google.com/families/answer/9204736?hl=en) a supervised Google account signs in to. We haven’t tested one.
