# Current prototype and test procedure

The Android app includes the redesigned Compose UI, shared floating guidance,
push-to-talk Hindi/Hinglish or English (India), opt-in local wake detection,
MediaProjection capture, and a private Gemini vision backend.

## Run

```sh
./scripts/start-emulator.sh
# In another terminal:
./scripts/run-app.sh
```

The emulator startup command enables Mac microphone forwarding on each run.
TapSaath still requires Android microphone permission. Host audio access alone
does not authorize the app to record. Confirm macOS permission if prompted.

## Verify actual speech first

Keep Hands-free off for the initial test. Tap the microphone and say a short
sentence. The input-level meter reflects recognition-service RMS callbacks when
available; some providers do not emit them. Partial/final recognized text appears
under **I heard**. Silence, recognition mismatch, busy microphone, audio failures,
network failures and missing languages have separate messages. Transcripts remain
only in memory and are not logged or saved to disk.

In Settings choose Hindi/Hinglish for Hindi speech, or English (India) for English.
The Mac input device was observed as the built-in MacBook Air Microphone, with
input gain around 28%; raise it in macOS Sound settings if your voice is too quiet.
Changing language does not itself fix an audio-routing problem.

## Screen-aware guide

1. Enable the floating assistant and Android overlay permission.
2. Select Share screen. Read the disclosure, confirm non-sensitive test data, and
   grant Android's one-session capture consent. New sessions need new consent.
3. Open a non-sensitive test screen (for example, fresh-emulator Display settings).
4. In the floating panel select Analyze this screen, or ask a screen question.
5. One JPEG frame is sent to the private Worker and configured Gemini model.
   The overlay temporarily hides for capture. Images are not saved by the app.
6. The response gives one instruction and optional suggested text-area highlight.
   Highlights require high confidence plus an OCR match to the actual captured text;
   the app uses OCR bounds, not arbitrary model coordinates. They do not prove that
   a label is clickable. The app never taps or submits anything.
7. Ask again after acting. “What next?” requests a fresh screen reading. Pause
   blocks analysis and speech until Resume. Select the completion button when
   finished; this records your confirmation and stops sharing. Model completion
   suggestions remain advisory. This is on-demand frame analysis, not continuous
   video streaming or general automatic progress tracking.
8. Stop sharing from the app, floating controls or foreground-service notification.

Only dummy or non-sensitive test screens are allowed in the free-tier prototype.
Stop before private chats, passwords, OTPs, banking or personal forms. FLAG_SECURE
restrictions are respected. Local text checks and model sensitivity checks are
imperfect and must not be represented as reliable redaction.

## Hands-free

Enable Hands-free while the app is visible and review the microphone disclosure.
Wait for **Say Hello Assistant**. Say that phrase, wait for the short beep, then
speak the request. Vosk detects the phrase locally with no wake-audio upload or
storage; Android's recognition provider handles the subsequent command and may
process it online. The microphone foreground service remains visible and can be
stopped through its notification or the app. It is not restarted after force-stop.
Wake detection pauses during app TTS and yields its recorder before push-to-talk.
The initial phrase is Hello Assistant, not Hello Saathi. Real-device accents,
false activations, battery use, interruptions and locked-screen behavior still
need validation; no production reliability is claimed.

## Private backend

Deploy your own Cloudflare Worker (see [backend/README.md](../backend/README.md));
`scripts/deploy-ai.sh` prints its URL. `python3 scripts/pair-ai.py -d` pairs a USB
phone (`-e` for an emulator).

Authorization requires a revocable private token. Gemini's key is only a Worker
secret. The Android pairing token is encrypted with Android Keystore. Debug-only
ADB pairing imports a private file once, then deletes it. Never paste secrets into
chat or commit backend/.dev.vars. The selected model is gemini-3.5-flash-lite,
which `scripts/configure-ai.sh` marks as free-tier confirmed without checking billing.
No paid model or fallback is selected. Check yourself that billing is off and verify
your account's free-tier limits before using it. The private prototype is limited to
4 calls/minute per Cloudflare location and at least 8 seconds between app analyses.

## What remains outside this prototype

There is no autonomous interaction, payment, OTP handling, identity verification,
sensitive-form completion or AccessibilityService automation. Vendor/app layouts
vary. General autonomous progress detection and a production-ready background
assistant are not claimed. The local three-task demo remains available offline;
vision requires internet and the configured free-tier service.
