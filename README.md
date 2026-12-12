<p align="center"><img src="docs/brand/heirloom/packet.svg" alt="Heirloom seed packet" width="240"></p>

# Heirloom

A personal Android app for tracking a home garden. Lay out your beds on a map of your yard, then plant, plan and keep notes on every square.

## Download

Get the APK from the [latest release](https://github.com/justinasdourian/gardening-app/releases/latest), open it on an Android phone (Android 8 or later) and allow the install when asked. New releases install over old ones and keep your garden.

## What it does

- **Yard map.** The home screen is one pan-and-zoom map of all your beds. Add, move, rotate, rename and remove beds (up to 20 active, 1 to 10 ft per side). Removing a bed that has history archives it.
- **Planting.** Tap a square to plant a crop or plan one for later. Crops show as drawn icons on the bed, and planned crops appear as sketched outlines until they go in the ground.
- **Notes.** Each planting has free-text notes that save as you type.
- **History.** The Garden and History tabs switch between the map and every planting so far, newest first.

Not built yet: seed inventory, harvest dates and yield tracking. See the [backlog](docs/backlog.md).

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
- [Decisions](docs/decisions.md) and [design decisions](docs/design-decisions.md)
- [Design system](docs/design-system.md)
- [Backlog](docs/backlog.md)
- Product and tech specs: [V1](docs/prd-v1.md), [multi-bed](docs/prd-multi-bed.md) ([spec](docs/tech-spec-multi-bed.md)), [history](docs/prd-history.md) ([spec](docs/tech-spec-history.md)), [restyle](docs/tech-spec-restyle.md), [Heirloom rebrand](docs/tech-spec-heirloom.md)

## License

Copyright (c) 2026 Justin Asdourian. Heirloom is source-available under the [PolyForm Noncommercial License 1.0.0](LICENSE.md). You're welcome to read the code, build it and use it for personal, noncommercial purposes. Commercial use needs written permission. The name, mark and icon aren't licensed for other apps.

The bundled Gabarito font is under the SIL Open Font License 1.1. See [NOTICE](NOTICE) for third-party terms.
