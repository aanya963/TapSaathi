# Voice foundation

Historical foundation notes follow. For the current implementation, including
language selection, live screen questions and opt-in local wake detection, see
[CURRENT-PROTOTYPE.md](CURRENT-PROTOTYPE.md).

Tap the microphone, allow Microphone access, and speak Hindi or Hinglish. Recognition
uses Android SpeechRecognizer with `hi-IN`. Its system provider may process audio
online; TapSaath shows this before microphone use and saves no audio/transcript.
There is no paid API, API key, background microphone or automatic listening loop.
Tap again to cancel; leaving the foreground cancels recognition and playback.
Recognition times out after 20 seconds. Native resources are released on disposal.

Try: “Mujhe photo bhejni hai”, “Font size badhao”, or “Ye option kya karta hai”.
These select the existing three demo tasks. Arbitrary tasks are not AI-interpreted.
Within a session: “Repeat karo”, “Ruko”, “Continue”, “Ho gaya”, “Pichla”,
“Band karo”, or “Samajh nahi aaya”. Hindi script equivalents are supported by the
local parser. Unrecognized follow-ups use predefined help for the current step;
they do not advance the task. Next/“Ho gaya” explicitly confirms a simulated step.

Instructions and predefined clarifications are spoken with Android TextToSpeech.
Playback uses Hindi-script resources even when display language is Roman Hinglish.
Settings includes playback on/off and speed (current app instance only). Language
selection remains persisted. Recognition and playback never run simultaneously.
Repeat works for both text and speech. Pause/stop halt speech. Completion is still
manual demo completion, not evidence of an action in another application.

## Configured voice emulator

`scripts/start-emulator.sh` prefers a virtual device named `TapSaathVoice`. On the
original author's machine it was Android 16 Google Play ARM64.
Queries verified GoogleTTSRecognitionService, AiAiSpeechRecognitionService and
GoogleTtsService installed. The old `TapSaath` AOSP image lacked these services.
Use `./scripts/check-voice.sh` to inspect the current emulator. Host microphone
routing was enabled for this session using `adb -e emu avd hostmicon`.
For later sessions, use Extended Controls → Microphone → Enable Host Microphone
Access and accept the macOS prompt if shown. Native Hindi data and network
availability still need to be checked during actual spoken tests.

## Device requirements

The device must provide a speech recognition service and a TTS engine with a Hindi
voice. Missing engines, unsupported Hindi, network failures, denied microphone
permission and unsuccessful recognition are reported in the app. Availability is
not implied by having an emulator or an internet connection. The previously installed
AOSP emulator may lack speech services. No unsupported APKs or paid services are
installed as a workaround. A Google Play emulator can be configured and the official
speech provider installed through its store; a physical Android device is another
validation target. Microphone input must also be enabled in emulator controls.

## Verification checklist

- Grant microphone, speak a supported task; verify it opens and speaks step one.
- Deny microphone and retry; verify clear instructions without a crash.
- Repeat, pause/resume, next, previous, stop; verify task state and speech agree.
- Ask for explanation; verify the current step is preserved.
- Leave the app while listening/speaking; verify it stops.
- Turn spoken guidance off; manual task controls still work. Adjust speed.
- Remove/disable speech service or Hindi voice; verify the capability message.
- Speak an unknown task; verify it requests one of the supported tasks.
- Test no speech, recognition language errors, network errors and cancellation.

A successful compile/unit test run is not end-to-end microphone or audible speech
verification. See VALIDATION.md for what was actually checked.

Native API references: [SpeechRecognizer](https://developer.android.com/reference/android/speech/SpeechRecognizer)
and [TextToSpeech](https://developer.android.com/reference/android/speech/tts/TextToSpeech).
