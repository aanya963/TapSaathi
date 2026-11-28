# Roadmap

Latest: the screen-capture, private Gemini backend, local wake detector and UI
redesign are implemented; current capabilities and verification limits are in
[CURRENT-PROTOTYPE.md](CURRENT-PROTOTYPE.md). Older milestone rows below are
historical until physical-device and full end-to-end QA are complete.

| Milestone | Status | Deliverables and gate |
|---|---|---|
| 0 · Setup | Complete: debug APK builds | Native app, pinned Gradle wrapper, Kotlin/Compose, Git repository, setup docs. Debug build verified. |
| 1 · Foundation | Implemented; emulator launch verified; full QA pending | Home/settings/guidance, three local workflows, state machine, language persistence and tests. Finish with emulator and physical device checks. |
| 2 · Voice | Implemented foundation; provider/device QA pending | Hindi/Hinglish capability checks, push-to-talk, TTS, local control intents, permission/error handling and indicators. |
| 3 · Capture/overlay | Floating manual guide implemented; capture pending | Session-scoped consent, projection foreground service, callbacks/cleanup, movable controls, denial and notification fallback. |
| 4 · Backend/AI | Pending | Separate TypeScript Worker, private access, confirmed free-tier model, validated JSON/images, timeouts and quota fallback. |
| 5 · Progress detection | Pending | Stable observations, conservative evidence-based transitions, uncertainty and manual fallback. |
| 6 · Quality | Pending | Real-device Hindi usability, accessibility, performance/battery/privacy review, APK walkthrough and hardening. |

Proceed incrementally. First establish a successful Android build and manual demo
QA, then introduce voice. Do not add capture or API access to work around a UI issue.

## Risks and decisions

- Command-line SDK and an ARM64 emulator are installed; debug build and emulator
  launch are verified. Physical-device and full usability testing remain pending.
- `minSdk 26` supports Android 8+ while avoiding older platform branches. It excludes
  older phones; reassess reach before production. Compile/target API 37.
- Vendor Settings paths and third-party UI layouts vary. The sample path is not a
  universal tutorial and must never be treated as observed device context.
- Speech recognition and TTS Hindi support vary by engine/device. Offline demo works
  now; future native speech may require downloaded voices or a recognition service.
- Free-tier model availability, quotas and data-use terms change. Verify at integration
  time; never silently enable billing or switch to a paid model.
- Projection, overlays and foreground microphone behavior have version restrictions.
  Consent denial and system-restricted screens must leave useful manual guidance.
- Screen change is not completion evidence. False progress is a core product risk.
- Session restoration after process death, arbitrary clarification, and open-ended
  workflows are not part of the current deterministic milestone.
