# iOS decisions

The iPhone version, and the code it shares with Android. Newest first. Other areas: [decisions index](README.md).

## 2026-12-26: One status bar for every screen

On an iPhone, screens and dialogs share a window, and iOS asks its root controller how the status bar looks. A Swift parent of the Compose controller answers, and each `SystemBarIcons` claims it: the newest shown wins (`StatusIconClaims`). Rejected: Compose's own controller setting, which is deprecated.

## 2026-12-26: A notification button's tap is never lost

A tap on Mark planted sometimes did nothing on the simulator. iOS woke the closed app, the app built its screens although nobody could see them, and iOS slowed it to a crawl and could stop it before the tap was handled.

- **The tap is written down the moment it arrives** (`KeptTaps`), and removed once answered. One left over is answered when the app next comes to the front, dated the day it was tapped.
- **The screens are built when the app is first shown,** not when a button wakes it.
- **The app asks iOS for time as soon as the tap arrives,** not when the work gets its turn.
- **The work runs off the main thread, and reads nothing it doesn't need,** such as the crop drawings. iOS holds a woken app to a crawl, and one too slow is suspended with the work unfinished.
- Rejected: answering on the main thread before returning to iOS. The first read of the database could hang the app.
- A simulated iPhone on a busy Mac can still take about 26 seconds over a tap, or not reply until the app is next opened. The tap is kept either way. Nobody has timed a real iPhone.

## 2026-12-25: Notifications on the iPhone

- **The iPhone's schedule is Android's rules run forward** (`NotificationPlan.upcoming`): ask for the next alarm, add what a run then would post, and repeat up to 60. Rejected: a second set of date rules, which would drift.
- **Days that have shown are counted at the next sync** (`AheadSchedule`), from the time the first scheduled one was due, since iOS shows them without running the app. One still in Notification Center is never scheduled again, which covers flying west before the app is opened.
- **A UIKit app delegate and scene delegate** replace the SwiftUI app, so that the buttons are set up before launch finishes and can run with no screen. Rejected: a SwiftUI app with an adaptor, which keeps two lifecycles for one window.
- **The buttons' handler is Kotlin,** behind `PhoneNotifications` where it touches Apple's notification center, which crashes in Kotlin's test runner.

## 2026-12-24: One shared app for Android and iPhone

Justin asked for an iPhone version with every Android feature. Nobody in the household has an iPhone, so it is built and checked on a simulator for now. This replaces the 2026-12-05 decision to stay Android only. Details are in the [tech spec](../in-progress/ios/tech-spec.md).

**Decision.** The data, rules and screens move into one shared project, using Kotlin Multiplatform and Compose Multiplatform. Each phone keeps a thin shell. A later feature is built once.

- Rejected: shared data with SwiftUI screens. It rewrites about 24,000 lines of screens, and every later screen is built twice.
- Rejected: a separate Swift app. It rewrites about 29,500 lines and their tests, and everything is built twice.
- Rejected: Flutter or React Native. They replace an app that has already shipped.

**Justin's calls.**

- The build starts after the harvest basket and before online crop timing, because it moves nearly every file.
- The iPhone app keeps the Heirloom look, with iPhone habits such as swiping from the left edge to go back. Rejected: a native iPhone look, which means designing every screen twice.
- The iPhone job may use GitHub Actions for repeated test runs, since a Windows laptop can't run the simulator. Every other check still runs locally first.
- The website keeps "An iPhone version is coming soon."

**Engineering calls.**

- **Scanning is an optional part of the `AppContainer`** (`Scanning`). Without one the Scan buttons are hidden, which is how the iPhone runs until it can scan. Android's camera and ML Kit stay in `app/`.
- **Routes read the `AppContainer` from a composition local.** Rejected: passing it through every screen that can open a sheet, and view model factories that reach for the Android `Application`.
- **Back handling is JetBrains' `navigationevent-compose`,** behind our own `BackHandler`. Rejected: `ui-backhandler`, which Compose Multiplatform deprecated in 1.10. Android needs `activity` 1.12 or later for it.
- **One `AppContainer` holds the repositories and settings,** and each phone's app owns one. Rejected: a dependency injection library, for one object that five lines build.
- **XcodeGen makes the Xcode project** from `iosApp/project.yml`, and the generated project isn't committed. Rejected: committing Xcode's own project file, which is hard to edit safely without a Mac.
- **Apple Vision reads packets on iPhones.** Rejected: ML Kit, which has no simulator build for current Macs, so we couldn't test it.
- **iPhone notifications are scheduled ahead,** up to 60 at a time, because iPhones don't promise to wake an app at a set time.
- **Two merges to `main`,** once the whole app has moved to `shared/` (PR 6) and once the iPhone version is finished (PR 9). Rejected: our usual single merge, because a branch that moves every file goes stale quickly.
