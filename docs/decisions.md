# Decisions log

Newest first. Each entry records what we decided and why, so we don't relitigate it later.

## 2026-12-05: One crop type per square in v1

Each one-foot square holds a single crop type plus its planting date. This matches how square-foot gardening is usually laid out and keeps the data model simple. Multiple crops per square (interplanting) can come later if we need it.

## 2026-12-05: Native Android in Kotlin, no cross-platform

This is a personal app and everyone using it is on Android. iOS might come up months or years from now, and if it does we'll deal with it then. Kotlin + Jetpack Compose is the standard Android stack and avoids the overhead of a cross-platform framework.

## 2026-12-05: Room for local storage

Garden data lives on the device. Room is the standard Android persistence library and works well with Compose and Kotlin coroutines. No backend or sync for now.
