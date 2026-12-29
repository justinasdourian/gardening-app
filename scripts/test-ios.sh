#!/usr/bin/env bash
# Runs the iPhone UI tests on a new simulator. Needs a Mac with the Xcode project already generated.
# Screenshots, a video and the zipped app go to iosApp/build/results.
# Usage: scripts/test-ios.sh <device name> <iOS version, or major version> [default|largest]
# With no text size it runs the short test, for .github/workflows/ios.yml. With one it runs the tour of every
# screen at that size, for .github/workflows/ios-tour.yml.
set -euo pipefail
cd "$(dirname "$0")/.."
device="$1"
version="$2"
text="${3:-}"
results="$PWD/iosApp/build/results"
mkdir -p "$results"

runtime=$(xcrun simctl list runtimes --json | python3 -c '
import json, sys
wanted = sys.argv[1]
found = [r for r in json.load(sys.stdin)["runtimes"] if r["isAvailable"] and r["platform"] == "iOS"
         and (r["version"] == wanted or r["version"].startswith(wanted + "."))]
found.sort(key=lambda r: [int(p) for p in r["version"].split(".")])
print(found[-1]["identifier"] if found else "")
' "$version")
if [ -z "$runtime" ]; then
    echo "No iOS $version simulator here. Installed:"
    xcrun simctl list runtimes
    exit 1
fi
id=$(xcrun simctl create "test phone" "$device" "$runtime")
xcrun simctl boot "$id"
xcrun simctl bootstatus "$id" >/dev/null
# A new keyboard offers a lesson in slide typing over the first form, which hides it from the test.
xcrun simctl spawn "$id" defaults write com.apple.keyboard.preferences DidShowContinuousPathIntroduction -bool true

xcrun simctl io "$id" recordVideo --codec h264 --force "$results/test.mp4" &
recorder=$!
# The recorder only writes a playable file when it is interrupted.
trap 'kill -INT $recorder 2>/dev/null; wait $recorder 2>/dev/null || true' EXIT

run_tests() {
    # xcodebuild hands TEST_RUNNER_ variables to the test, without the prefix.
    TEST_RUNNER_SHOTS_DIR="$results" TEST_RUNNER_SAMPLE_GARDEN="$garden" \
        TEST_RUNNER_TEXT_SIZE="$text" xcodebuild test \
        -project iosApp/iosApp.xcodeproj \
        -scheme Heirloom \
        -destination "platform=iOS Simulator,id=$id" \
        -derivedDataPath iosApp/build/derived \
        "$@"
}

if [ -z "$text" ]; then
    garden=
    run_tests -skip-testing:HeirloomUITests/TourUITests
else
    garden="$PWD/iosApp/build/garden.db"
    mkdir -p iosApp/build
    python3 scripts/make-sample-garden.py "$garden"
    if [ "$text" = largest ]; then
        xcrun simctl ui "$id" content_size accessibility-extra-extra-extra-large
    fi
    # Both runs happen even when the first finds problems, so one run shows all of them.
    failed=0
    run_tests -only-testing:HeirloomUITests/TourUITests -skip-testing:HeirloomUITests/TourUITests/testI_ReducedMotion ||
        failed=1
    xcrun simctl spawn "$id" defaults write com.apple.Accessibility ReduceMotionEnabled -bool true
    run_tests -only-testing:HeirloomUITests/TourUITests/testI_ReducedMotion || failed=1
fi

# The app's own output, which holds the message of a Kotlin crash, is inside the result bundle.
number=0
for bundle in iosApp/build/derived/Logs/Test/*.xcresult; do
    number=$((number + 1))
    xcrun xcresulttool export diagnostics --path "$bundle" --output-path iosApp/build/diagnostics-$number >/dev/null || continue
    find iosApp/build/diagnostics-$number -name 'StandardOutputAndStandardError*' -path '*com.gardeningapp*' |
        while read -r log; do cat "$log" >>"$results/app-output.txt"; done
done

# A crash on a simulator leaves its report on the Mac.
cp "$HOME"/Library/Logs/DiagnosticReports/Heirloom*.ips "$results/" 2>/dev/null || true

app=iosApp/build/derived/Build/Products/Debug-iphonesimulator/Heirloom.app
ditto -c -k --keepParent "$app" "$results/Heirloom-simulator.zip"
if [ -n "$text" ]; then exit "$failed"; fi
