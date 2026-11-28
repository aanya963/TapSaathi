# Architecture

Floating update: `SessionStore` now shares the active task between ViewModel and
`FloatingGuidanceService`. WindowManager, overlay permission and a visible
foreground-service notification are implemented; see [FLOATING.md](FLOATING.md).
There is no screen capture, background microphone or wake-word detector yet.

Update: native voice foundation is implemented in `voice/VoiceController.kt` and
`VoiceCommandParser.kt`, connected through lifecycle-scoped Compose controls.
Microphone is now the only requested permission. See [VOICE.md](VOICE.md).
The original milestone-1 description below records the local demo foundation.

## Implemented

One Android application module with small packages and manual dependency creation.
Compose describes screens as functions of state, much like React; StateFlow is the
observable state container. ViewModel owns session state across Activity recreation
such as rotation. DataStore asynchronously persists the language choice. No DI or
navigation framework is needed for home, guidance, and a settings panel.

```mermaid
flowchart TD
    UI[Compose home / guidance / settings] --> VM[TapSaathViewModel]
    VM --> E[Pure GuidanceEngine reducer]
    VM --> W[DemoWorkflowRepository]
    VM --> P[SettingsRepository / DataStore]
    E --> S[Immutable GuidanceSession / StateFlow]
    S --> UI
    W --> C[Resource content keys]
    C --> L[Hinglish / Hindi Android strings]
```

A session contains a UUID, workflow, language snapshot, step index, current and
previous simulated observations, last instruction, explicit assistant state,
permission state (`NOT_REQUIRED`), confirmation history and repeat event count.
The workflow title is the selected demo task. Progress confidence is deliberately
absent until real observation exists; there is no artificial confidence score.
No microphone, capture or network permissions are declared.

```mermaid
stateDiagram-v2
    [*] --> WAITING_FOR_USER_ACTION: select task
    WAITING_FOR_USER_ACTION --> WAITING_FOR_USER_ACTION: repeat / previous / next
    WAITING_FOR_USER_ACTION --> NEEDS_CLARIFICATION: explain
    NEEDS_CLARIFICATION --> WAITING_FOR_USER_ACTION: dismiss
    WAITING_FOR_USER_ACTION --> PAUSED: pause
    NEEDS_CLARIFICATION --> PAUSED: pause
    PAUSED --> WAITING_FOR_USER_ACTION: resume
    WAITING_FOR_USER_ACTION --> COMPLETED: manually confirm final demo step
    WAITING_FOR_USER_ACTION --> CANCELLED: stop
    PAUSED --> CANCELLED: stop
    NEEDS_CLARIFICATION --> CANCELLED: stop
    COMPLETED --> [*]
    CANCELLED --> [*]
```

The reducer ignores invalid commands. Terminal sessions cannot restart or advance;
a new task creates a fresh session. Paused sessions accept only resume or stop.
Clarification blocks next until dismissed. Going back clears confirmations at and
after the revisited step. Repeat changes its event count without advancing.

UI navigation to settings preserves the active session. Android Back closes settings,
ends an active session, or returns home from a terminal session. Process death
clears sessions by design; preferences alone are persistent. Settings affect new
sessions, not the language of a running session. The displayed resource locale is
scoped to the selected language without changing the device locale.

## Planned boundaries — no placeholder implementations

**Voice (Milestone 2):** SpeechRecognizer push-to-talk → local command parser →
reducer or clarification path. TextToSpeech plays short instructions; it must report
missing language/engine support and avoid overlapping speech and recognition.
VoiceManager must release resources with lifecycle and handle runtime microphone
permission. Recognition availability and offline operation depend on the device.

**Capture and overlay (Milestone 3):** MediaProjection consent → correctly typed
foreground service → in-memory frames → local stabilization/deduplication. New
capture sessions require fresh consent; register callbacks and release surfaces,
virtual display and projection on stop. FLAG_SECURE restrictions remain intact.
WindowManager overlay is opt-in and movable with a notification/app fallback.
No continuous background microphone assumption. Implement OS-specific behavior
against the then-current platform documentation before adding these components.

**AI (Milestone 4):** Android repository → private Cloudflare Worker → configured
free-tier vision model. Validate payload sizes, image dimensions and response schema,
apply timeout/rate limits, never log/store images, and keep secrets only on the
backend. Confirm account/model free-tier eligibility before connecting. An API key
on a Worker does not protect a public proxy from quota abuse; private access control
and explicit dummy-screen upload approval are prerequisites.

**Detection (Milestone 5):** debounced stable frames provide observations, not proof
of action by themselves. The reducer must enforce evidence thresholds and user
confirmation on ambiguity. Clarification must never implicitly advance a task.

The present app has no network permission and no screenshot or personal-chat data
path. Future data egress must be disclosed and limited to safe test contexts. The
local demo remains available during quotas, failures, or denied permissions.
