# Gardening App

A personal Android app for tracking a home garden: what's growing, seed inventory, and future plans.

## Status

Workspace skeleton only. The app builds and shows a placeholder screen. No product features yet.

V1 target: one 4x8 bed shown as 32 one-foot squares. Each square holds one crop type and its planting date.

## Stack

- Kotlin, Jetpack Compose (Material 3)
- Room for local storage (wired up, no entities yet)
- Android Gradle Plugin 9.5, Gradle 9.6, built-in Kotlin, KSP
- minSdk 26, targetSdk 36, compileSdk 37.1 (current Compose libraries require it)

## Build

Open the folder in Android Studio, or from the command line:

```
./gradlew assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/`. GitHub Actions builds every push to `main` and uploads the debug APK as an artifact.

## Docs

- [V1 PRD](docs/prd-v1.md)
- [Decisions log](docs/decisions.md)
