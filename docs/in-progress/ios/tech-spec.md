# iOS version tech spec

Status: Approved, in progress · Owner: Justin · Last updated: 2026-12-24 · [Review doc](https://claude.ai/artifact/6o25eZHjWBiLbeoqm4S1NN)

The iPhone app can share nearly all of its code with the Android app, so each later feature is built once for both. It takes eleven build PRs, and GitHub's Macs can build it and run it on a simulated iPhone for free. That gets us an app checked on a simulator. It won't be ready for the App Store until someone tries it on a real iPhone.

This covers everything in 1.4.0, the 439 crop drawings and the harvest basket. The first build PR proved the setup. The app itself hasn't moved yet.

## Decisions

Justin made these on December 24, 2026.

| # | Decision | Why |
| --- | --- | --- |
| 1 | The build starts after the harvest basket merges and before online crop timing. | PRs 2 to 6 move nearly every file in the app, so no other app feature can be in progress during them. Online timing is then built once, for both phones. |
| 2 | It looks like Heirloom, with iPhone habits: swipe from the left edge to go back, iPhone scrolling and iPhone text menus. | A native iPhone look would mean designing and building every screen twice. |
| 3 | The iPhone job can use GitHub Actions for repeated test runs. | A Windows laptop can't run an iPhone simulator. The rule against trial and error on GitHub still covers everything else. |
| 4 | The website keeps "An iPhone version is coming soon." | We are building it. |

## What she gets on an iPhone

Every feature is there. Two of them, scanning and the animations, can only be partly checked on a simulator.

| Feature | On an iPhone | What the simulator can check |
| --- | --- | --- |
| Garden map: pan, zoom, add, move, rotate, rename and remove beds | Same | All of it |
| Plantings: size, move, sown or planted, plan, clear, cancel, undo, notes | Same | All of it |
| Seeds: packets, amounts, renames, growing info, ready dates | Same | All of it |
| Packet scanning, duplicate hint, Scan to fill | Same steps, with Apple's text recognition in place of Google's | The steps, using a sample picture. Not the camera, and not how well it reads |
| To do, calendar, reminders, usual timing, Settings | Same | All of it |
| Notifications | Same reminders and buttons, with the differences below | All of it |
| Harvest logging, History and search | Same | All of it |
| 439 crop drawings | Same | How they look |
| Harvest basket and pops | Same, including the off switch | How they look, not how smoothly they run |
| Splash and first-launch welcome | The splash is still, and the calyx pops on as the app opens | All of it |
| Large text, reduced motion, landscape | Same | All of it |
| Screen reader | VoiceOver, with the same actions as TalkBack | An automated check only |

There is no new text for the copywriter. iPhones require a sentence saying why the app wants the camera, and we reuse the one on the scan screen.

## What works differently on an iPhone

Justin approved these with the spec.

- **Notification buttons are hidden at first.** She presses and holds a notification to see Mark done and Remind me later, as in every iPhone app.
- **Grouped notifications have no title.** iPhones stack them by themselves, but can't show a line such as "3 plantings to thin" on the stack.
- **"Marked done." stays longer.** After she taps Mark done on a notification, a quiet one with Undo takes its place. Android removes it after 5 minutes. An iPhone keeps it until she clears it or opens the app.
- **Reminders can run out if she never opens the app.** Developers report that iPhones hold at most [64 upcoming notifications](https://developer.apple.com/forums/thread/860039) for each app. We schedule the next 60 and refill the list whenever she opens Heirloom.
- **Deleting the app deletes the garden.** iCloud Backup brings it back when she sets up a new iPhone, but not when she reinstalls the app.
- **A garden can't move between Android and iPhone.** This is in the backlog.
- **It needs iOS 18 or later, on an iPhone.** An iPad would show the phone version. There is no iPad layout.
- **Text grows up to about 1.8 times its normal size**, a little less than Android's two times. That is the largest setting an iPhone offers, as Compose reads it.

## What only a real iPhone can tell us

The build can finish without one. A public release shouldn't.

- **The camera.** The simulator [doesn't have one](https://developer.apple.com/forums/thread/848083).
- **How well scanning reads packets.** This is the biggest unknown. Developers report that Apple's text recognition got [much worse on real phones in iOS 27](https://developer.apple.com/forums/thread/851862), and that the simulator doesn't show it. The check is to scan your 23 packets and hold them to the same 90% bar as Android.
- **Whether the map, basket and pops run smoothly.**
- **VoiceOver, vibration, and use outdoors with one hand.**
- **iCloud backup and restore.**
- **Notification buttons with the app closed and the phone locked.** Tap Mark planted and time the reply.

A public release would need a borrowed or used iPhone, and an Apple Developer Program membership, listed at $99 a year (not checked on Apple's site). From April 2027, Apple also requires apps to be [built with the iOS 27 tools](https://www.macobserver.com/news/april-2027-sdk-requirement-five-platforms/). None of that is part of this build.

## How the code is shared

The app becomes one shared Kotlin project with a thin shell for each phone, using Kotlin Multiplatform and Compose Multiplatform. This replaces the December 5 decision to stay Android only, which left iOS for whenever it came up.

I went through all 346 Kotlin files. 121 need no change, 179 need new imports or text lookups, and 46 use Android directly. The screens should carry over well, because Compose Multiplatform 1.13.0 is built on [the same Compose and Material versions](https://kotlinlang.org/docs/multiplatform/whats-new-compose-113.html) the app uses today.

The options we rejected are in the [iOS decisions](../../decisions/ios.md).

| Folder | Holds |
| --- | --- |
| `shared/` | The database, reminder rules, packet parser, every screen, text, fonts and drawings. Code for one phone sits beside it in `androidMain` or `iosMain` |
| `app/` | The Android shell: manifest, `MainActivity`, alarms, notifications and signing |
| `iosApp/` | The Xcode project: about 100 lines of Swift, the icon, the launch screen and the simulator tests |

## Building and testing without a Mac or an iPhone

The required steps are free. The only cost I'd suggest is one rented Mac day at the end, about €5.30.

| Step | Where | Cost |
| --- | --- | --- |
| Write the code and check that it compiles | The Lenovo. Kotlin can [compile iPhone code on Windows](https://kotlinlang.org/docs/native-target-support.html), but can't build or run the app there | Free |
| Build the app, test it and run it on a simulated iPhone | GitHub's Macs | [Free and unlimited](https://docs.github.com/en/actions/reference/runners/github-hosted-runners) because the repo is public. Up to [5 Mac jobs](https://docs.github.com/en/actions/reference/limits) at a time |
| Review a build | Each run saves screenshots and a video of a scripted tour | Free |
| Tap through it yourself | [Appetize](https://appetize.io/pricing), a simulated iPhone in your browser | Free for 30 minutes a month, 3 minutes at a time. Paid plans start at $59 a month |
| Final hands-on check | A [rented Mac mini](https://scaleway.com/en/mac-mini-m4/) at Scaleway, opened from the Lenovo | From €0.22 an hour, 24 hours minimum |

- You would need to sign up for Appetize and Scaleway yourself. You don't need an Apple account for any of this.
- By default, anyone with the Appetize link can open the app. It would hold only the sample garden.
- A run on GitHub takes 8 to 17 minutes, plus any wait for a free Mac.
- If the repo ever goes private, Mac time stops being free.

## Engineering decisions

- **Database.** Keep Room 2.8.5, which runs on both phones. Android keeps its current SQLite engine, and the iPhone uses Room's bundled one. Room 3 is out, but moving to it is a separate chore.
- **Dates.** `kotlinx-datetime` replaces `java.time`, which doesn't exist on iPhones. About 100 files change.
- **Text, fonts and drawings.** They move from Android resources to Compose resources, so there is one copy of each.
- **Scanning.** Apple Vision goes behind the existing `PacketReader` interface, and the parser is shared. Google's ML Kit [has no build for the simulator on current Macs](https://pub.dev/packages/google_mlkit_commons/versions/0.12.0), so we couldn't test it at all.
- **Notifications.** Android wakes up each morning and decides what to show. iPhones don't promise to wake an app at a set time, so the app schedules dated notifications ahead of time. A shared `NotificationPlan.upcoming(snapshot, now, limit = 60)` lists them, and the list is rebuilt after every change and each time the app opens. Each ID is the reminder ID plus its due date, so a rebuild never creates duplicates.
- **Mark done from a notification.** It runs in the background without opening the app. Remind me later opens it, as on Android.
- **Basket and pop placement.** The rules use Java's random number generator, which iPhones don't have. About 20 lines of Kotlin replace it. I checked the replacement algorithm against all 400 rows of the basket's test file and every row matched.
- **iPhone-only code is Kotlin where possible**, so the Lenovo can compile it before each push.
- **The Xcode project is generated.** XcodeGen builds it on GitHub's Mac from a short text file, `iosApp/project.yml`. Xcode's own project file is hard to edit safely without a Mac.
- **iOS 18 is the minimum**, because it is the oldest version GitHub's Macs can simulate for free. Builds use Xcode 26.4.1, inside the range Kotlin is tested with.

## Keeping Android gardens safe

The move is a bigger risk to people already using the Android app than to anyone on an iPhone. The Android app should look and behave exactly as it does now.

- The app ID, signing key, database name (`garden.db`), settings file names and alarm receiver names don't change. Changing any of them could lose a garden or its reminders.
- The database stays at its current version. Existing migrations and their tests stay as they are, and iPhones start at the current version.
- Before the move reaches `main`, we update a phone from 1.4.1 with a full garden on it. Plantings, packets, harvests, settings and scheduled reminders must all still be there.

## Traps for the builder

- **Compose Multiplatform 1.13.0 came out on December 22.** Use 1.13.1 if it's out by then.
- **`shared/` can't have build types.** Android Gradle Plugin 9 [doesn't allow them](https://kotlinlang.org/docs/multiplatform/multiplatform-project-agp-9-migration.html) in a shared library, so debug-only code stays in the shells.
- **Numbers in text.** 46 strings use `%,d`, which shared resources don't support. Format the number first and pass it as `%1$s`.
- **Quotation marks in text.** Android strips the quotes around a string such as `" · "`. Shared resources show them. Compare every string before deleting the old file.
- **`withTransaction` is Android only.** Seven files use it. Give them one shared helper.
- **The left-edge swipe can fight with dragging the map.** Turn the back handler on only when there is something to close. Planting areas failed a phone check on this on Android.
- **The drawings code uses Android's `JsonReader` and `LruCache`.** Both need shared replacements, with the map speed test repeated on Android.
- **Status bar icons.** They turn white on the map header. On an iPhone, sheets and dialogs share the main window, so they must set and restore the color themselves.
- **Two iPhone settings are easy to miss.** `CADisableMinimumFrameDurationOnPhone` allows 120 Hz, and the app must be set to light mode only.
- **Backups.** Leave the notification history file out of iCloud Backup, as we do on Android.

## Build plan

PR 1 worked, and the rest is split into ten PRs. The two merges to `main` come once the whole app has moved, and once the iPhone version is finished. That is an exception to our usual one merge per feature, because a branch that moves every file goes stale quickly.

| PR | What it does |
| --- | --- |
| 1. Prove it runs (done, [PR 135](https://github.com/justinasdourian/gardening-app/pull/135)) | The shared project, the GitHub Mac job and a small iPhone app |
| 2. Dates | Replaces Java's dates across the Android app. Nothing moves yet |
| 3. Data | The database, reminder rules and packet parser move to `shared/` and run on the iPhone |
| 4. Text and fonts | Every string and font moves to `shared/` |
| 5. Look and drawings | The theme, crop drawings and shared components move to `shared/` |
| 6. Screens | Every screen except scanning moves, and the iPhone app opens to a working garden |
| **First merge to `main`** | Android looks and works as it does now |
| 7. iPhone notifications | Scheduling, the buttons and Undo |
| 8a. Scanning | The camera and Apple Vision |
| 8b. Launch and icon | The launch screen, the calyx pop, the app icon and the status bar |
| 9a. Tour and fixes | The scripted tour, designer sign-off and the fixes from both |
| 9b. Docs | README, release notes, docs, and the iPhone check on every later PR |
| **Second merge to `main`** | The iPhone version is finished |

- **During PRs 2 to 6,** no other app feature can be in progress. Small fixes to `main` are fine, and each PR starts by bringing them in.
- **After PR 6:** an Android phone check, including an update from 1.4.1 that keeps the garden. Then Justin's OK for the first merge.
- **After PR 9b:** an Android phone check of reminders and scanning, Justin's own hands-on time, then his OK for the second merge.
- **From the designer:** the app icon in the light, dark and tinted versions iPhones use, before PR 8b.
- **From the copywriter:** a pass on the README and release notes before PR 9b.

## Tests

Of the 130 test files, 47 are plain Kotlin and will run on both phones. The other 83 stay on Android, where they cover the shared screens and data.

New iPhone tests:

- Create the database, save a garden and read it back after a restart.
- Schedule 0, 1, 60 and 61 reminders. Include a repeating reminder, a time zone change and a clock change.
- Mark a reminder done from a notification while the app is closed, then undo it.
- Read a made-up packet picture. Photos of real packets stay out of the public repo.
- Show dates, counts and plurals exactly as Android does.

The scripted tour runs on an iPhone SE with iOS 18 and an iPhone 17 with iOS 26, at the default and largest text sizes. It covers each feature in the table above, plus first launch and the empty garden, bed, seed list, To do and History. Apple's automated accessibility check runs on each screen.

## What I checked

I read the app's code on the crop drawings branch and looked up tool versions, prices and Apple's rules on December 24, 2026. PR 1 has since shown that the setup works on simulated iPhones with iOS 18 and iOS 26. The other pages I read are linked in the [review doc](https://claude.ai/artifact/6o25eZHjWBiLbeoqm4S1NN).
