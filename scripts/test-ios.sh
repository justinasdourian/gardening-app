#!/usr/bin/env bash
# Runs the iPhone UI test on a new simulator, for .github/workflows/ios.yml. Needs a Mac with the Xcode
# project already generated. Screenshots, a video and the zipped app go to iosApp/build/results.
# Usage: scripts/test-ios.sh <device name> <iOS version, or major version>
set -euo pipefail
cd "$(dirname "$0")/.."
device="$1"
version="$2"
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

xcrun simctl io "$id" recordVideo --codec h264 --force "$results/test.mp4" &
recorder=$!
# The recorder only writes a playable file when it is interrupted.
trap 'kill -INT $recorder 2>/dev/null; wait $recorder 2>/dev/null || true' EXIT

# xcodebuild hands TEST_RUNNER_ variables to the test, without the prefix.
TEST_RUNNER_SHOTS_DIR="$results" xcodebuild test \
    -project iosApp/iosApp.xcodeproj \
    -scheme Heirloom \
    -destination "platform=iOS Simulator,id=$id" \
    -derivedDataPath iosApp/build/derived

app=iosApp/build/derived/Build/Products/Debug-iphonesimulator/Heirloom.app
ditto -c -k --keepParent "$app" "$results/Heirloom-simulator.zip"
