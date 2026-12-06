# Gardening App

A personal Android app for tracking a home garden: what's growing, seed inventory, and future plans.

## Status

The data layer (Room database and `GardenRepository`) and the yard map are done: add beds to a to-scale yard you can pan and zoom, and plant, view, edit and clear any square. Beds can be moved by dragging, rotated, renamed and removed from an edit tray. A bed with crops can't be removed until they are cleared, and removing a bed with history archives it. The multi-bed work in `docs/tech-spec-multi-bed.md` is complete.

Each square holds one crop type and its planting date. A yard holds up to 20 beds, each 1 to 10 ft per side.

## Stack

- Kotlin, Jetpack Compose (Material 3)
- Room for local storage
- Android Gradle Plugin 9.5, Gradle 9.6, built-in Kotlin, KSP
- minSdk 26, targetSdk 36, compileSdk 37.1 (current Compose libraries require it)

## Build

Open the folder in Android Studio, or from the command line:

```
./gradlew assembleDebug        # build
./gradlew testDebugUnitTest    # unit tests
./gradlew spotlessApply        # format
```

The APK lands in `app/build/outputs/apk/debug/`. GitHub Actions checks formatting, lint and tests on every pull request and push to `main`, and uploads the debug APK as an artifact.

## Docs

- [V1 PRD](docs/prd-v1.md)
- [Decisions log](docs/decisions.md)
- [Code style](docs/code-style.md)
