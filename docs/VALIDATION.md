# Verification record

## Latest integrated prototype

Android compilation and 17 unit tests passed after adding microphone diagnostics,
Hindi control variants, live-session pause controls and explicit completion.
Backend TypeScript and 11 validation tests passed; 153 bilingual strings passed
resource checks.
A real request through the deployed private Cloudflare Worker using only the
generated dummy settings image returned HTTP 200 and guidance to tap FONT SIZE
with gemini-3.5-flash-lite. No personal phone screenshot was used in that test.
The selected model was verified against current official free-tier pricing and
account availability with billing off. Native capture and microphone foreground
services were observed running in the earlier integration.

Mac microphone input is the built-in microphone; gain was observed around 28%.
Emulator startup now re-enables host microphone forwarding. The app now displays
RMS audio levels when the provider emits them, partial/final recognized words,
and distinct audio/no-speech/busy/network/language errors. Local wake recording
is explicitly released before platform recognition starts. The user subsequently
confirmed the meter moves and recognized words appear. The user also confirmed
that sharing a non-sensitive test screen and selecting Analyze this screen gives
an instruction about the visible screen. The user then enabled Hands-free and
confirmed “Hello Assistant” triggers the beep and recognizes the subsequent
request. Accurate cross-app highlights, varied accents, false activations and
long-running/background reliability still require broader manual QA. These user
confirmations validate the tested emulator flow, not production reliability.

See CURRENT-PROTOTYPE.md. Older records below describe previous milestones.

## Floating guidance update

Built the WindowManager overlay and specialUse foreground service successfully;
14 unit tests passed and 106 bilingual resource strings passed structural checks.
Granted overlay access through Android Settings and notification permission via
the system dialog. Visually verified the bubble over Android Home, expanded task
selection, and photo guidance advancing from step 1 to step 2 while the Activity
was in the background. Confirmed the service reported `isForeground=true`.
A first-render duplicate-window race was found and fixed during emulator checks.
Background microphone, wake word, real-screen analysis, overlay denial/revocation
and all device/vendor cases remain unverified or unimplemented as documented.
Generated build output now lives in `~/Library/Caches/TapSaath/app-build`, avoiding
repeated numbered file duplicates under Desktop.

## Host microphone test status

The new Google Play emulator launched TapSaath and invoked the recognition service.
Recognition logs reported NO_SPEECH_DETECTED; the emulator audio HAL repeatedly
reported `pcm_readi ... I/O error`. Host microphone routing was enabled, but actual
audio capture remains unresolved. macOS Microphone privacy settings were opened
for the user to check access, followed by emulator Extended Controls microphone
routing. Do not interpret service availability as end-to-end voice success.

## Voice emulator replacement

Installed official `system-images;android-36;google_apis_playstore;arm64-v8a`
and created `TapSaathVoice` at 720p / 2048 MB RAM / two cores. Stopped the old
AOSP emulator before starting it. Verified two RecognitionService implementations
and one Google TTS service; default recognizer is GoogleTTSRecognitionService.
Enabled emulator host microphone routing. Actual user-spoken Hindi recognition
and audible output are not yet claimed as verified.

## Startup crash correction

Crash logs identified `No ActivityResultRegistryOwner was provided` during
composition of the microphone permission launcher. The localized resource context
now explicitly preserves the Activity result registry and back dispatcher owners.
The repaired APK compiled, all 14 unit tests passed, and a cold emulator launch
remained alive after 10 seconds with the home screen present in the UI hierarchy.
The run script now checks process survival after launch instead of treating
`am start` success alone as proof of a healthy app.

## Voice update

Native voice-enabled APK compiled successfully. Android Gradle tests: 14 passed
(11 guidance, 3 parser). Resource checks: 97 strings in each locale. Microphone
is now the only requested permission. Emulator service queries returned no
RecognitionService and no TTS_SERVICE. End-to-end microphone and spoken output
remain unverified and unavailable on this AOSP image until speech providers are installed.
See VOICE.md for implementation, privacy, device requirements and test steps.

## Latest setup result — 13 November 2026

Android SDK and the ARM64 TapSaath emulator are now installed.
`./gradlew :app:testDebugUnitTest :app:assembleDebug --no-daemon --max-workers=2`
completed successfully: 11 tests, zero failures/errors, debug APK generated.
APK installation succeeded and MainActivity launched successfully. The home and
text-size guidance screens were visually observed in the running emulator.
The emulator briefly showed a System UI ANR during initial use; it was dismissed.
This is a launch/screen smoke check, not the full manual QA checklist.
See [VSCODE.md](VSCODE.md) for the installed setup and run commands.

The earlier SDK/download blockers below are historical and resolved.

## Initial verification record

Checked 13 November 2026.

## Executed successfully

- `python3 scripts/check-resources.py`: 83 matching default/Hindi resource keys,
  matching format arguments, resource references and all demo content; manifest
  has no requested permissions.
- `sh -n gradlew`: Unix wrapper shell syntax.
- `python3 -m zipfile -t gradle/wrapper/gradle-wrapper.jar`: wrapper JAR archive integrity.
- Pure Kotlin source compilation with **Kotlin compiler 2.2.10**, JVM target 17:
  `Guidance.kt`, `DemoWorkflowRepository.kt`, and `GuidanceEngineTest.kt`.
- **JUnit 4.13.2: OK (11 tests)** against those compiled application sources.
- Git repository initialized. No commit or remote was created.

## Test runner details

The Gradle wrapper distribution fetch timed out before Gradle could run. A bounded
retry from the official download host also timed out. To test independently, the
Kotlin compiler and its runtime dependencies, JUnit and Hamcrest were downloaded
from Maven Central into `/tmp/tapsaath-kotlin`, outside the repository. The compiler
was executed with JDK 25 and generated Java 17 bytecode. Only JDK compatibility
warnings appeared; compilation and JUnit exited successfully.

Exact compile/test commands used after downloading those dependencies:

```sh
java -cp '/tmp/tapsaath-kotlin/*' org.jetbrains.kotlin.cli.jvm.K2JVMCompiler \
  -no-stdlib -no-reflect -jvm-target 17 \
  -classpath '/tmp/tapsaath-kotlin/stdlib.jar:/tmp/tapsaath-kotlin/junit.jar:/tmp/tapsaath-kotlin/hamcrest.jar:/tmp/tapsaath-kotlin/annotations.jar' \
  -d /tmp/tapsaath-kotlin/classes \
  app/src/main/java/in/tapsaath/domain/Guidance.kt \
  app/src/main/java/in/tapsaath/data/DemoWorkflowRepository.kt \
  app/src/test/java/in/tapsaath/domain/GuidanceEngineTest.kt
java -cp '/tmp/tapsaath-kotlin/classes:/tmp/tapsaath-kotlin/*' \
  org.junit.runner.JUnitCore in.tapsaath.domain.GuidanceEngineTest
```

For ordinary development use the included SDK-independent Gradle test project:
`./gradlew -p tools/domain-tests test`. That Gradle runner itself has not executed
successfully in this environment; its tests and production sources were verified
using the direct compiler above. Temporary downloads are not required by the app.

## Not executed / not claimed

- Android app compilation, resource linking, lint, debug APK assembly or installation.
- Compose rendering, emulator, phone, TalkBack, rotation or large-font manual testing.
- Gradle dependency resolution for the Android module.
- DataStore persistence behavior on a device.
- Voice, screen capture, overlays, API integration or automatic detection: these
  features are deliberately not implemented, so their tests are deferred.

## Environment blockers and next commands

Initial inspection found JDK 25.0.2 but no Android Studio in `/Applications`, no SDK
at `/Users/aanya/Library/Android/sdk`, no system Gradle, and no installed Kotlin CLI.
The official Gradle wrapper is now included and pinned with a distribution SHA-256.
No SDK or IDE installation was attempted.

After following [DEVELOPMENT.md](DEVELOPMENT.md):

```sh
cd '/Users/aanya/Desktop/Phone Saathi'
export JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home'
export ANDROID_HOME="$HOME/Library/Android/sdk"
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

Then run [TESTING.md](TESTING.md) on an emulator and phone. Until that succeeds,
Milestone 0’s Android-build gate and Milestone 1’s device QA gate remain open.
