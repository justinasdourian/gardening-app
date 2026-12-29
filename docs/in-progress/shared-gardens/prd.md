# PRD: Shared gardens

Status: Approved (Justin, 2026-12-29) · Owner: Justin · [Review doc](https://claude.ai/artifact/MSCtDLdCJqaCxHdhn28GNW) · [Tech spec](tech-spec.md) and its [server part](../shared-gardens-server/tech-spec.md) · [Design](design/)

Two people or more who garden together should be able to keep the same garden, each on their own phone. This ships in the 2.x release series, after 2.0.

## Problem

Tess and her partner garden together, but only her phone knows what’s in the beds. When he plants the beans, she has to enter them. When he picks the tomatoes, the harvest often goes unrecorded. When he’s standing at a bed wondering what’s planted there, he has to ask her.

## Goals

1. Everyone in a household sees the same garden and can keep it up to date.
2. Nobody loses something they typed because someone else was using the app.
3. A gardener who works alone sees nothing new until she wants to share.

## How it works

**Individual and household gardens.** Every garden starts as an individual garden, as in 2.0. Once she starts a household, she chooses which of her gardens belong to it. A household can have up to 10 people, such as a couple, their kids and other relatives, and a person can be in one household at a time. She can have both kinds: the backyard they keep together, and a plot that’s only hers.

**Inviting someone.** She taps invite and sends a link by text or any other app. The link works once and expires after 7 days. Her partner opens it, signs in with Google, sees who invited him, looks at the shared gardens, and joins. If he doesn’t have Heirloom, the link takes him to the store first. After an install from Google Play, the app usually opens the invitation by itself. If it doesn’t, he opens the link again. Before joining, he can see first names, the maps of the shared gardens, and the crop, variety and year of each seed packet, but no notes, harvests, history or ZIP code. Everyone in a household needs an account.

**What’s shared.** The whole garden: beds, plantings, notes, reminders, harvests, history and its ZIP code. The household also shares one list of seeds, and the app makes that clear before anyone creates or joins one. App settings, usual reminder timings and notification settings stay personal. Anyone in the household can delete a packet, even if someone planted from it in a garden only they can see. That planting stays and loses its link to the packet.

**Joining with gardens or seeds already on the phone.** He sees each of his own gardens beside the household’s and chooses to keep it just for him, share it or delete it. Deleting is for someone who has been keeping their own copy of the same garden. Then he picks which of his seed packets to add. Packets the household may already have are marked and start unchecked. The match is loose, because two people rarely enter the same packet the same way. Packets he doesn’t add are deleted. The app skips any step that doesn’t apply, so someone with no gardens or seeds joins from one screen.

**What each person can do.** The person who starts the household is its owner, and everyone else is an editor. Editors can plant, move, clear, harvest and edit, and add or remove beds. Only the owner can invite or remove people, or remove a household garden. The owner can hand ownership to someone else in the household, and there is one owner at a time. A role that can only look, not edit, could come later. If a bed moves from a household garden to an individual one, the others lose sight of it, so the app says so first.

**Notifications.** Each person chooses their own, for the whole app, for each garden and for each planting. A shared garden’s notifications are off for someone who joins until they turn them on. Turning them off never affects which notifications anyone else gets. Marking a reminder done clears it for everyone, because the job is finished. Clear reminders only tidies the To do list of the person who taps it.

**Who did what.** In a household garden, the app shows who planted a crop, who logged a harvest and who marked a reminder done. Individual gardens show no names. If someone leaves, their name stays on what they did. If they delete their account, it comes off.

**Leaving.** Anyone can leave, and the owner can remove someone. Whoever leaves keeps a copy of the household’s gardens and seeds as they were that day, and the copy stops updating. The app says first that coming back takes a new invitation. An owner who leaves or deletes their account picks the next owner first. If they delete it on the web page without picking, ownership goes to whoever has been in the household longest. The garden is deleted online only when the last person deletes their account.

**When sharing ends.** Only the owner can stop sharing a garden. The owner keeps it, and everyone else gets a copy as it is at that moment.

**Removing a duplicate later.** Remove garden gets an option to delete the garden’s history too, for someone who didn’t delete their copy while joining.

**Deleted records.** With an online account, anything someone deletes in the app is gone from their point of view, but the record stays in the database, so we could restore it by hand. This includes gardens and seeds left out when joining. The accounts PRD covers deleting a whole account.

**Names.** People need to recognize each other, so each person enters a name the household will see. They can change it later in Settings. Today our server holds no names, so the privacy policy will need to say this.

**Age.** Heirloom is meant for people 13 and older, and the privacy policy will say so. The app doesn’t ask anyone’s age or birthday.

## When two people change the same garden

Changing a household garden or its seeds needs a connection. With no signal, each phone keeps its own copy to look at, and says why it can’t be changed. Individual gardens still work with no signal, as in 2.0. While the app is open and online, it picks up the other person’s changes within a minute. Otherwise it catches up the next time it’s opened.

**Every change is checked before it happens.** The phone asks the server first, and the server accepts it only if that phone has seen the latest version of the garden. If it hasn’t, the phone gets the latest version and checks again. If the change still works, it goes through and she never notices. If it doesn’t, nothing changes, and the app says why and shows the garden as it is now.

Two people can still tap at the same moment. The server takes one change at a time, so the first one wins and the second is checked against it.

These conflicts should be rare, so the app shows one short message at the bottom of the screen, such as “Sam already marked this done.”

| What happened first | What she tries next | What the app does |
| --- | --- | --- |
| Someone changed something else in the garden | Any change | Saves it |
| Someone planted in that ground | Planting or moving a crop there | Stops it and shows what’s there now. Her planting details stay filled in, so she can pick open ground |
| Someone removed the bed | Planting in it | Stops it and says the bed was removed |
| Someone cleared the planting | Moving or clearing it | Stops it and says it was cleared |
| Someone changed the same detail, such as the planted date or the notes | Saving her own version | Keeps both versions of notes. For any other detail, says who updated it and keeps her entry in the form, so saving again keeps hers |
| Someone marked the reminder done | Marking it done | Shows it’s already done, and by whom |
| Someone logged a harvest | Logging one for the same crop | Saves both, since they could be two pickings |
| The connection dropped while saving |  | Keeps what she typed and lets her try again. Trying again never saves it twice |

The tradeoff is that she can’t record anything in a household garden from a spot with no signal.

## Decisions

Justin, December 29, 2026.

| Question | Decision | Tradeoff |
| --- | --- | --- |
| 1. Does she invite people to a household, or to one garden at a time? | A household. She invites each person once, then picks which gardens are shared. A person can be in one household for now. | She can’t share just one garden with a friend, such as a community plot. Those need separate seed lists and a history that may be older than anyone in the app, so they’re a later feature. |
| 2. Does a household share its seeds? | Yes. There’s one box of packets at home. Either person can pick a packet when planting, and the amount left stays right. The app makes this clear when someone creates or joins a household. | Nobody can keep a private packet, even for an individual garden. |
| 3. Can everyone change everything? | Yes, except that only the owner can invite or remove people, or remove a household garden. The owner is the person who started the household, and can hand ownership to someone else in it. | Everyone else has to ask the owner for those. In return, nobody else can clear a whole garden in one step, which can’t be undone. |
| 4. What does someone keep when they leave? | A copy of the gardens and seeds as of that day. Nobody loses years of records. | A person she removes still has everything up to that day, including notes and the ZIP code. |
| 5. Who gets reminder notifications? | Everyone who has them on. Each person can turn theirs off without affecting whether anyone else gets the notifications they have signed up for. Marking a reminder done clears it for everyone. | A phone that hasn’t caught up may still notify someone about a job that’s already done. |
| 6. Does the app show who did what? | Yes, from the start, for everything shared: plantings, harvests and finished reminders. | It adds a name to screens that are already full, so the design has to keep it quiet. |
| 7. How many people can be in a household? | Up to 10, enough for a big family. | Larger groups, such as a school garden, don’t fit. |
| 8. Is sharing free? | Yes, like online saving. Both people need it for it to be useful, and a price would stop the second one from joining. | It’s a feature people might pay for, and it’s harder to charge for later. |
| 9. Can a household garden be changed with no signal? | No, with no exceptions, including harvests and reminders. Every change needs a connection and is checked first. Looking at the garden still works. | Someone with no signal has to record it later. We expect most people to have Wi-Fi or a cellular connection in their yard. |
| 10. Who keeps a garden when sharing ends? | The owner. Everyone else gets a copy as it is at that moment. | Sharing it again later leaves people with an old copy beside the shared one. |
| 11. What if someone joining has their own copy of the garden? | They can delete it while joining, after seeing both side by side. There’s no archive, because anyone who leaves gets a current copy. | Anything recorded only in their copy is gone from the app. |
| 12. Which seeds does someone bring when joining? | They pick. Possible duplicates are marked and start unchecked, and packets they don’t add are deleted. | If the app marks a packet by mistake, it’s left out unless they check it. |
| 13. Does Clear reminders clear them for the whole household? | No, only for the person who taps it. Clearing doesn’t mean the job is done. | Each person clears their own old reminders. |
| 14. Can someone change their name after joining? | Yes, in Settings. | One more row in Settings for people in a household. |
| 15. Can children under 13 have their own account? | No. The privacy policy will say the app is meant for people 13 and older. The app doesn’t collect birthdays. | Younger children use a parent’s phone. |

## Fit with 2.0

Nothing in 2.0 blocks sharing. This comes from reading the approved specs and the server code. The phone side isn’t built yet.

**Already in place**

- The server can link several accounts to one garden or seed list.
- The one-phone limit is per account, so two people can each use their own phone on the same garden. Each person still uses one phone at a time.
- The server refuses a save based on an old version of a record, so one phone can’t silently overwrite the other.
- A phone with an older Heirloom is asked to update before it can open a garden in a newer format.

**One detail to settle in the 2.0 phone work.** A saved garden must make sense without its owner’s personal lists. Each planting carries its crop’s name, which the spec already says. A phone must also keep a link it doesn’t recognize, such as one to the other person’s saved reminder. Otherwise two phones would keep erasing each other’s links. It adds almost nothing now, and would mean converting saved gardens later.

**What sharing has to change**

- Deleting an account now deletes every garden linked to it. That must change on the server before the first invitation goes out, or one person could delete the other’s garden.
- The delete-account screens, the web page and the privacy policy say everything online is deleted. They need new wording for household gardens.
- A planting’s notification switch is saved with the planting. In a shared garden, one person turning it off would turn it off for everyone, so it has to become a personal setting.
- The 2.0 app saves on the phone first and sends the change a few seconds later. In a household garden, the server has to accept a change before the phone shows it as done.
- The server now checks only the item being saved. It has to check the whole garden’s version too, or two plantings could land in the same ground.

## Success

1. With Heirloom installed, someone can go from opening the invitation to seeing the garden in under two minutes.
2. With both apps open and online, a change on one phone appears on the other within a minute.
3. When two people make conflicting changes at the same moment, one is saved, the other person is told why theirs wasn’t, and both phones show the same garden. Nothing either person typed is lost.
4. Someone who leaves or is removed gets no further changes, and nobody outside the household can open its gardens.
5. When one person turns notifications off, for the app or for one planting, everyone else’s stay as they were.
