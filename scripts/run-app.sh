#!/bin/sh
set -eu
project_dir=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
cd "$project_dir"
sdk_dir="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
adb="$sdk_dir/platform-tools/adb"
if [ ! -x "$adb" ]; then
    echo "ADB is missing at $adb. Check ANDROID_HOME." >&2
    exit 1
fi
"$adb" start-server >/dev/null
# A running emulator may take a while to register with ADB or finish booting.
echo "Connecting to emulator using $adb …"
attempt=0
serial=""
while [ "$attempt" -lt 45 ]; do
    devices=$("$adb" devices)
    count=$(printf '%s\n' "$devices" | awk '$1 ~ /^emulator-/ {n++} END {print n+0}' )
    if [ "$count" -gt 1 ]; then
        echo "More than one emulator is running. Close the extra emulator and retry." >&2
        exit 1
    fi
    serial=$(printf '%s\n' "$devices" | awk '$1 ~ /^emulator-/ && $2 == "device" {print $1; exit}' )
    if [ -n "$serial" ]; then
        boot=$("$adb" -s "$serial" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)
        if [ "$boot" = "1" ]; then break; fi
    fi
    if [ $((attempt % 5)) -eq 0 ]; then
        echo "Waiting for emulator connection and Android boot…"
    fi
    attempt=$((attempt + 1))
    sleep 2
done
if [ "$attempt" -eq 45 ]; then
    "$adb" devices -l
    echo "Emulator did not become ready. Keep its Android window open; check the emulator terminal for errors." >&2
    echo "If no emulator is running, run ./scripts/start-emulator.sh in another terminal." >&2
    exit 1
fi
echo "Connected to $serial."
# Recover from numbered copies of generated DEX files, which break D8 merging.
build_dir="$HOME/Library/Caches/TapSaath/app-build"
duplicate_dex=$(find "$build_dir/intermediates/project_dex_archive" -name '* [0-9]*.dex' -print -quit 2>/dev/null || true)
if [ -n "$duplicate_dex" ]; then
    echo "Duplicate generated build files found; rebuilding cleanly."
    ./gradlew :app:clean :app:assembleDebug --no-daemon
else
    ./gradlew :app:assembleDebug --no-daemon
fi
"$adb" -s "$serial" install -r "$build_dir/outputs/apk/debug/app-debug.apk"
"$adb" -s "$serial" shell am force-stop in.tapsaath
"$adb" -s "$serial" shell am start -W -n in.tapsaath/.MainActivity

# am start can succeed even if composition crashes immediately afterward.
sleep 3
if ! "$adb" -s "$serial" shell pidof in.tapsaath >/dev/null; then
    echo "TapSaath exited after launch. Recent Android crash details:" >&2
    "$adb" -s "$serial" logcat -b crash -d -t 50
    exit 1
fi
echo "TapSaath is running."
