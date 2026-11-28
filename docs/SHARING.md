# Share the Android prototype

Run `python3 scripts/build-release.py` from the project folder. This builds the
release variant, aligns its native libraries, signs it with your private release
key, and verifies its signature and alignment. Share only
`dist/TapSaath-prototype.apk`, for example as a Drive download or document attachment.
This is direct Android installation, not a Play Store listing.

The tester downloads the APK on an Android 8.0+ phone, opens it, and permits
installation from that browser or file manager if Android asks. They can turn that
installation permission off afterward. They then open TapSaath and grant microphone
permission; floating assistance additionally needs Display over other apps access.
Screen sharing requires explicit Android consent each session. Hands-free is opt-in.

For AI screen guidance, privately supply the existing Worker URL and pairing access
token through a trusted channel. Enter them in the app's AI connection settings and
review its free-tier/test-context confirmation. Never provide the Gemini API key.
The current backend uses a shared private prototype token and shared rate limit;
invite only a small trusted group. Credentials do not travel inside the APK.

A release key cannot update the debug-signed app already used in the emulator.
On a phone that has the debug version, uninstall that version first (which removes
its local settings), then install this APK and configure it again. Future APKs
must use the same release key and an increased app version code for distribution.

Securely back up the entire `.private-signing` directory, including `signing.json`.
It contains the key and its generated password. Never upload it with the APK,
commit it, or share it with testers. Losing it prevents updates under this signature.
The generated `dist` and private signing files are excluded from Git.

The emulator remains on its debug build; building the shareable APK does not replace
it or interrupt the current session. Only non-sensitive dummy screens should be
shared with the prototype's AI backend.
