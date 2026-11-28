#!/bin/sh
set -eu
sdk_dir="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
adb="$sdk_dir/platform-tools/adb"
echo "Connected emulator:"
"$adb" -e emu avd name
echo "Speech recognition services:"
"$adb" -e shell cmd package query-services --brief -a android.speech.RecognitionService
echo "Text-to-speech engines:"
"$adb" -e shell cmd package query-services --brief -a android.intent.action.TTS_SERVICE
echo "To enable your Mac microphone, use emulator Extended Controls > Microphone > Enable Host Microphone Access."
