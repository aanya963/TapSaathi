# Development guide for a first native Android app

## Install and open

Download [Android Studio for Apple Silicon](https://developer.android.com/studio),
move the app into `/Applications`, and launch it. Use the Standard setup to install
the SDK. Unlike a web app, Android code is compiled into an APK installed on an
emulator or device. Gradle resolves libraries, compiles Kotlin and resources, runs
tests, and packages the APK; the included wrapper pins its version.

Open your copy of the project folder in Android Studio. Wait for Gradle sync.
Use a current stable Studio version supporting AGP 9.2. Choose its embedded JDK
under Settings → Build Tools → Gradle. The project uses AGP built-in Kotlin,
so **do not add a separate `org.jetbrains.kotlin.android` plugin**.

The pinned toolchain is AGP 9.2.1, Gradle 9.4.1, Kotlin/Compose compiler 2.2.10,
and Compose BOM 2025.08.01. The BOM aligns Compose library versions; lifecycle,
Activity and DataStore are separately pinned in `app/build.gradle.kts`.
See [AGP 9.2 compatibility](https://developer.android.com/build/releases/agp-9-2-0-release-notes),
[built-in Kotlin](https://developer.android.com/build/migrate-to-built-in-kotlin),
[Compose BOM mapping](https://developer.android.com/develop/ui/compose/bom/bom-mapping),
and [Android 17 setup](https://developer.android.com/about/versions/17/setup-sdk).
These are verified release lines, not a claim that each dependency is the newest.

## SDK and emulator

Tools → SDK Manager → SDK Platforms: install API **37**.
SDK Tools: install Build-Tools **36.0.0**, Platform-Tools, Emulator and Command-line
Tools (latest). The typical SDK path is `~/Library/Android/sdk`.

Device Manager → Create Virtual Device → Pixel → API 37 **ARM64** image → Finish.
Boot the device and click Run with the `app` configuration selected. On a low-memory
MacBook Air use one emulator at a time, or use a physical device.
Also test API 26 eventually: it is the minimum supported Android version.

Optional terminal SDK installation after command-line tools exist:

```sh
export JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home'
export ANDROID_HOME="$HOME/Library/Android/sdk"
"$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" \
  'platforms;android-37.0' 'build-tools;36.0.0' 'platform-tools' 'emulator'
"$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" --licenses
```

Review and accept licenses interactively. If `latest/bin/sdkmanager` is absent,
install Android SDK Command-line Tools in SDK Manager rather than inventing a path.
Android Studio can create ignored `local.properties` containing your SDK path.

## Build, test and install

```sh
# Run from the project folder. Use `adb -d` (phone) or `adb -e` (emulator) if both are connected.
export JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home'
export ANDROID_HOME="$HOME/Library/Android/sdk"
./gradlew --version
./gradlew :app:testDebugUnitTest :app:assembleDebug
"$ANDROID_HOME/platform-tools/adb" devices
"$ANDROID_HOME/platform-tools/adb" install -r "$HOME/Library/Caches/TapSaath/app-build/outputs/apk/debug/app-debug.apk"
"$ANDROID_HOME/platform-tools/adb" shell am start -n in.tapsaath/.MainActivity
```

Unit test reports: `~/Library/Caches/TapSaath/app-build/reports/tests/testDebugUnitTest/index.html`.
To test domain code without the SDK, use `./gradlew -p tools/domain-tests test`;
reports are at `tools/domain-tests/build/reports/tests/test/index.html`.

For a physical phone, enable Developer options by tapping Build number seven times
(its location varies). Enable USB debugging, connect a data-capable USB cable, and
approve the computer authorization prompt. Select the phone in Studio and click Run,
or use the adb commands above. This prototype does not require installing from a
store, activating a paid developer account or granting sensitive app permissions.

## Project concepts

- `MainActivity` is the Android entry point, analogous to a top-level app host.
- Compose functions are declarative UI. `remember` holds local UI state, while
  ViewModel and StateFlow hold the active session independently of composition.
- `GuidanceEngine.reduce(session, command)` is a pure state reducer. Add transitions
  here with tests rather than distributing behavior across click handlers.
- `DemoWorkflowRepository` contains content keys, not language-specific text.
- `values/strings.xml` is Hinglish/default UI; `values-hi/strings.xml` is Hindi.
  `ContentStrings.kt` maps workflow keys to generated `R.string` IDs explicitly.
- DataStore is asynchronous persistent preferences, not a database. Only language
  is stored. No screenshot, task history or user transcript is persisted.
- Android resources are compiled; malformed XML or missing resource names are build
  failures. Keep both locales aligned and run `scripts/check-resources.py`.
- Gradle Kotlin DSL (`*.gradle.kts`) configures builds, not app behavior. The wrapper
  downloads Gradle once. Never commit `local.properties`, `.gradle`, APKs or secrets.

For work with a coding assistant, request one milestone at a time, state expected
behavior, and ask it to run the commands in README and report exactly what passed.
Review changes using `git diff` (once files are tracked) and Android Studio before
committing. Do not paste API secrets or personal screenshots into development tasks.
No special assistant configuration is required by this repository.

## Permissions

This milestone requests **none**. Later microphone access needs an in-app explanation
and runtime permission; denial must leave typed/manual controls usable. Screen
capture uses a separate system consent flow and session-scoped foreground service,
not a blanket manifest permission granting invisible recording. Overlays require
special Settings access and may be blocked on protected screens. Notifications and
foreground services have version-specific requirements. Introduce and verify each
permission with its feature, rather than asking during initial launch now.

## Gemini and Cloudflare later

There is intentionally no backend directory, API client, key field or networking
permission yet. Milestone 4 will create `backend/` as a separate TypeScript Worker
project with `POST /api/guide`, request/response validation and configurable model.
Before creating credentials or connecting a model, verify the **account-specific**
free-tier eligibility, regional availability, limits and data-use terms. Do not add
billing or assume a named model remains free. Keep local demo as a no-key fallback.

The future Worker secret must remain server-side. Prepare a private, access-controlled
endpoint before deployment; a publicly callable AI proxy can exhaust quota even
when its Gemini key is hidden. Never store a reusable backend secret in the APK.
Use strict size/dimension limits, per-client rate limits, timeouts and clear quota
errors. Never fall back to a paid model. Do not log screenshots or save uploads.
Only dummy, non-sensitive test screens may be sent in the initial integration.
Deployment commands and current model selection will be documented **when that
milestone is implemented and validated**; they are not prerequisites to run this app.

## Common problems

| Symptom | Action |
|---|---|
| SDK location not found | Open in Studio and install the SDK; set `ANDROID_HOME` or ignored `local.properties`. |
| Plugin requires a different Gradle version | Run the included `./gradlew`; do not use an unrelated system Gradle. |
| Java/toolchain error | Select Studio’s embedded JDK and export the same `JAVA_HOME` for terminal builds. |
| Dependency download/connection timeout | Check network, VPN/proxy and Studio offline mode; first sync needs network. Retry `./gradlew --refresh-dependencies`. |
| Platform android-37 missing | Install SDK Platform API 37 in SDK Manager. |
| SDK license not accepted | Run the `sdkmanager --licenses` command and review the licenses. |
| Emulator is slow or cannot boot | Use an ARM64 image on Apple Silicon, free memory/disk, cold boot in Device Manager, or use a phone. |
| adb shows unauthorized | Unlock the phone and approve USB debugging; reconnect the cable. |
| More than one adb target | Use `adb -s DEVICE_SERIAL install -r …` with the serial from `adb devices`. |
| Hindi voice unavailable | This milestone has no speech; later builds must test voice/recognition availability instead of assuming it. |
| Demo progress disappears after process death | Expected: only language is persisted in this milestone. |
