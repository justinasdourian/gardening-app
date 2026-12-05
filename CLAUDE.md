# Gardening App

Personal Android app (Kotlin, Jetpack Compose, Room) for tracking a home garden. Product scope is in `docs/prd-v1.md`. Past technical decisions are in `docs/decisions.md`, so read them before changing the data layer.

## Code conventions

Follow these on every change. CI enforces most of them.

@docs/code-style.md

## Working here

- Before pushing, run `./gradlew spotlessApply`. If the Android SDK isn't available locally, CI (`.github/workflows/build.yml`) is the source of truth for build, lint and tests.
- A Room schema change edits `app/schemas` and needs a migration and a migration test once the app has shipped. See `docs/decisions.md`.
- Record any decision with real alternatives in `docs/decisions.md`, in the same PR.
