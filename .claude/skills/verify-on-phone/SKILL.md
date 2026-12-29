---
name: verify-on-phone
description: Install the debug build on Justin's Pixel 9 Pro XL over Wi-Fi adb and check a finished feature works. Use once per feature, on the feature branch, before it merges to main, or for a fix to main that changes UI. Runs on the Lenovo only.
---

The phone connects to the Lenovo over Wi-Fi adb. `adb` is in the Android SDK's `platform-tools`.

1. Run `adb devices`. If the Pixel isn't listed, ask Justin for the IP and port from Developer options > Wireless debugging, then `adb connect <ip>:<port>`. The port changes when wireless debugging restarts.
2. Build and install: `.\gradlew.bat installDebug`. Debug builds are a separate app, "Heirloom dev" (`com.garden_planner.dev`), that installs next to the release app and has its own empty garden. Debug builds share the committed `app/debug.keystore`, so this installs over CI builds too. If install fails with a signature mismatch, uninstall once (`adb uninstall com.garden_planner.dev`), which clears the dev app's data, and say so.
Justin's own garden lives in a release app, `com.gardeningapp` or `com.garden_planner`. Never install, clear, force-stop or uninstall either. Test data goes in the dev app only; reset it with `adb shell pm clear com.garden_planner.dev`.

3. Clear old logs (`adb logcat -c`), launch the app, and walk the feature's new flows and states, including empty states. Screenshot only screens the feature or fix changes. Never re-shoot untouched areas: tests cover them.
4. Screenshot each step with `adb shell screencap -p /sdcard/shot.png` then `adb pull /sdcard/shot.png`. Don't pipe `exec-out` to a file in PowerShell: it re-encodes the bytes and corrupts the PNG. Downscale each screenshot to about 540 px wide before you read or send it (every turn re-reads images), then look at each one.
5. Check `adb logcat -d *:E` for crashes and ANRs.
6. Read the current font scale (`adb shell settings get system font_scale`), then repeat the changed screens at the largest one (`adb shell settings put system font_scale 2.0`, the top setting on Android 14 and later). Labels must not wrap or clip. Always put back the value you read, even if a step failed: this is Justin's own phone.
7. Before sending, check every shot for wrapped or cut-off labels, covered controls and content off screen. Fix those first, with a test where one can catch it.
8. Post what you checked and all screenshots at once, with any gap against the design. Finish every screen before sending: the designer won't review a partial set. On a repeat round, send only changed or requested screens, with a list of what changed. Keep the report under 200 words.

Don't screenshot Justin's home screen: it shows his photo and his apps. Before each scripted tap or screenshot, check that `dumpsys activity activities | grep topResumedActivity` names `com.garden_planner.dev`: one Back too many leaves the app, and the next taps land on his phone. To check the launcher icon and label, search the app drawer for "Heirloom dev" (gold icon) (`adb shell input keyevent KEYCODE_ALL_APPS`, then `input text Garden`). If another change is waiting on the phone, pull its APK first (`adb shell pm path com.garden_planner.dev`) and reinstall it when you finish.
