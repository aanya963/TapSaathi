# VS Code setup on this 8 GB Apple Silicon Mac

## Voice emulator update

`./scripts/start-emulator.sh` starts the `TapSaathVoice` virtual device if it
exists, otherwise the first one `emulator -list-avds` reports. To choose one, set
`TAPSAATH_AVD=<name>`. Voice features need a Google Play image, because plain AOSP
images have no speech engines. Keep only one emulator running at a time.

For voice, open emulator Extended Controls (three dots) → Microphone and enable
host microphone access. Allow macOS Microphone permission if prompted and grant
TapSaath Microphone permission inside Android. Hindi language data may need a
download in Android speech settings. Actual speech recognition requires user
verification; engine installation alone does not prove successful recognition.

## Original local-demo setup

The notes below describe the original author's machine; yours may differ.
Android Studio is optional. The tools are installed in:

```text
~/Library/Android/sdk
```

Installed for this project: ARM command-line tools, SDK Platform 37.0,
Build-Tools 36.0.0, Platform-Tools, Android Emulator, and one Android 16/API 36
ARM64 default system image. The emulator can run this API-37-targeted app because
the app supports Android API 26 and newer. This does not substitute for API 37
behavior testing before release.

The virtual device is named `TapSaath`: 720 × 1280, 2 CPU cores, 2048 MB RAM,
and a 4 GB data partition. macOS Hypervisor.Framework acceleration was verified.
It uses an AOSP image without Play Store; future speech recognition may require a
different image or a physical phone. No system-wide shell profile was modified.

## Everyday workflow

Open this folder in VS Code, then choose Terminal → New Terminal.
Build and run unit tests before opening the emulator to reduce peak memory:

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug --no-daemon
```

Start the emulator:

```sh
./scripts/start-emulator.sh
```

Keep that terminal open. Once the Android home screen appears, open a **second**
terminal in VS Code and install/launch the app:

```sh
./scripts/run-app.sh
```

The run script checks for an emulator, builds the debug APK, installs it, and opens
TapSaath. The initial build downloads dependencies; later builds use the cache.
Only one emulator should be running when using these scripts.

Close the emulator window when finished to reclaim RAM. Alternatively:

```sh
"$HOME/Library/Android/sdk/platform-tools/adb" -e emu kill
```

Snapshots are disabled to avoid storing the emulator RAM state. Each launch is a
cold boot. Gradle has at most two workers and parallel project execution is disabled.
Close memory-heavy apps if the Mac starts swapping or the emulator feels sluggish.
VS Code does not need an Android extension to run these terminal commands.

## SDK maintenance

Use the ARM native CLI and disable its optional usage metrics:

```sh
"$HOME/Library/Android/sdk/cmdline-tools/latest/bin/android" --no-metrics \
  --sdk="$HOME/Library/Android/sdk" sdk list
```

The API 37 package is named `platforms;android-37.0` (including `.0`). The older
`sdkmanager` command still runs but reports deprecation; the native `android sdk`
commands are its replacement. Avoid installing extra emulator images on this Mac
unless a specific test requires them.

See [VALIDATION.md](VALIDATION.md) for the actual build and device verification
record, and [TESTING.md](TESTING.md) for the demo checklist.
