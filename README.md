<p align="center"><img src="docs/brand/heirloom/packet.svg" alt="Heirloom seed packet" width="240"></p>

# Heirloom

Heirloom is an Android app for keeping track of a home garden. It shows your garden beds on a map, along with what is planted in each one, and reminds you when it may be time to plant, thin, fertilize or harvest. It also keeps a log of your harvests, a list of your seed packets and a history of what you have grown.

<p align="center"><img src="docs/media/trailer.webp" alt="Trailer for the app. In March, a gardener can't remember which tomato did best last summer, then uses the app for a year to track seeds, beds, reminders and harvests. The next March, a search of History finds the answer for that summer, the Cherokee Purple, and the gardener plants it again." width="320"></p>

## Screenshots

<table>
  <tr>
    <td><img src="docs/media/garden.webp" alt="Map of a garden with five beds, their plantings and a reminder about a tomato" width="200"></td>
    <td><img src="docs/media/harvest-map.webp" alt="Map zoomed in to a bed of tomatoes, peppers, basil and zucchini, with a basket on each planting being harvested" width="200"></td>
    <td><img src="docs/media/new-planting.webp" alt="A new planting being sized inside a bed" width="200"></td>
    <td><img src="docs/media/planting-form.webp" alt="Planting form with crop, seed packet, variety and date" width="200"></td>
  </tr>
  <tr>
    <td align="center">Garden map</td>
    <td align="center">Zoomed in to a bed</td>
    <td align="center">Sizing a new planting</td>
    <td align="center">Planting form</td>
  </tr>
  <tr>
    <td><img src="docs/media/move-planting.webp" alt="A planting being dragged into another bed" width="200"></td>
    <td><img src="docs/media/planting-details.webp" alt="Details of a tomato planting, with a Log harvest button, reminders and notes" width="200"></td>
    <td><img src="docs/media/seeds.webp" alt="List of seed packets grouped by crop" width="200"></td>
    <td><img src="docs/media/packet-scan.webp" alt="Seed packet form filled in from a scan" width="200"></td>
  </tr>
  <tr>
    <td align="center">Moving a planting</td>
    <td align="center">Planting details</td>
    <td align="center">Seed packets</td>
    <td align="center">Scanned packet</td>
  </tr>
  <tr>
    <td><img src="docs/media/todo.webp" alt="To do list of reminders grouped by week" width="200"></td>
    <td><img src="docs/media/calendar.webp" alt="Calendar with reminders on their days" width="200"></td>
    <td><img src="docs/media/reminder.webp" alt="Fertilize reminder with its date and repeat setting" width="200"></td>
    <td><img src="docs/media/notification.webp" alt="Notification that a tomato planting may be ready to harvest" width="200"></td>
  </tr>
  <tr>
    <td align="center">To do list</td>
    <td align="center">Calendar</td>
    <td align="center">Editing a reminder</td>
    <td align="center">Notification</td>
  </tr>
  <tr>
    <td><img src="docs/media/log-harvest.webp" alt="Log harvest form with a date and details" width="200"></td>
    <td><img src="docs/media/harvest-history.webp" alt="A cleared tomato planting in History, with its notes and five harvests" width="200"></td>
    <td><img src="docs/media/history.webp" alt="List of this year's plantings, most of them being harvested" width="200"></td>
    <td><img src="docs/media/history-search.webp" alt="History searched for tomatoes, showing three varieties with their dates and notes" width="200"></td>
  </tr>
  <tr>
    <td align="center">Logging a harvest</td>
    <td align="center">Harvests in History</td>
    <td align="center">Planting history</td>
    <td align="center">Searching History</td>
  </tr>
</table>

The garden in the trailer and screenshots is sample data.

## Download

Download the APK from the [latest release](https://github.com/justinasdourian/gardening-app/releases/latest) and open it on a phone running Android 8 or later. Android will ask you to allow the install. You can install a new release over an older one without losing your garden.

## Features

### Garden map

The home screen is a map of all your beds that you can pan and zoom. Tap a bed's name to zoom in on it. To add a bed, press and hold open ground. A garden can have up to 20 beds, and each side of a bed can be 1 to 10 feet long.

To move, rotate, rename or remove a bed, press and hold its name. If you remove a bed that has been planted, its plantings stay in your history.

### Plantings

To add a planting, tap open ground in a bed and drag the handles to set its size. Then enter the crop, the date and whether it was sown from seed or set out as plants. You can also add a variety and notes. If the date is in the future, the planting is shown as an outline until you mark it planted.

Tap a planting to resize it or see its details. To move it, press and hold it, then drag it to open ground in the same bed or a different one. Plantings can't overlap. With a screen reader, you can move and resize the selected planting using actions instead of dragging.

### Seed packets

The Seeds tab lists your seed packets, with the crop, variety, year, source and how much seed is left. You can also record the growing information printed on the packet, such as days to maturity, planting depth and spacing.

You can type in a packet's details or scan it with the camera. The app reads photos of the front and back of the packet and fills in what it can, and you check the details before saving. The photos are read on your phone and deleted afterward.

When you add a planting, you can choose the packet it came from. If the packet has days to maturity, the app uses them to estimate a harvest date for the planting.

### Harvest dates and reminders

Each planting can have an expected harvest date. The app fills it in when the planting is linked to a packet with days to maturity, and you can also enter it yourself.

The app can remind you when it may be time to plant, thin, fertilize or harvest, and you can add your own reminders. A reminder can happen once or repeat. The To do tab lists the reminders for all your beds and can also show them on a calendar. In Settings, you can change the usual timing for new plantings.

If you don't know how long a crop takes, tap Suggest timing on its planting. The app suggests when to harvest, thin and fertilize it, based on the crop, the variety and your USDA growing zone. The suggestions come from Claude, an AI model, and may be wrong. You can change or undo them, or turn suggestions off in Settings. Getting a new suggestion needs an internet connection, and the rest of the app works offline.

If you allow notifications, they arrive around 10 AM. You can mark a reminder done from its notification or choose another day. You can turn off notifications for the whole app or for one planting.

### Harvest log

To log a harvest, tap a planting and then tap Log harvest. Each harvest has a date, and you can add a few words about what you picked. If it is the last harvest, you can clear the planting at the same time. You can edit or delete a harvest later, even after the planting has been cleared.

A small basket on the map marks the plantings you are harvesting. When you plant the same variety again, the app shows how long it took to start harvesting last time and how long the harvest lasted.

A short animation plays when you log a harvest. You can turn it off in Settings.

### History

The History tab lists everything you have planted, including what is still growing, with the newest first. You can search it by crop or variety. Open a planting to see when it was harvested, how long the harvest lasted and each harvest you logged.

If you clear a planting by mistake, you can undo it right away. You can also undo it later from the planting's page in History, as long as its bed is still in the garden and nothing else is growing or planned in the same place.

### Not available yet

Harvests are described in your own words, so the app can't add up how much you picked. Other ideas are listed in the [backlog](docs/backlog.md).

## Stack

The app is written in Kotlin with Jetpack Compose (Material 3) and Room. It runs only on Android, with a minSdk of 26 and a targetSdk of 36. Data is stored on the device. Timing suggestions come from a small online service, described in its [README](server/README.md).

## Build

You can open the folder in Android Studio or build from the command line. For the command line, set `JAVA_HOME` to Android Studio's bundled JDK and add your SDK path to `local.properties` as `sdk.dir=...`. Git ignores that file.

These PowerShell commands format the code, then run the same build, lint and test checks as CI:

```
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat spotlessApply spotlessCheck assembleDebug lint testDebugUnitTest
```

On macOS or Linux, run the same tasks with `./gradlew`. The debug APK is saved in `app/build/outputs/apk/debug/`. It installs as a separate app called "Heirloom dev" (`com.garden_planner.dev`), so you can have it on the same phone as the release version. Each app keeps its own data.

## Docs

- [CLAUDE.md](CLAUDE.md): how work is organized in this repo
- [Code style](docs/code-style.md): conventions and CI checks
- [Decisions](docs/decisions/README.md), including [design decisions](docs/decisions/design.md)
- [Design system](docs/design-system.md)
- [Backlog](docs/backlog.md)
- [Docs index](docs/README.md): every PRD, tech spec and design, current and shipped

## License

Copyright (c) 2026 Justin Asdourian. Heirloom is source-available under the [PolyForm Noncommercial License 1.0.0](LICENSE.md). You may read the code, build it and use it for personal, noncommercial purposes. Commercial use requires written permission. The Heirloom name, mark and icon are not licensed for use in other apps.

Hardiness zones by ZIP code are from the [PRISM Group](https://prism.oregonstate.edu/phzm/) at Oregon State University, accessed 2026-12-29. The bundled Gabarito font is under the SIL Open Font License 1.1. See [NOTICE](NOTICE) for third-party terms.
