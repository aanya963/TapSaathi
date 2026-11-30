# TapSaath setup instructions

How to install TapSaath on an **Android emulator** or a **real Android phone**.

These steps are written for a **Mac with Apple Silicon**. The app was built and
installed this way on such a Mac, on a Samsung phone and on a Pixel 9a emulator
(Android 15). Windows and Linux have not been tried, and the helper scripts and
paths below assume macOS.

| I want to… | Follow |
|---|---|
| Run it on my phone | Parts 1, 2 and 3 |
| Run it on an emulator | Parts 1, 2 and 4 |
| Also get AI help with my screen (optional) | Then Part 5 |

The three demo tasks need no account or API key. Only live screen help needs Part 5.

---

## Part 1: Install the tools (once)

1. Install **Android Studio** (the *Apple chip* version) from
   <https://developer.android.com/studio>. Move it to `/Applications`, open it and
   finish the **Standard** setup.
2. In Android Studio, open **Settings → Languages & Frameworks → Android SDK**
   (also reachable from **Tools → SDK Manager**).
   - **SDK Platforms** tab: install **Android API 37**.
   - **SDK Tools** tab: install **Android SDK Build-Tools 36.0.0** (tick *Show
     Package Details* to pick the version), **Platform-Tools**, **Command-line
     Tools (latest)** and, for the emulator, **Android Emulator**.
   - Read and accept the license terms when asked.
3. Get the project (clone or download it), then open **Terminal** and go into it:

   ```sh
   cd /path/to/TapSaathi
   ```

   Run every command in this guide from the project folder unless it says otherwise.

4. Tell the terminal where Java and the Android SDK are. **Repeat this in every new
   Terminal window:**

   ```sh
   export JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home'
   export ANDROID_HOME="$HOME/Library/Android/sdk"
   export PATH="$ANDROID_HOME/platform-tools:$PATH"
   ```

## Part 2: Build the app

```sh
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

- The first build needs internet and can take several minutes.
- Wait for **BUILD SUCCESSFUL**.
- The app file (APK, about 150 MB) is created here, outside the project folder:

  ```text
  ~/Library/Caches/TapSaath/app-build/outputs/apk/debug/app-debug.apk
  ```

## Part 3: Install on a phone

The phone needs **Android 8.0 or newer**.

### 3.1 Turn on USB debugging

1. Open **Settings → About phone** (on Samsung: **About phone → Software
   information**). Tap **Build number** 7 times.
2. Open **Settings → Developer options** and turn on **USB debugging**.
   - Samsung: if the switch is greyed out, **Auto Blocker** may be the cause
     (**Settings → Security and privacy → Auto Blocker**). Turning it off lowers
     your phone's protection, so turn it back on when you are done.

### 3.2 Connect the phone

1. Connect it with a USB cable that supports data.
2. Unlock the phone. On **Allow USB debugging?**, tap **Allow**.
3. Check the connection:

   ```sh
   adb devices
   ```

   The phone should be listed with the word `device`. If it says `unauthorized`,
   unlock the phone and accept the prompt.

### 3.3 Install and open

`-d` means "the USB phone".

```sh
adb -d install -r "$HOME/Library/Caches/TapSaath/app-build/outputs/apk/debug/app-debug.apk"
adb -d shell am start -n in.tapsaath/.MainActivity
```

When you see **Success**, TapSaath is installed and opens on the phone.

> `scripts/run-app.sh` works with an **emulator only**. Use the commands above for a phone.

## Part 4: Install on an emulator

### 4.1 Create a virtual device (once)

1. In Android Studio open **Tools → Device Manager → Create Virtual Device**.
2. Choose a Pixel phone.
3. Choose an **arm64-v8a** system image that says **Google Play** (API 35 was used
   for testing). Voice features need the speech services these images include.
   The download is large (the API 35 image was about 1.8 GB), so use a stable network.
4. Finish.

### 4.2 Start the emulator

In one Terminal window, and leave it open:

```sh
./scripts/start-emulator.sh
```

The script uses a device called `TapSaathVoice` if you have one, otherwise the
first device in the list. To pick a specific one:

```sh
"$ANDROID_HOME/emulator/emulator" -list-avds
TAPSAATH_AVD=Your_Device_Name ./scripts/start-emulator.sh
```

You can also start it with the **▶** button in Device Manager.

**If it stops with `unknown skin name`**, start it without the phone frame. Replace
the device name, and use that device's screen size (a Pixel 9a is `1080x2424`):

```sh
"$ANDROID_HOME/emulator/emulator" -avd Your_Device_Name -skin 1080x2424
```

### 4.3 Install and open

When the Android home screen appears, open a **second** Terminal window, repeat the
three `export` lines from Part 1, then run:

```sh
./scripts/run-app.sh
```

It builds the app, installs it on the emulator and opens it. Keep only one emulator
running.

### 4.4 Emulator microphone (for voice)

In the emulator's side panel open **⋯ → Microphone** and turn on **host microphone
access**. Allow microphone access if macOS or Android asks.

---

## Part 5: AI screen help (optional)

When you ask for help, one screenshot goes from the app to **your own** small server
(a Cloudflare Worker), which sends it to **Google Gemini**. Your Gemini key stays on
the server and is never typed into the app.

> **Privacy:** analyze only screens with nothing sensitive on them. Never share
> private chats, passwords, OTPs, banking screens or personal forms. The app's
> sensitive-screen check is not perfect.

### 5.1 What you need

- A **Gemini API key** from <https://aistudio.google.com/apikey>.
  **Check yourself that billing is off** and that `gemini-3.5-flash-lite` is
  available on your free tier. The setup script marks the free tier as confirmed
  **without checking billing**.
- A **Cloudflare account**. Check Cloudflare's current free-plan limits.
- **Node.js 22.12 or newer** (<https://nodejs.org>), plus `python3`.

### 5.2 Set up the server

1. Install the server tools:

   ```sh
   cd backend
   npm ci
   ```

2. Sign in to Cloudflare (opens your browser):

   ```sh
   npx wrangler login
   cd ..
   ```

3. Save your Gemini key. Paste it when asked; the input stays hidden:

   ```sh
   ./scripts/configure-ai.sh
   ```

   This creates `backend/.dev.vars` containing your key and a new **pairing token**.
   Git ignores this file. **Never commit or share it.**

4. Deploy. This uploads the key and token to your Cloudflare account as secrets:

   ```sh
   ./scripts/deploy-ai.sh
   ```

   Success looks like `Private Worker deployed: https://….workers.dev`.

   **First time only:** if it says you must register a `workers.dev` subdomain, open
   **Workers & Pages** in the Cloudflare dashboard and make sure a subdomain is set
   up, then run the command again. The subdomain is part of your server's public
   address, so check it does not reveal anything you want to keep private.

### 5.3 Connect the app

Install the app first (Part 3 or 4). Then run **one** of these:

```sh
python3 scripts/pair-ai.py -d    # USB phone
python3 scripts/pair-ai.py -e    # emulator
```

Success looks like `Private AI connection ready`.

- A brand-new server address may give a **TLS/SSL handshake error** for a while.
  Wait a few minutes and run the command again (it took about 10 minutes in testing).
- Then on the device open **Settings** (gear icon) **→ Private AI connection**. The
  fields should be filled in. After checking billing, tap **Save & check
  connection**. A **✓** with the model name means it works. If Settings was already
  open, close it and open it again.

**Without USB pairing:** type your Worker URL and pairing token into those fields.
To show only the token on your Mac:

```sh
grep '^PRIVATE_ACCESS_TOKEN=' backend/.dev.vars | cut -d'"' -f2
```

**Never enter the Gemini API key in the app.**

If you run `configure-ai.sh` again, it creates a new token. Deploy and pair again.

---

## Part 6: Using and testing the app

### Demo tasks (no setup)

Open the app, pick **Send a photo**, **Change phone text size** or **Understand this
screen**, and tap **Done, next step** to move through it. These are simulations;
nothing is sent or changed.

### Voice

1. In **Settings → Speech recognition language**, choose **English (India)** or
   **Hindi / Hinglish**. Hindi may work better after downloading Hindi speech data in
   your phone's voice settings.
2. **Push to talk:** tap the microphone, allow access, and say "send a photo".
3. **Hands-free:** turn on **Hands-free**, say **"Hello Assistant"**, **wait for the
   beep**, then give the command. ("Hello Saathi" is not supported.)

This is not a general chat assistant. Without screen sharing it handles the built-in
commands and demos. Open questions work only while screen sharing is on.

### Live screen help (needs Part 5)

1. Tap **Show floating assistant** and allow **Display over other apps**.
2. Tap **Share screen** and accept the prompts.
3. Open a safe screen, such as the **Clock** app.
4. Tap the **S** bubble, then **Analyze this screen**.
5. Follow the instruction yourself. The app never taps or sends anything.
6. Tap **Stop sharing** when you are done.

Wait at least 8 seconds between analyses. The server allows about 4 requests a minute.

---

## Troubleshooting

| Problem | What to do |
|---|---|
| `adb: command not found` | Run the three `export` lines from Part 1. |
| `adb devices` shows nothing | Turn USB debugging on, unlock the phone, try another cable or port. |
| `unauthorized` | Accept **Allow USB debugging?** on the phone. If no prompt appears, use **Developer options → Revoke USB debugging authorizations** and reconnect. |
| `more than one device/emulator` | Add `-d` (phone) or `-e` (emulator) after `adb`. |
| SDK location not found | Set `ANDROID_HOME` (Part 1). |
| Java errors during build | Set `JAVA_HOME` to Android Studio's Java (Part 1). |
| SDK platform or license error | Install API 37 and accept the licenses in SDK Manager. |
| `Cannot find AVD system path` | The virtual device's system image is not installed. Download it in Device Manager or SDK Manager. |
| `unknown skin name` | See Part 4.2. |
| `Run scripts/configure-ai.sh first` | Complete step 5.2.3. |
| Cloudflare says you are not logged in | Run `cd backend && npx wrangler login`. |
| **S** bubble disappears in Settings | Some system screens hide floating windows, most likely for security. Use a normal app such as Clock. |
| "This screen may contain private information" | The app or the AI judged the screen sensitive. A word such as *password* or *OTP* is enough. Move to a safe screen. |
| "The free AI limit is used up" | Check your usage in Google AI Studio and try later. |
| "Wait a moment, then try again" | You are asking too quickly. Wait, then retry. |
| "No screen image arrived" | Wait 8 seconds, scroll slightly and analyze again. |
| Words are not recognized | Change the speech language, speak after the beep, and check your internet. |

## Remove the app

```sh
adb -d uninstall in.tapsaath    # phone
adb -e uninstall in.tapsaath    # emulator
```

## More information

[README](README.md) · [Backend](backend/README.md) ·
[Current prototype](docs/CURRENT-PROTOTYPE.md) · [Sharing a release APK](docs/SHARING.md)
