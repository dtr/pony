# Pony (Android 9)

Unofficial **Android 9 / API 28** port of [oroplex/pony](https://github.com/oroplex/pony). This tree stays under the same [MIT license](LICENSE).

Upstream (`oroplex/pony`) was retired on December 21, 2026. This port includes the 0.6.5 security fixes: the pairing gate, protocol v2 with replay protection, SafetyPolicy on all acting verbs, and encrypted computer-side pairing state.

**Why this port exists.** The original app requires `minSdk` 29 and depends on Shizuku or Wireless Debugging (Android 11+). Devices that stayed on Android 9 — a Huawei MediaPad M5 or an Amazon Fire HD 10, for example — need this build. It targets API 28 and drops both of those dependencies.

Package id: `app.pony.companion.android9`. Debug builds are `app.pony.companion.android9.debug` and install beside the original. The launcher name is **Pony (Android 9)**.

**Install.** Download `pony-android9-*.apk` from this fork's [Releases](https://github.com/dtr/pony/releases) and sideload it: open the file on the device (allow installs from unknown sources) or run `adb install pony-android9-v0.2.2.apk`. There is no Play listing for this port. Users running `v0.1-android9` (based on 0.6.4) should replace it with `v0.2.2-android9`.

**Limits:**

- No background display and no background control. Apps are not operated on a virtual display in the background.
- No Wireless Debugging.
- No assistant role.
- No on-device speech recognition.
- No exact alarms and no full-screen notifications.
- Fine haptics (composition primitives) are missing.
- Other apps always open on the main screen.
- Screenshots use MediaProjection. Capture starts only after you tap **It matches**. After the app restarts that grant is gone, so pair again.
- If an old pairing is still hanging, open **Brains** in Pony, tap **Disconnect** on that connection, then scan the new QR code.

**Status.** This port is unofficial and provided as-is, without security or other warranty. Not supported or endorsed by the original author. Please report bugs in this fork's issue tracker: [github.com/dtr/pony](https://github.com/dtr/pony). Tested on a Huawei MediaPad M5 (CMR-W09), Android 9. Other devices are untested.

**Building and signing this port yourself.** A release build is signed only when a properties file **outside** the repo is present: Gradle property `ponyReleaseProps`, or `%USERPROFILE%\.pony-release\keystore.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`). Without it, `assembleRelease` produces an unsigned APK. Never commit a keystore or its passwords. An APK signed with your own key cannot update an install of the release APK from this fork, and the other way around.

The rest of this file is the upstream README and still describes the original app (Android 11+, package `app.pony.companion`).

---

# Pony (retired)

> **Pony was retired on December 21, 2026.** It is no longer maintained, and Pony Cloud and the in-app updates are offline.
>
> **If you have Pony 0.6.4 or older on your phone, please uninstall it.** It has known security problems, and no update is coming.
>
> The code here includes the 0.6.5 security fixes. They were never released as an app or tried on a real phone, so test before you rely on them. The license is MIT: you're welcome to fork Pony and carry it on.

Thank you to everyone who tried it, reported bugs, and sent security findings.

The rest of this page describes Pony as it was built.


**Pony is the hands. You pick the brain.**

Pony is a harness for your Android phone. Claude, Grok, Gemini, OpenAI, or any MCP agent can see the screen and tap and type through apps that have no API — Uber, Postmates, Resy, phone Settings.

The agent never needs a vendor SDK. Pony shares the screen, reads the UI tree, and performs the gestures. You choose which model — or which MCP host — is in charge.

- **This tree:** 0.6.5 (versionCode 12), MIT licensed

## What it is

Your phone opens an outbound WebSocket to a relay. Your assistant does the same. A one-time code pairs them. Screenshots and commands are encrypted on the two ends, so the relay cannot read them.

Pony can:

- Screenshot the screen and read the accessibility tree
- Tap, swipe, long-press, drag, pinch, and type
- Open apps by package name and jump straight to Settings screens
- Work on a hidden display so your phone stays yours
- Take spoken or typed asks on the phone and hand them to a paired assistant

On the phone you can also run a key-based brain (Claude, Gemini, OpenAI, xAI Grok, OpenRouter, or any OpenAI-compatible endpoint). Keys stay on the device, sealed by the Android Keystore. Assistants never see them.

## Three ways to connect a brain

Pick whichever fits. The phone side is the same app in every case.

| Brain | What you need | Computer? |
| --- | --- | --- |
| **Your own API key, on the phone**: Claude, OpenAI, Gemini, or xAI Grok (OpenRouter and any OpenAI-compatible endpoint under Advanced) | A key from that provider | No. The agent loop runs on the phone. |
| **Any MCP host**: Claude Desktop, Claude Code, Cursor, and others | The Pony MCP server ([below](#mcp-setup)) | Yes, Node.js 20+ |
| **Grok Bot**, through the [Pony template](https://x.ai/bot/Kh1wQPniQK4R2l9k3XE1L) | A Grok Bot account. No API key. | No |

The old default relay, Pony Cloud, is offline. To use this code you need your own relay (see `relay/` and `docker-compose.yml`), for example over Tailscale. End-to-end encryption stays on in every mode.

## Requirements

- An Android phone on **Android 11** or newer
- **Optional:** [Shizuku](https://shizuku.rikka.app/) if you want Pony to run *other* apps on the hidden screen. Without it, Android will only place Pony's own activities there; everything else, system apps included, bounces to your display (Pony asks first).
- **Node.js 20+** only if you run the MCP server or the `pony-phone` CLI yourself. A key on the phone or the Grok Bot template needs no computer.

Distribution is a sideloaded APK, not Google Play. See [PLAY_POLICY.md](PLAY_POLICY.md).

## Install

There is no app to download any more. [Build it from source](#build-from-source).

## Pair a brain

A key on the phone needs no pairing. For an MCP host or Grok Bot, the quickest way to pair is a one-tap `https://download.pony.karlmagendavid.com/pair…` link: open it on the phone and it hands the pairing to Pony. The QR is the fallback when the link is on another screen: scan it (**Scan code** on Pony's pairing screen), or paste the link (**Paste link**). Either way, compare the six-digit safety code on both sides, tap **It matches**, and accept screen sharing (**Share entire screen**). A pairing token lasts 15 minutes. Screen sharing and commands stay off until you tap **It matches**.

**Your own key (no computer)**

1. In Pony, tap **Connect** (or **Settings › Brain**) and pick Claude, OpenAI, Gemini, or xAI Grok.
2. Tap **Get your … API key** to open the provider's key page, then paste the key.
3. Tap **Test & Save**. Pony checks the key with a quick call before saving it. The key is sealed by the Android Keystore and never leaves the phone except to reach the provider you picked.

**Any MCP host**

1. On your computer, start the MCP server ([MCP setup](#mcp-setup)) and add it to your host.
2. Ask the assistant to pair. It calls `pair`, which returns the one-tap link (`pairPageLink`), a `pony://pair` link, and a QR image.
3. Open the link on the phone, or scan the QR. Compare the safety code, tap **It matches**, and share the screen.

In listen mode the server remembers the pairing (`~/.pony/mcp.json`, encrypted, mode `600`) and rejoins on start.

**Grok Bot**

1. Start the [Pony template](https://x.ai/bot/Kh1wQPniQK4R2l9k3XE1L) in Grok Bot. It explains what Pony can see and waits for your OK.
2. Grok Bot sends a pairing link (and a QR as a fallback). Tap the link on the phone.
3. Compare the safety code, tap **It matches**, and share the screen.

## MCP setup

```bash
npm install
npm run -s mcp -- --listen --http 43123
```

Point the MCP host at `http://127.0.0.1:43123/mcp`. For a stdio host, launch the server directly — npm prints a banner on stdout, which breaks stdio:

```json
{
  "mcpServers": {
    "pony": {
      "command": "/absolute/path/to/pony/node_modules/.bin/tsx",
      "args": ["/absolute/path/to/pony/packages/mcp/src/cli.ts", "--listen"],
      "env": { "PONY_RELAY": "https://your-relay.example.com" }
    }
  }
}
```

Copy [`.env.example`](.env.example) if you want a documented list of overrides (`PONY_RELAY`, `PONY_CLIENT_NAME`, `PONY_STATE`, `PONY_HOME`, `PONY_LISTEN`). The server and CLI read the process environment; they do not load `.env` themselves.

### Tools

`pair` · `status` · `screenshot` · `ui_tree` · `wait_idle` · `tap` · `swipe` · `long_press` · `drag` · `pinch` · `type` · `key` · `open_app` · `open_settings` · `wait_for_request` · `done` · `speak` · `ask_user` · `confirm` · `disconnect`

Screen tools take optional `background` and `display` (`main` or `background`). Omit both to follow the phone. Password fields are shown as `[password]` and refused for typing. The action log stores character counts, never the text.

In listen mode a standing `wait_for_request` stays open while the assistant is active, so asks typed or spoken on the phone are not lost between tool calls. `done` reports a one-sentence result.

## Security preview

0.6.5 is a security release. Pairing links keep their secrets in the URL fragment. **It matches** is a real gate: the assistant cannot see the screen or act until you confirm the six-digit code on the phone. Send, pay, delete, and call checks run on every tap, press, swipe, drag, and long-press. The MCP connector refuses acting tools until that confirmation arrives. Saved pairings (`~/.pony/mcp.json`) are encrypted and written mode `600`. Report vulnerabilities privately — see [SECURITY.md](SECURITY.md).

## Safety

Pony is allowed to drive the phone. It is not allowed to be reckless.

- It **asks before sending, paying, buying, deleting, calling, transferring, posting, or changing security settings**. "Yesterday" is not yes.
- **Password fields are masked** as `[password]`. Typing into one is refused. A tap on one asks you first.
- It never answers, declines, or ends a call, and it never taps the call screen.
- **Stop** ends the current task. The session stays up.
- API keys for on-phone brains never leave the device.
- Plain `http`/`ws` is allowed only for localhost, Tailscale (`100.64.0.0/10`), and private LAN ranges. Everything else must be `https`/`wss`.

## Limits

- **Other apps on the hidden screen need [Shizuku](https://shizuku.rikka.app/).** Without it Android lets Pony place only its own screens on the hidden display; every other app, system apps included, bounces to your screen, and by default Pony asks before using it.
- **Banking and other secure apps refuse.** They keep themselves off the hidden screen and block screenshots, even with Shizuku.
- **DRM video shows black.** Protected video (Netflix and the like) renders black off-screen.
- **A locked phone must be unlocked.** Pony never dismisses or bypasses the lock screen. It asks you to unlock and waits.

App-by-app detail: [docs/hidden-display-apps.md](docs/hidden-display-apps.md).

## Build from source

Official APKs are signed with a private release key that is **not** in this repository. A build from this tree uses **your** debug or release key. Android will not update an official install with a self-signed APK, or the other way around — install them side by side (the debug build is `app.pony.companion.debug`) or uninstall first.

```bash
npm install
npm test          # relay, bot client, listener, MCP server, crypto
npm run demo      # a scripted session against a mock phone
```

The Android app needs JDK 17 and Android SDK 36 (`platforms;android-36`, `build-tools;36.0.0`). Point `ANDROID_HOME` at the SDK.

```bash
cd android
./gradlew :app:assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:testDebugUnitTest    # JVM tests and screenshot tests
./gradlew :app:assembleRelease      # unsigned release APK (no keystore in this repo)
```

The unsigned artifact is `android/app/build/outputs/apk/release/app-release-unsigned.apk`. Sign it with the existing release key **outside** this repository. Never commit a keystore or its password.

```bash
$ANDROID_HOME/build-tools/36.0.0/apksigner sign --ks /path/to/your-release.jks \
  --out pony-signed.apk app/build/outputs/apk/release/app-release-unsigned.apk
```

**Check for updates** in the app no longer works, because its download server is offline.

## Layout

```
shared/         protocol + E2E crypto (TypeScript)
relay/          WebSocket pairing relay (Node, Docker)
client/         pony-phone CLI (pair, listen, unpair), bot session, mock phone
packages/mcp/   MCP server (@pony/mcp)
web/            pairing hand-off page (pair.html)
android/        Pony Companion app (Kotlin, Jetpack Compose)
```

```bash
docker compose up --build        # relay on :8787
npm run listen                   # print each ask from the phone
npm run pair -- --relay https://your-relay.example.com
```

Relay environment is documented in [`relay/.env.example`](relay/.env.example). What changed in each release is in [CHANGELOG.md](CHANGELOG.md).

## License

[MIT](LICENSE). Copyright (c) 2026 Karl Magen David.
