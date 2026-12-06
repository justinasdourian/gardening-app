---
name: verify-on-phone
description: Install the debug build on Justin's Pixel 9 Pro XL over Wi-Fi adb and check a change works. Use before asking to merge any UI change, and for the designer's UX sign-off.
---

The phone connects to the Lenovo over Wi-Fi adb. `adb` is in the Android SDK's `platform-tools`.

1. Run `adb devices`. If the Pixel isn't listed, ask Justin for the IP and port from Developer options > Wireless debugging, then `adb connect <ip>:<port>`. The port changes when wireless debugging restarts.
2. Build and install: `.\gradlew.bat installDebug`. Debug builds share the committed `app/debug.keystore`, so this installs over CI builds too. If install fails with a signature mismatch, uninstall once (`adb uninstall com.gardeningapp`), which clears app data, and say so.
3. Clear old logs (`adb logcat -c`), launch the app, and walk the changed flow, including its empty state.
4. Screenshot each step: `adb exec-out screencap -p > shot.png`. Look at every screenshot.
5. Check `adb logcat -d *:E` for crashes and ANRs.
6. Repeat the changed screens at the largest font scale (`adb shell settings put system font_scale 2.0`, the top setting on Android 14 and later), then reset it to `1.0`. Labels must not wrap or clip.
7. Report what you checked, with the screenshots, and any gap against the design.
