# PRD: User accounts and online storage

Status: Approved (Justin, 2026-12-28) · Owner: Justin · [Review doc](https://claude.ai/artifact/HGy2H4k56Qc72zyjwZJV9Y) · [Tech spec](tech-spec.md) · [Design](design/), and [several gardens](../several-gardens/design/)

## Problem

Tess’s garden lives on one phone. Her only backup is the one Android or iPhone makes for her, and it has gaps:

- **It may not be there.** Android [backs up](https://developer.android.com/identity/data/autobackup) about once a day, only when backup is on and the phone is idle, usually on Wi-Fi. She can’t tell from Heirloom whether it has run.
- **It doesn’t cross phones.** A garden can’t move from Android to iPhone.
- **Reinstalling on iPhone loses the garden.** iCloud restores it when she sets up a new phone, but not when she reinstalls the app.

Heirloom gets more useful with each season of records, so losing them costs her more every year.

## Goals

1. A lost, broken or replaced phone never costs her the garden.
2. She can move between Android and iPhone and keep everything.
3. Heirloom still works fully without a signal or an account.

## What it does

This release keeps one person’s gardens safe, with one active phone per account, and lets her have more than one garden. Sharing a garden comes soon after, in its own PRD. What we build here leaves room for it: a garden can belong to several people.

**An optional account.** Everything in the app today keeps working without one. The account adds online saving.

**Being asked.** The first time she opens the app, one screen explains what an account does for her and offers “Create a free account”, with a clear “Not right now”. After that, it’s in Settings. If she still has no account after 7 days, the app offers it once more. The same screen lets someone who already has an account sign in. Gardeners updating from an earlier version see it once too.

**Signing in.** Google only for now, on both phones. There are no passwords or emailed codes. The App Store requires a second option, so Sign in with Apple is added to both phones with the public iPhone release.

**Saving online.** Once she signs in, the app saves all her gardens online after she makes changes and has a connection: beds, plantings, harvests, seeds, notes, reminders, settings and her ZIP code, so a new phone never asks for it again. Settings shows when it last saved. The online copy decides: anything she changes or removes in her account reaches every phone she signs in on. Each phone keeps a full copy, so nothing waits on the network.

**A new phone.** She installs Heirloom, signs in and gets her gardens back. One phone is active at a time. The old phone keeps its copy but is signed out, and tells her so the next time she opens it. If she signs in there again, it catches up with her account and adds what it hadn’t saved.

**Several gardens.** She can add gardens, name them and switch between them, with or without an account. Switching changes the map. Her seeds are the same in every garden, and To do and History show all of them, with a filter to pick one. If she signs in on a phone that already has a garden, it joins the ones in her account, so she never has to pick one. The screens are in the approved [several gardens design](../several-gardens/design/).

**Signing out and deleting.** Signing out leaves the gardens on the phone. She can delete her account in the app or on heirloomgarden.app. That removes everything online and also leaves the phone’s copy alone. Deleting the account really erases everything, including items she deleted earlier. We never delete an account for being quiet, because gardeners take winters off.

**Deleting something in the app.** For someone with an account, a deleted garden, bed, packet or harvest is gone from her point of view, but its record stays on our server until she deletes her account. We could bring it back by hand. The app doesn’t offer this. Something deleted before she had an account, or added and deleted before it was ever saved online, can’t be brought back.

**Design.** The screens for creating an account, signing in, a new phone, signing out and deleting are in the approved [account screens design](design/).

## Decided

Justin, December 28, 2026:

- Safekeeping ships first. Sharing follows soon after, with its own PRD.
- Deleted items stay recoverable on our server for people with an account. Deleting the account is the exception and erases everything (December 29).
- The online copy decides, on every phone and for a household’s garden. Something she removed in her account is removed on an old phone when she signs in there (December 30).
- Sign-in is Google only for now. Apple and emailed codes are left out.
- We record usage and cost for each account, so Justin can decide later on limits or subscriptions. People without an account are counted by phone. He sees it on a private web page.
- Her ZIP code is saved on the phone and, once she has an account, online. She can change it in Settings.
- A person can have several gardens in 2.0, name them and switch between them. All of them share one list of seeds. To do and History show every garden by default and can be filtered to one. Removing a garden clears its crops in one step and keeps the history. A bed can move to another garden. Each garden has its own ZIP code.
- Accounts and online crop timing ship together as version 2.0.
- Online saving is free.
- The app offers an account at first launch, then keeps it in Settings.

## Timing of the second offer

1. **The second offer appears 7 days after she first opens the app.** The app saves that date itself, and it only asks if she has planted something. For someone updating from an earlier version, the 7 days start when she first opens 2.0. After that it stays in Settings for good.

## Fit with online crop timing

[Online crop timing](../../shipped/crop-timing/prd.md) and accounts ship together in version 2.0. They share one small server, the app’s first internet permission, and one round of privacy and store updates.

We build crop timing first:

- **Size.** It is three build PRs, and it sets up the server that accounts will use.
- **Risk.** It stores only how much each person uses it, so we learn to run a server before we hold anyone’s garden.

Crop timing has an approved design and tech spec, and passed its accuracy test. Neither feature depends on the other, so if one stalls, 2.0 could ship without it.

## Store rules and privacy

- **Google Play** [requires](https://support.google.com/googleplay/android-developer/answer/13327111?hl=en) account deletion inside the app and from a web page, including the data that goes with the account.
- **The App Store** [requires](https://developer.apple.com/support/offering-account-deletion-in-your-app) deletion inside the app, and pausing an account doesn’t count. Both stores require the account’s data to go too, so nothing is kept back when she deletes her account. The App Store’s [guidelines](https://developer.apple.com/app-store/review/guidelines/) (4.8 and 5.1.1) also call for a second sign-in option next to Google, and for use without a login unless the app has significant account features.
- **The privacy policy** needs a real rewrite. It now says the developer never receives her garden, that no account is needed and that the app has no internet access. With an account, the developer’s Google and Cloudflare accounts hold her email address and garden, and he could technically read them. The policy has to say so, name what is stored, including how many suggestions each person uses, and explain deletion. It must say that deleted items stay on our server until she deletes her account, and that she can ask for one to be erased sooner.
- **The website and Play’s Data safety form** change too. Help currently says the garden is saved only on the phone.
- The packet scanner on Android can report usage data to Google once the app has internet access. We switch that off, or the policy and store forms list it.

If Heirloom goes on Play before this ships, today’s policy is still right for that listing. All of this wording goes through the copywriter before Justin sees it.

## Technical direction and cost

Firebase handles sign-in, and Cloudflare runs the server and stores the gardens. Google holds her email address and runs the sign-in system, so we don’t have to. The [accounts decisions](../../decisions/accounts.md) file compares this with running our own sign-in.

| Option | Cost to start | Why or why not |
| --- | --- | --- |
| **Cloudflare** (server and storage) | $0, or $5 a month for more history and room | Picked for the server and storage. It already hosts the website, and the free plan doesn’t pause. |
| Supabase | $0, or [$25 a month](https://supabase.com/pricing.md) | Sign-in and database come ready-made. Free projects [pause](https://supabase.com/docs/guides/platform/free-project-pausing) after 7 quiet days and have no backups. We could work around both, but then we’d be maintaining workarounds to protect people’s gardens. |
| Firebase | [$0](https://firebase.google.com/pricing?hl=en) | Picked for sign-in. It’s ready-made and free for up to 50,000 monthly users. It adds a second provider next to Cloudflare and Google’s libraries on both phones. |

- **Starting free.** Cloudflare’s free plan covers [100,000 requests a day](https://developers.cloudflare.com/workers/platform/pricing/) and keeps [7 days of database history](https://developers.cloudflare.com/d1/platform/limits). The $5 plan raises the limits. We can switch at any time without changing the app. Apple’s $99 a year membership is needed only for an iPhone release.
- **How gardens are saved.** The app sends each change on its own, in a format both phones read, so sharing can build on it. This is more work now than saving the garden as one file: every bed, planting and packet needs a permanent ID, and the server has to track changes. We keep up to 30 days of history so we can undo a bad save, and the last version of anything she deleted until she deletes her account. When she deletes her account, the garden and its history are gone within 30 days. Google can keep her sign-in record, including her email, in backups for up to 180 days. The privacy policy will say both.
- **What stays.** Android and iPhone backups stay on for people without an account.

Prices checked December 28, 2026.

## Success

1. On a new phone, she signs in and has all her gardens back within two minutes, with nothing missing. We test Android to Android, Android to iPhone and iPhone to Android.
2. A change made with a connection is saved online within a minute.
3. In airplane mode, everything works as it does today, and changes save online once the connection returns. On iPhone, that may wait until she next opens the app.
4. Deleting an account removes the garden from our server on schedule and leaves the phone’s copy alone.
