# Testing the foundation

## Automated checks

```sh
python3 scripts/check-resources.py
./gradlew -p tools/domain-tests test
# Once Android SDK is available:
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

JUnit covers initial state, explicit next confirmation, observation history,
pause/resume and invalid paused commands, repeated instructions, clarification
without advancement, previous boundary and confirmation invalidation, final-step
confirmation for all three workflows, stop in different states, terminal-state
immutability, empty workflows, session identity and language snapshots.

The resource script validates XML, matching locale keys and format arguments,
resource references, all workflow content, and a permission-free manifest.
It cannot prove Kotlin compilation, UI layout or TalkBack behavior.

## Emulator/phone checklist — requires manual execution

1. Fresh install: home has the app name, tagline, prompt, three task cards, a clearly
   unavailable voice button, and local-demo disclosure. No permission prompt appears.
2. Run each workflow: photo has six steps, text size four, understand-screen two.
   Sample content updates only after confirmation. No other app opens.
3. Repeat twice: step and sample observation remain unchanged; repeat count updates.
   Nothing is spoken in this milestone.
4. Pause: next/back/repeat/clarification are disabled. Resume returns to the same
   instruction. Stop still works while paused.
5. Explain on a middle step: relevant predefined help appears. Dismiss using the
   dialog button, outside tap or Android Back; the same step remains active.
6. Previous on the first step is disabled. Later, Previous returns one step; confirm
   again to continue. No negative index or premature completion.
7. At the final sample, confirm completion explicitly. The result describes demo
   completion, not an observed real-world action. Return Home starts a fresh session.
8. End a session, including while paused. Cancellation is explicit and cannot advance.
   Android Back ends a live session; another Back returns Home.
9. Open settings during guidance then return: session identity and step are retained.
   Select Hindi. New sessions use Hindi; existing ones retain their original language.
   Force-stop and reopen: language persists, session does not.
10. Rotate the emulator during a session: session/step survive through ViewModel.
    Test settings navigation as well. There is no claim of process-death restoration.
11. Enable airplane mode: every demo still works. Confirm no network/microphone,
    capture or overlay permission exists in the installed app’s settings.
12. Accessibility: use largest system font/display size and a small screen. Scroll to
    all actions, check Hindi glyphs and wrapping, and test TalkBack reading order,
    microphone/settings labels, selected language and polite instruction updates.
    Status must remain understandable without color. Test tablet and landscape layouts.
13. On a phone, verify the text-size instructions are labeled a sample and never claim
    one vendor’s Settings path is universal. No setting should change automatically.

## Deferred tests

Permission denial, unavailable recognition/TTS locales, microphone interruption,
capture callbacks, overlay restrictions, malformed AI responses, API timeouts,
quota exhaustion and ambiguous observations require their respective future
implementations. They are not mocked here to imply delivered integration coverage.
