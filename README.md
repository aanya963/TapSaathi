# TapSaath

**Current implementation and verification steps:** [CURRENT-PROTOTYPE.md](docs/CURRENT-PROTOTYPE.md).
The latest build includes real native speech input, opt-in local Hello Assistant
wake detection, consent-based screen capture, a protected Gemini vision connection,
and the redesigned app/floating interface. See that guide for limits and tests.
For a release-signed APK and tester installation steps, see [SHARING.md](docs/SHARING.md).
The older milestone notes below are historical.

Floating guidance is now implemented: [how to enable it](docs/FLOATING.md).
It stays over other apps and shares the current manual demo task. It does not
read their screens unless you start screen sharing. The hands-free wake phrase is
“Hello Assistant”; “Hello Saathi” is not supported.
Generated Android build output now uses `~/Library/Caches/TapSaath/app-build`
to avoid recurring numbered duplicate files in the Desktop folder.

**Say what you want to do. We’ll guide you through.**

Native Kotlin + Jetpack Compose Android prototype, package `in.tapsaath`.
Milestones 0–1 plus native voice foundation: three deterministic demo workflows,
push-to-talk Hindi recognition and spoken guidance. No API key, backend, screen capture or overlay.
Android speech services must be available; see [VOICE.md](docs/VOICE.md).

## VS Code without Android Studio

For this 8 GB Mac, use the [lightweight VS Code guide](docs/VSCODE.md).
It uses the installed command-line SDK and one ARM64 emulator.

## Start here on an Apple Silicon Mac

1. Install the **Apple chip** build of [Android Studio](https://developer.android.com/studio).
   Move it to `/Applications`, open it, and complete its Standard Setup Wizard.
2. Open **this directory** (your copy of the repository), rather than creating
   another project. Let Android Studio sync Gradle.
3. In **Tools → SDK Manager**, install Android SDK Platform **37**, Android SDK
   Build-Tools **36.0.0**, Android SDK Platform-Tools, Android Emulator, and
   Android SDK Command-line Tools (latest). Accept the SDK licenses.
4. In **Settings → Build, Execution, Deployment → Build Tools → Gradle**, select
   Android Studio’s embedded JDK (17 or newer supported by Gradle 9.4.1).
   The application’s Java/Kotlin bytecode targets Java 17. No separate Kotlin installation is needed.
5. In **Tools → Device Manager → Create Virtual Device**, select a Pixel,
   an **ARM64 / arm64-v8a** Android API 37 system image, and finish. Boot it.
   ARM images run natively on Apple Silicon; avoid x86 images.
6. Choose the `app` run configuration and your emulator, then click **Run ▶**.

See [the development guide](docs/DEVELOPMENT.md) for terminal commands, physical
phone installation, troubleshooting, Android concepts, and future integrations.

## Terminal commands

After Android Studio and the SDK are installed:

```sh
# Run from the project folder.
export JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home'
export ANDROID_HOME="$HOME/Library/Android/sdk"
./gradlew :app:testDebugUnitTest :app:assembleDebug
# -d installs on a USB phone; use -e for an emulator.
"$ANDROID_HOME/platform-tools/adb" -d install -r "$HOME/Library/Caches/TapSaath/app-build/outputs/apk/debug/app-debug.apk"
```

If SDK discovery fails, let Android Studio create ignored `local.properties`, or
create it with `sdk.dir=/Users/<your-username>/Library/Android/sdk`. The APK is generated at
`~/Library/Caches/TapSaath/app-build/outputs/apk/debug/app-debug.apk`. A debug APK is free to build and
sideload; no Play Store account is required.

Test just the pure Kotlin reducer, without an Android SDK:

```sh
./gradlew -p tools/domain-tests test
python3 scripts/check-resources.py
```

The isolated test project uses the **actual application sources and JUnit tests**;
it does not copy the reducer. Dependency downloads require internet on the first
build. Once installed, the **app itself works offline**.

## Try the demos

- **Send a photo:** six sample steps from opening WhatsApp to a sample Send control.
- **Change phone text size:** four sample steps using Settings search; device menus vary.
- **Understand this screen:** two steps explaining a sample mobile-data download option.

Select a task. Read the instruction and clearly labeled simulated screen.
Tap **Done, next step** after each simulated action. Use **Explain this step** for
predefined contextual help; closing it returns to the same step. Try Repeat,
Pause/Resume, Previous, and End session. The final step requires **Confirm demo
completion**. Nothing is sent and no actual device setting changes.

Settings supports Hindi and Hinglish. The UI and instructions switch through Android
resources. Language is persisted with DataStore; a running session retains its
original language. The microphone now starts native speech recognition after permission. Instructions use
Hindi text-to-speech when a compatible voice is installed. See [voice setup](docs/VOICE.md).

## Project map

- `app/src/main/java/in/tapsaath/MainActivity.kt`: Android entry point.
- `ui/`: Compose home, guidance, settings, localized context, and ViewModel.
- `domain/`: Android-independent session model and deterministic reducer.
- `data/`: three demo workflow definitions and DataStore language preferences.
- `app/src/main/res/values*/`: Hinglish and Hindi strings, plus app theme/icon.
- `app/src/test/`: JUnit reducer tests.
- `tools/domain-tests/`: SDK-independent test runner using the same sources.
- `scripts/check-resources.py`: resource and manifest structural verification.
- `docs/`: [Product](docs/PRODUCT.md), [Architecture](docs/ARCHITECTURE.md),
  [Roadmap](docs/ROADMAP.md), [Development](docs/DEVELOPMENT.md), and
  [manual testing](docs/TESTING.md).

## Scope and verification

See [VALIDATION.md](docs/VALIDATION.md) for checks actually executed and limitations.
The Android SDK is now installed, the debug APK builds, and all 11 Gradle unit tests pass.
The app has been installed and opened in the ARM64 emulator; full manual QA remains pending.
Android Studio is not required.
Sessions survive configuration changes through ViewModel but **are not persisted
across process death**. Only language preferences are saved. No personal data is
collected or uploaded. “Completion” means the user confirmed a **demo**, not that
TapSaath observed an action in another app.

Voice foundation is implemented; end-to-end validation with an installed speech provider remains required. Capture, overlays,
backend and automatic observation belong to subsequent milestones.

## Live Product Demo

- **Website:** https://tapsaath-web.vercel.app/
- **Android APK:** https://github.com/aanya963/tapsaath-web/releases/tag/v0.1.0
- **Web Companion Source:** https://github.com/aanya963/tapsaath-web

## Quick Start with Docker

Prerequisite: Docker with Docker Compose.

Run the following command from the repository root:

    docker compose up --build

Open http://localhost:3000 in your browser.

The web companion includes interactive sample guidance
workflows and requires no API keys or environment variables.

## Native Android Experience

TapSaath is a native Android AI-powered phone companion.

Its core functionality relies on Android-specific capabilities,
including floating overlays, screen capture, voice recognition,
hands-free assistance and AI-powered screen understanding.

Download the APK from the release link above and install it
on an Android device running Android 8.0 or later.

Built-in demonstration workflows work without API keys.
Live AI guidance requires a configured private AI connection.

The Docker-compatible web companion is an interactive
product demonstration, not a replacement for the native
Android application.


## Live Product Demo

- **Website:** https://tapsaath-web.vercel.app/
- **Android APK:** https://github.com/aanya963/tapsaath-web/releases/tag/v0.1.0
- **Web Companion Source:** https://github.com/aanya963/tapsaath-web

## Quick Start with Docker

Prerequisite: Docker with Docker Compose.

Run the following command from the repository root:

    docker compose up --build

Open http://localhost:3000 in your browser.

The web companion includes interactive sample guidance
workflows and requires no API keys or environment variables.

## Native Android Experience

TapSaath is a native Android AI-powered phone companion.

Its core functionality relies on Android-specific capabilities,
including floating overlays, screen capture, voice recognition,
hands-free assistance and AI-powered screen understanding.

Download the APK from the release link above and install it
on an Android device running Android 8.0 or later.

Built-in demonstration workflows work without API keys.
Live AI guidance requires a configured private AI connection.

The Docker-compatible web companion is an interactive
product demonstration, not a replacement for the native
Android application.

