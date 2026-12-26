#!/usr/bin/env bash
# Temporary: repeats the two tests that lead to Mark planted, on a new simulator each time, keeping
# logs and video of the failures. Removed before merging.
set -uo pipefail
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
common=(-project iosApp/iosApp.xcodeproj -scheme Heirloom -derivedDataPath iosApp/build/derived)
xcodebuild build-for-testing "${common[@]}" -destination "generic/platform=iOS Simulator" || exit 1

start=$(date +%s)
fails=0
for i in $(seq 1 30); do
    # Stops in time to upload what it found.
    if (($(date +%s) - start > 6000 || fails >= 3)); then break; fi
    id=$(xcrun simctl create "test phone $i" "$device" "$runtime")
    xcrun simctl boot "$id"
    xcrun simctl bootstatus "$id" >/dev/null
    out="$results/run-$i"
    mkdir -p "$out"
    xcrun simctl io "$id" recordVideo --codec h264 --force "$out/test.mp4" &
    recorder=$!
    if TEST_RUNNER_SHOTS_DIR="$out" xcodebuild test-without-building "${common[@]}" \
        -destination "platform=iOS Simulator,id=$id" \
        -only-testing:HeirloomUITests/GardenUITests/testFirstPlanting \
        -only-testing:HeirloomUITests/GardenUITests/testReminderNotifications >"$out/xcodebuild.log" 2>&1; then
        passed=yes
    else
        passed=no
    fi
    kill -INT $recorder 2>/dev/null
    wait $recorder 2>/dev/null
    xcrun simctl spawn "$id" log show --last 15m --style compact \
        --predicate 'eventMessage CONTAINS "HLDBG" OR eventMessage CONTAINS "com.gardeningapp" OR process == "Heirloom"' \
        >"$out/device.log" 2>&1
    echo "=== run $i passed=$passed"
    grep -E "HLDBG" "$out/device.log" | cut -c1-200
    if [ $passed = no ]; then
        fails=$((fails + 1))
        grep -E "error:" "$out/xcodebuild.log"
        cp ~/Library/Logs/DiagnosticReports/Heirloom* "$out/" 2>/dev/null
        gzip "$out/device.log"
    else
        rm -rf "$out"
    fi
    echo "run $i passed=$passed" >>"$results/summary.txt"
    xcrun simctl delete "$id"
done
cat "$results/summary.txt"
exit $((fails > 0))
