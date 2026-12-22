<p align="center"><img src="docs/brand/heirloom/packet.svg" alt="Heirloom seed packet" width="240"></p>

# Heirloom

A personal Android app for tracking a home garden. Lay out your beds on a map of your yard, then plant, plan and keep notes on every planting.

## A look around

<p align="center"><img src="docs/media/walkthrough.webp" alt="Walkthrough: zooming into a bed, adding and sizing a planting, moving one to another bed, then details, seeds and history" width="320"></p>

<table>
  <tr>
    <td><img src="docs/media/garden.webp" alt="Map of five beds with their plantings" width="200"></td>
    <td><img src="docs/media/new-planting.webp" alt="A new planting being sized inside a bed" width="200"></td>
    <td><img src="docs/media/planting-form.webp" alt="Form with crop, seed packet, variety and date" width="200"></td>
    <td><img src="docs/media/move-planting.webp" alt="A planting being dragged into another bed" width="200"></td>
  </tr>
  <tr>
    <td align="center">Your whole garden</td>
    <td align="center">Size a planting</td>
    <td align="center">Say what's going in</td>
    <td align="center">Move it between beds</td>
  </tr>
  <tr>
    <td><img src="docs/media/planting-details.webp" alt="Tomato details with its ready date and notes" width="200"></td>
    <td><img src="docs/media/seeds.webp" alt="Seed packets grouped by crop" width="200"></td>
    <td><img src="docs/media/packet-scan.webp" alt="Packet form filled in from photos" width="200"></td>
    <td><img src="docs/media/history.webp" alt="Past and current plantings by year" width="200"></td>
  </tr>
  <tr>
    <td align="center">See when it's ready</td>
    <td align="center">Your seeds</td>
    <td align="center">Scan a packet</td>
    <td align="center">History</td>
  </tr>
</table>

The garden and seed packets shown are made-up samples.

## Download

Get the APK from the [latest release](https://github.com/justinasdourian/gardening-app/releases/latest), open it on an Android phone (Android 8 or later) and allow the install when asked. New releases install over old ones and keep your garden.

## What it does

- **Yard map.** The home screen is one pan-and-zoom map of all your beds. Press and hold open ground to add a bed, and double-tap and drag to zoom. Press and hold a bed, or tap its name, to move, rotate, rename or remove it (up to 20 active, 1 to 10 ft per side). Removing a bed that has history archives it.
- **Planting.** Tap open ground in a bed for a one-foot planting, drag its handles to size it, and say what's going in and whether it was sown or planted, with a plant count if planted. Press and hold a planting to pick it up and drop it anywhere it fits, in the same bed or another, or tap it to see its details and resize it. Plantings can't overlap, and edges snap flush to neighbors and the bed edge. Pinch to zoom until one foot fills the screen. Crops show as drawn icons on the bed, and planned crops appear as sketched outlines until they go in the ground. Screen readers get move and resize actions on the selected planting, including a move to another bed.
- **Seeds.** The Seeds tab keeps your seed packets: crop, variety, year, source and how much is left (Full, Some, Low or Empty). When you plant, you can link the planting to a packet. A packet with a crop in the ground can't be deleted. Packets also keep what they say about growing: days to maturity, days to sprout, planting depth and spacing. To add one, scan it: photograph the front and back, and the form fills in the crop, variety, year, seed count, source and growing info, for you to check and save. Save and scan another keeps the camera going through a whole box, a hint tells you when you already have a packet, and Scan to fill in completes the blank fields of a packet you typed. Photos are read on the phone and never stored. A planting linked to a packet shows when the packet expects it to be ready.
- **Notes.** Each planting has free-text notes, on the planting form and in its own editor.
- **History.** The Garden and History tabs switch between the map and every planting so far, newest first.

Not built yet: harvest dates and yield tracking. See the [backlog](docs/backlog.md).

## Stack

Native Kotlin, Jetpack Compose (Material 3) and Room. Android only, minSdk 26, targetSdk 36. Data is stored on the device.

## Build

Open the folder in Android Studio, or build from the command line. Use Android Studio's bundled JDK for `JAVA_HOME`, and put your SDK path in a gitignored `local.properties` (`sdk.dir=...`).

Full local check, the same one CI runs (Windows PowerShell shown):

```
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat spotlessApply spotlessCheck assembleDebug lint testDebugUnitTest
```

On macOS or Linux, run the same tasks with `./gradlew`. The debug APK lands in `app/build/outputs/apk/debug/`. It is a separate app, "Heirloom dev" (`com.gardeningapp.dev`), that installs next to the release app and keeps its own data.

## Docs

- [CLAUDE.md](CLAUDE.md): how work is organized in this repo
- [Code style](docs/code-style.md): conventions and CI checks
- [Decisions](docs/decisions/README.md), including [design decisions](docs/decisions/design.md)
- [Design system](docs/design-system.md)
- [Backlog](docs/backlog.md)
- [Docs index](docs/README.md): every PRD, tech spec and design, current and shipped

## License

Copyright (c) 2026 Justin Asdourian. Heirloom is source-available under the [PolyForm Noncommercial License 1.0.0](LICENSE.md). You're welcome to read the code, build it and use it for personal, noncommercial purposes. Commercial use needs written permission. The name, mark and icon aren't licensed for other apps.

The bundled Gabarito font is under the SIL Open Font License 1.1. See [NOTICE](NOTICE) for third-party terms.
