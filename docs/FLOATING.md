# Floating guidance prototype

Historical overlay milestone notes follow. Real screen analysis, OCR-verified
highlight candidates and current live controls are described in
[CURRENT-PROTOTYPE.md](CURRENT-PROTOTYPE.md).

Tap **Show floating assistant** inside TapSaath. Review the explanation and allow
Android's **Display over other apps** access. Return to TapSaath and allow the
notification request (guidance can run if notifications are denied; Android still
shows its foreground-service indicator). A small **S** bubble appears.

Drag the bubble to move it. Tap to expand or collapse. You can choose one of the
three demo tasks from the floating panel, or start a task in the app first. Press
Android Home or open another app: the bubble and guidance remain available.
The panel scrolls if controls do not fit. Next confirms a simulated step; Repeat
speaks it again, Pause/Resume controls progression, and End ends the task. The same
session is shared with the app. The notification and Hide floating assistant stop
the floating service. Hiding preserves the task; End cancels it.

**This is manual demo guidance.** The overlay does not capture or read other apps,
locate their buttons, draw highlights on real controls, or automatically detect
progress. The sample instructions may differ from real app or device interfaces.
Protected system screens may hide overlays. Touches outside the small overlay
remain available to the app underneath.

**Ask** brings TapSaath forward and starts push-to-talk (with permission). This
version does not record audio through the background floating service. Return to
the other app using Android's recent-apps controls after asking. The floating
service can speak instructions, but it does not listen continuously.

“Hello Saathi” wake-word activation is not implemented. A dependable version needs
an opt-in microphone foreground service and a dedicated local wake-word engine,
with visible recording status, stop controls, battery evaluation, and OS-version
checks. Repeatedly restarting SpeechRecognizer is not used as a wake-word detector.

## Implementation

`SessionStore` holds one process-local session shared by ViewModel and service.
`FloatingGuidanceService` owns WindowManager TYPE_APPLICATION_OVERLAY and its TTS
controller. It starts only from an explicit Activity action and uses a specialUse
foreground-service declaration describing the user-started manual guide. It has
no microphone service type or screen-capture APIs. It is not restarted after process
loss. onDestroy removes the window, cancels its collection scope, and releases TTS.
A store-distribution release needs an eligibility review of the foreground-service
use case; the present build is a private sideloaded prototype.

## Manual checks

- Deny overlay access: app remains usable; no floating window is created.
- Grant overlay and show: service notification and bubble appear.
- Drag and collapse; verify the underlying app remains touchable.
- Choose a task, press Home, expand; next instruction remains available.
- Next and pause from panel; reopen TapSaath and verify matching task/step.
- Repeat should speak only once; missing Hindi voice is a device configuration issue.
- Ask opens the app and starts the foreground microphone flow.
- Hide from panel/notification/app: bubble disappears and the service stops.
- Revoke overlay permission in Android settings: service must stop without a crash.
- Force-stop/reboot: no automatic background restart or recording.
