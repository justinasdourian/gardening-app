# Tech spec: Shared gardens

Status: Approved (Justin, 2026-12-29) · Owner: Justin · [Review doc](https://claude.ai/artifact/754Mv4NTXHjhdKnWjrWrBL)

A household is a list of people on our server, and a shared garden is one they can all open. The server accepts each change to it before any phone shows it as done. The build is five PRs on top of version 2.0.

This implements the [PRD](prd.md) and the approved [design](design/) ([canvas](https://claude.ai/artifact/EcUS1r6dvtw3F6NDRTuo9o)), and builds on the [accounts spec](../accounts/tech-spec.md). The app’s words are in [design/strings.md](design/strings.md). The [server spec](../shared-gardens-server/tech-spec.md) covers invitations, copies, tables and requests, and the [build plan](../shared-gardens-server/tech-spec.md#build-plan) for both.

## How it works

|  | Where it lives | Who can update it |
| --- | --- | --- |
| Shared gardens and the seed list | Server, with a copy on each phone to look at | Everyone in the household, online only |
| Who’s in the household, invitations and what’s shared | Server | The owner. Anyone can share a garden of their own or leave |
| Gardens that aren’t shared | Each person’s phone, saved online as in 2.0 | That person, with or without a connection |
| Settings, usual reminders and notification choices | Each person’s phone, saved online as in 2.0 | That person, with or without a connection |

In 2.0, each garden and seed list on the server already has its own list of who can open it. Sharing adds people to that list, so access is still checked in one place. Each person still uses one phone at a time.

Someone who isn’t in a household keeps saving the way 2.0 does. None of the checks below run for them.

## Changing a shared garden

Nothing shows as done until the server has saved it:

1. The phone tries the change, using the usual garden rules.
2. The server checks that this phone is up to date.
3. If it is, the change is saved for everyone and now shows on her phone.
4. If someone changed the garden first, the phone gets the latest and tries again by itself.
5. If the change no longer fits, a banner says why, the form stays open and nothing has changed.

**One gate for every change.** Every change in the app already goes through one database step. For someone in a household, the app runs that step as a trial, sees which records it would change, and undoes it. If any are shared, it sends them to the server and applies them only once they’re accepted. No screen has to say whether it’s shared, so a new feature can’t skip the check. Rejected: adding a check to every function that changes data, because one would get missed.

**Up to date means the whole garden.** Each request says the last change the phone has seen in each shared garden and in the seed list. If the server has a newer one, it refuses. The server saves one request at a time, so two people can’t plant in the same ground.

**Trying again never saves twice.** Each form keeps the same record IDs until it closes. If the connection drops, the app first gets the latest garden. If the first try did go through, it finds it there and saves only what she edited since.

**When someone edited the same planting.** The app compares three versions: what the form opened with, what she typed and what’s there now.

- Details only one person changed are all kept.
- If both changed the same detail, the form stays open and saving again keeps hers.
- Notes are joined, with only her new part added after theirs. If both won’t fit in 5,000 characters, notes work like any other detail.

**Seeing other people’s changes.** While the app is open, it asks the server for news every 20 seconds, and again when she comes back to it. Rejected: a live connection to the server, which is one more thing to run for a goal of one minute.

**Waiting.** A save gives up after 10 seconds and offers Try again. Undo goes through the same gate and is refused if someone updated the same thing since. Notes save when she leaves the editor, as they do now. If that fails, the phone keeps her draft and shows it the next time she opens those notes.

**Working in her own garden while offline.** Seeds are shared, so she can’t pick a packet or add a new crop name until she’s online. Everything else works.

## Joining

1. The phone saves everything it has online first, so anything deleted later can be recovered.
2. The server adds the person in one step: the link works, there’s room, they aren’t in a household and the name is free. If any check fails, nothing changes.
3. The phone downloads the household’s gardens and seeds and matches their crops to the household’s by name. A crop only they grow is added to the list.
4. It adds the packets they chose. Plantings from a duplicate they left out now point to the household’s packet.
5. It shares or deletes each of their gardens as chosen.

The phone remembers the choices until step 5 is done, so if the app closes partway it finishes the next time it’s online. Deleted gardens and packets stay recoverable on the server.

If a garden shared later has the same name as one of hers, hers becomes “My garden 2”, as in 2.0.

**Installing first.** Google Play can [hand the invitation to the app](https://developer.android.com/google/play/installreferrer/library) after an install, so most people won’t have to open the link again. If it doesn’t arrive, such as after installing from GitHub, they open the link again as designed. The tradeoff is that Google Play sees the code.

**If they’re already in a household,** the phone remembers the invitation and opens it again once they leave, if it still works.

## Leaving, removing and ending

| What happens | The household | The person leaving or losing access |
| --- | --- | --- |
| Someone leaves or is removed | Keeps every shared garden and the seeds, with their name on past work | Gets a copy as of that moment |
| The owner stops sharing a garden | The owner keeps the garden | Everyone else gets a copy as of that moment |
| The owner removes a shared garden | It comes off everyone’s map. Its history stays | No copies |
| The last person ends the household | The gardens and seeds become theirs alone |  |
| Someone deletes their account | Keeps every shared garden and the seeds, without their name | What’s on the phone stays, and everything else of theirs online is erased |

**Copies.** The server freezes one copy at that moment, however many people need it. Each phone turns it into a garden of its own the next time it’s opened. This works even if that phone was off for weeks. Copies get new record IDs, so someone who rejoins doesn’t end up with two records claiming to be the same bed. The app tells them the next time they open it.

The server side of this, and of deleting an account, is in the [server spec](../shared-gardens-server/tech-spec.md#copies-and-deleting).

**An old phone with unsaved edits.** If a garden was shared after that phone was signed out, its edits can’t be merged without the checks above. Signing in there gives her the shared garden, and her old version is kept beside it as “My garden 2”. Packets added on that phone join the seed list.

**A bed moved out of a shared garden** goes with its plantings, reminders, harvests and history, after the warning in the design.

**Deleting a packet.** The app blocks this when something was planted from the packet, but it can’t see another person’s own garden. Their planting stays and only loses the link.

## Finding possible duplicate seeds

The phone compares each of their packets with each of the household’s. Year, source and amount never rule out a match. The household’s year shows beside it so the person can judge.

1. **Same crop.** This reuses the matching that picks crop drawings, which already handles capitals, plurals, accents and small misspellings, and knows that sweet peas aren’t peas. “Green bean” and “Bean” count as the same crop. Cilantro and coriander are on a short list of other names.
2. **Same variety.** Word order doesn’t matter, and words such as “organic” or “bush” are ignored. One name can be part of the other, so “Sweet Genovese” matches “Genovese”. “Sun Gold” matches “Sungold”.
3. **No variety on either packet.** The crop alone is enough.
4. **A variety on only one packet.** This isn’t a match. Plain “Lettuce” isn’t marked as a duplicate of Buttercrunch.

A wrong match costs more than a missed one, because a marked packet starts unchecked and is deleted unless they check it. A missed one only leaves two entries for the same packet. That’s why rule 4 is strict.

A [prototype](design/seed-match-prototype.py) of these rules got 37 of 38 made-up pairs right, including the ones in the design, with no wrong matches. The miss was “Danvers 126” and “Danvers Half Long” carrots. The rules were adjusted on the same pairs, so expect real packets to do somewhat worse. These pairs become the first tests.

## Notifications and names

**Personal choices stay personal.** These are saved with the person instead of the garden, so they never reach anyone else and can be changed offline:

- the notification switch for the app, each garden and each planting
- “Remind me” on a harvest date, and how many days ahead to be notified
- turning a type of reminder off everywhere, such as Fertilize
- Clear reminders, which tidies only that person’s To do
- which harvest gets the basket animation, which counts only that person’s own

A shared garden’s switch starts off for someone who joins.

**Finished jobs.** Marking a reminder done takes it off everyone’s To do. Before the 10:00 AM notifications, an Android phone spends up to 5 seconds getting the latest, so it rarely mentions a finished job. With no connection, it notifies as planned. An iPhone sets its notifications in advance, so it can only catch up when the app is opened or iOS lets it run.

**Names.** Each planting, harvest and finished reminder stores a member ID. The name is kept only in the household’s list of people. Changing a name updates it everywhere, and deleting an account removes it everywhere. Work from before a garden was shared shows the name of the person who shared it, as in the design. The server also notes who made each change, which is how a banner can say who got there first.

Emails are never sent to other members’ phones. Names can be up to 30 characters, and two people in a household can’t have the same one.

## Phone database, version 11

- `household_members`, for names and roles.
- `online_collections` gets the household and who shared it.
- `gardens` gets a notification switch.
- Plantings, harvests and reminders each get the member ID of who planted, picked or finished it.
- `saved_records` keeps any field this version doesn’t recognize and sends it back. Otherwise someone on an older Heirloom would erase what a newer one added.
- The personal choices above stay in the columns they’re in now and are only saved online in a different place. Clear reminders is the exception. It moves a repeating reminder’s date today, so it needs its own “cleared up to” date for each person.

Shared gardens and seed lists use format version 2. An app from before sharing is asked to update instead of saving without the checks.
