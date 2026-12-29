# PRD: Crop timing suggestions

Status: Approved (Justin, 2026-12-28) · Owner: Justin · [Review doc](https://claude.ai/artifact/HKk2ofgi5fx9iGNaHpHh5r) · [Tech spec](tech-spec.md) · [Design](design/)

## Problem

Harvest reminders need to know how long a crop takes. When the seed packet doesn’t say, or Tess bought a seedling with no packet, the Harvest date is blank until she looks it up and types it. Thin and Fertilize fall back to one default for every crop, though radishes and tomatoes run on very different schedules.

This feature fills those gaps. She taps once, and the app suggests timing for her crop, variety and zone. It ships after [harvest reminders](https://claude.ai/artifact/2S1G9t6QGJGMvpvT3mUXFo), and the [going-online guide](https://claude.ai/artifact/6HWA58obbetUAqWaAgg3uy) covers how it works technically.

Justin approved the [design](https://claude.ai/artifact/CGQQQptdLSgrPDRAQwdQ9S) on December 28, 2026.

The [tech spec](https://claude.ai/artifact/9FFAVp6F3xLpfQhpMSePGK) was approved the same day.

## Goals

1. Tess gets a reasonable harvest date for any common crop without leaving the app.
2. Suggestions never override what the packet says or timing she set herself.
3. The app works fully without a connection or with suggestions turned off.

## What it does

**She asks, the app fills the gaps.** On a planting with missing timing, she taps to get a suggestion. Claude Haiku 5.5 returns days to first harvest, when to thin, and when to start and repeat fertilizing. Only fields without packet timing or her own timing are filled. If a step doesn’t apply, such as thinning a bought seedling, the app sets no reminder for it and doesn’t mention it. If Fertilize is off in Settings, the suggested dates appear with an Add button, and nothing is added until she taps it. The “Add a harvest date for…” line in To do opens the planting, where she can ask for a suggestion.

**She can change any of it.** Suggested timing is editable like any other, with no extra label on each line. Dates keep the “may be ready” wording. If she changes one, the change stays on that planting. Next season she sees the “Last time” line, as today, and can ask for a suggestion again.

**Her zone.** She enters her ZIP code once, and the app looks up her USDA zone from a table built into it. The ZIP code is saved on her phone, and with her account once she has one, so she never has to enter it again. She can update it in Settings. The lookup works offline, and only the zone is sent for suggestions. She can change the zone, because some ZIP codes span more than one, or pick it herself if her ZIP code isn’t listed. If no zone is set, the app asks the first time she wants a suggestion, and she can pick a zone instead of typing a ZIP code. There are no suggestions without a zone, because accuracy was only tested with one. The app never asks for location access. The table is the [2023 ZIP code list](https://prism.oregonstate.edu/phzm) from Oregon State University, which makes the USDA map.

**When there’s no answer.** Saving a planting never waits for a suggestion. If she’s offline, the service is down or the crop isn’t recognized, the app says so plainly and she can type the timing. Suggestions she already has keep working offline.

**Privacy.** Suggestions are on by default, but nothing is sent until she taps. The first time, a short sheet says suggestions come from AI and may be wrong. A request holds the crop, variety, whether it was sown or planted, and zone, plus her account, or a random ID for the phone if she has none. A setting turns suggestions off. The privacy policy and Play Data safety form change before release, and cover the saved ZIP code and usage recorded by account. Going online also lets the packet scanner’s Google software send usage reports, which the app blocks today by having no internet access. We block those reports and prove it before release, or disclose them if that fails.

**Cost.** Each new question costs about $0.0002, and repeat questions are free. Each person can use up to $0.01 a day, which is about 47 new suggestions at the average cost and about 20 at the highest cost in the test. Everyone together can use $0.50 a day, so a misbehaving script can’t use up the month, and a $5 monthly limit is the hard cap. If either runs out, suggestions stop until the next day or month and the rest of the app is unaffected.

**Usage by account.** We record what each new suggestion costs against her account, or against the phone’s random ID if she has none. When she signs in, the phone’s earlier usage counts toward her account. Justin gets a private report of cost by account and month, to decide later on limits or subscriptions. None of this shows in the app.

## Accuracy

**Test results, December 28, 2026.** Harvest and fertilize pass the 90% bar. Thin misses it, and every thin miss is a crop started indoors.

| Timing | All 42 cases | Sown in the ground or bought | Started indoors |
| --- | --- | --- | --- |
| Harvest | 97.6% | 97.0% | 100% |
| Thin | 82.5% | 100% | 18.5% |
| Fertilize | 93.2% | 95.6% | 85.2% |

The worst harvest miss was 25% outside the expected range, inside the one-third limit. It was bought kale again: 30 days in one run of three, against 40 to 55 expected. Misspellings, a made-up variety and things that aren’t crops were all handled correctly.

The app records only whether a crop was sown or planted, so crops started indoors are left out of this release. Without them, all three timing types pass.

Each answer cost about $0.0002. Half arrived within 1.8 seconds and 90% within 3.1 seconds, measured from GitHub’s servers, not a phone. A lower effort setting was faster (0.8 seconds) but got fertilizing right only 77% of the time.

**Limits of the test.** All cases were in zone 7, so the test runs again with zones 4 and 9 before the phone work starts. Sources describe thinning and fertilizing by growth stage, such as “when vines run”, so the day ranges for those two are our estimates. Without the 7-day allowance, harvest scores 89%, thin 83% and fertilize 80%. How often to repeat fertilizing wasn’t scored, because the sources rarely say.

**How it was run:**

1. The 31 combinations from the first trial, plus 11 hard ones: misspellings, an unknown variety, perennials and things that aren’t crops.
2. The expected range for each answer was written down first, from university extension guides and seed company pages.
3. Claude Haiku 5.5 answered each case separately, three times.
4. An answer counted as right if it fell in the expected range or within 7 days of it.

## Decisions (Justin, December 28, 2026)

1. **How accurate is good enough?** To start, 90% right for each type of timing, the same bar as seed scanning, with no harvest answer off by more than a third. The kale miss would fail that.
2. **What if one type misses the bar?** We ship the types that pass and leave the others on her defaults. Fertilize is the likeliest to miss, because advice varies the most between sources.
3. **Is transplant timing in this release?** No, it’s left out for now. It tells her when seedlings started indoors can move outside, but the app only records crops in a bed, and Transplant isn’t one of the five reminder types. Including it means adding both.
4. **Should a suggestion replace her default Thin and Fertilize timing from settings?** Yes, when she taps for one, because it’s specific to the crop. Timing she set herself on a planting still wins.
5. Are crops started indoors included? No. Starting indoors becomes its own release, with its own PRD. A seedling she raised herself counts from the day she sets it out, like a bought one.
6. What if she changes the crop, variety or how it was planted? Suggested dates she hasn’t touched are removed, and she can ask for a suggestion again. Dates she changed stay.

## Success

1. The accuracy test meets the bar above.
2. On Justin’s phone, a new suggestion usually appears within 3 seconds, and a repeat one appears instantly in airplane mode.
3. With no connection, a planting saves normally and she can type its timing.
4. Over the first season, the household keeps most suggestions as they are and stops looking up harvest times elsewhere.
