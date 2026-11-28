#!/bin/sh
set -eu
sdk_dir="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
adb="$sdk_dir/platform-tools/adb"
emulator="$sdk_dir/emulator/emulator"
avd_name="${TAPSAATH_AVD:-TapSaathVoice}"
if [ ! -x "$emulator" ]; then echo "Android emulator is not installed at $emulator" >&2; exit 1; fi
"$adb" start-server >/dev/null
existing=$("$adb" devices | awk '$1 ~ /^emulator-/ && $2=="device" {print $1;exit}')
if [ -n "$existing" ]; then
    echo "An emulator is already connected: $existing"
    "$adb" -s "$existing" emu avd hostmicon
    echo "Mac microphone forwarding enabled. TapSaath still requires its own microphone permission."
    exit 0
fi
"$emulator" -avd "$avd_name" -memory 2048 -cores 2 -no-snapshot -no-boot-anim &
emulator_pid=$!
mic_job=""
cleanup() {
    [ -z "$mic_job" ] || kill "$mic_job" 2>/dev/null || true
    kill "$emulator_pid" 2>/dev/null || true
}
trap cleanup EXIT INT TERM
(
    attempts=0
    while [ "$attempts" -lt 120 ]; do
        if "$adb" -e get-state >/dev/null 2>&1; then
            "$adb" -e emu avd hostmicon
            echo "Mac microphone forwarding enabled. Approve macOS microphone access if prompted."
            exit 0
        fi
        attempts=$((attempts+1))
        sleep 2
    done
    echo "Microphone forwarding not ready. Enable it in emulator ⋯ > Microphone." >&2
) &
mic_job=$!
wait "$emulator_pid"
