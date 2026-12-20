# Luma

**Turn your smart ceiling light on or off straight from Android Quick Settings — just like the Flashlight toggle.**

Luma is a lightweight, offline Bluetooth Low Energy (BLE) remote for Android 12+ that replaces the manufacturer's app for **Zhi Guang**, **Zhi Jia**, **LampSmart Pro**, and **FanLamp Pro** lights. No Wi-Fi, no cloud, no account, no ads, and no background service running in memory.

### What it gives you

- **Quick Settings shortcut (like Flashlight):** Pull down the notification shade and tap the Luma tile to toggle your room light on or off in one tap — without even opening the app. The tile subtitle shows the last sent state (`ON` or `OFF`).
- **Simple main remote & light controls:** Big Power button, explicit `ON` / `OFF` buttons, brightness slider (1–100%), cool-to-warm color temperature slider, and 3 presets (*Day*, *Evening*, *Night*).
- **Optional Gemini voice control:** Install the two tiny companion apps (**Luma ON** and **Luma OFF**) and tell Gemini to turn the light on or off hands-free.
- **13 BLE protocol profiles:** Supports 4 major cheap-LED/ceiling-lamp ecosystems directly over BLE advertising packets (no system Bluetooth pairing or GATT connection).
- **Private by design:** Only requests `BLUETOOTH_ADVERTISE` and `BLUETOOTH_CONNECT`. No internet, no location, and no Bluetooth scanning permissions.

> **Language note:** The current in-app UI is in Romanian. Exact Romanian button labels are shown in italics below so anyone can follow along easily.

---

## Download & Install

Pre-built debug-signed APKs are available on [GitHub Releases](https://github.com/Aurasj/luma/releases/tag/v0.5.0) (Android 12 / API 31+):

- **`luma-0.5.0-debug.apk`** — Main Luma app (`ro.aurasj.luma`)
- **`luma-on-debug.apk`** *(optional)* — Launches the `ON` command for Gemini voice control (`ro.aurasj.luma.on`)
- **`luma-off-debug.apk`** *(optional)* — Launches the `OFF` command for Gemini voice control (`ro.aurasj.luma.off`)

All three release APKs share the same debug signing key, so Android's signature-level permission (`ro.aurasj.luma.permission.CONTROL`) works out of the box. If you build from source instead, install all three together using `deploy.ps1 -Voice` so their signing keys match.

---

## First-Time Setup & Pairing

1. Enable Bluetooth, open **Luma**, and tap **Allow Bluetooth** (*Permite Bluetooth*) to grant access to nearby devices. Do **not** search for or pair the lamp inside Android's system Bluetooth menu.
2. Open **Pairing** (*Asociere*), choose the manufacturer app and protocol version, and tap **Use \<profile\>** (*Folosește*) if you changed it. Stand close to the lamp and keep only the lamp(s) you want to pair powered on.
3. Turn the lamp **off** at the wall switch for 5 seconds, turn it back **on**, and immediately tap **Pair** (*Asociază*). A brief flash from the lamp usually confirms pairing.
4. Test **OFF**, then **ON**. If nothing happens, move closer and retry pairing right after power-on (or try the next protocol version).
5. Tap **Add Luma to Quick Settings** (*Adaugă Luma în Setări rapide*) and confirm the prompt (Android 13+). You can also edit your Quick Settings panel manually and drag the **Luma** bulb tile next to Flashlight or Wi-Fi.

Once Android reports that the tile is added, the in-app button hides automatically. Removing the tile brings it back.

> **One-way BLE note:** These lamps do not send confirmation back to the phone. The Power button and Quick Settings tile alternate `ON`/`OFF` starting with `ON`, and the subtitle only reflects the last command sent by Luma. If you use a physical remote, resync by tapping explicit **ON** or **OFF**. Do not clear app data if you want to keep your paired controller ID.

---

## Voice Control with Gemini (Optional)

The `:voice` module provides two tiny launcher apps — **Luma ON** and **Luma OFF** — that trigger one fixed command and immediately close. They require no microphone, internet, or Bluetooth permissions.

1. Confirm that **ON** and **OFF** work inside Luma first, and keep Bluetooth turned on.
2. Install **`luma-on-debug.apk`** and **`luma-off-debug.apk`** (with the same signing key as Luma).
3. Make sure **Gemini** is set as your phone's **default digital assistant**.
4. Open Gemini, go to **Personal Context → Instructions** (in whatever language you prefer — English, Romanian, etc.), and add custom instructions so Gemini knows what to open. **Without these instructions, Gemini won't know that it should launch Luma ON / Luma OFF.**

   **English example:**
   - `When I say "turn off the light", open the Luma OFF app.`
   - `When I say "turn on the light", open the Luma ON app.`

   **Romanian example:**
   - `Când spun „stinge becul”, deschide aplicația Luma OFF.`
   - `Când spun „aprinde becul”, deschide aplicația Luma ON.`

5. Unlock your phone, trigger Gemini, and say your phrase. You can also tap the **Luma ON** / **Luma OFF** app icons directly from your app drawer to test them independently of Gemini.

Security note: `CommandActivity` is protected by the signature-level permission `ro.aurasj.luma.permission.CONTROL` and only accepts `ON` and `OFF` actions. Any app able to launch a launcher icon can still trigger that fixed `ON` or `OFF` action.

---

## Supported Protocols

Start with the app listed on your lamp's QR code or manual. If a variant does not respond, power-cycle the lamp and try the next one.

| Family | Profiles | Notes |
| --- | --- | --- |
| **Zhi Guang** | `Zhijia v0`, `Zhijia v1`, `Zhijia v2`, `Zhimei v2` | Confirmed working with `Zhijia v0` on an LMX ceiling lamp. For Zhi Guang 2, try `Zhimei v2`. |
| **Zhi Jia** | `v2`, `v1`, `v0` | Start with `v2`. Frame format differs from Zhi Guang. |
| **LampSmart Pro** | `v3`, `v2`, `v1` | Start with `v3`. Pair within the first 5 seconds after power-on. |
| **FanLamp Pro** | `v3`, `v2`, `v1` | Start with `v3` and pair right after power-on. Controls the main light. |

Only one profile is active at a time and is shared across the main screen, Quick Settings tile, `Luma ON`, and `Luma OFF`. Each profile keeps its own controller ID, rolling counter, light levels, and last `ON`/`OFF` state separately. All commands use group `0`, so two lamps paired to the same profile cannot be addressed individually.

---

## Light Controls & Presets

Open **Light** (*Lumină*) to adjust:

- **Brightness** (*Luminozitate*): `1–100%`
- **Color temperature** (*Nuanța luminii*): Cool (*Rece*, left) to Warm (*Caldă*, right)
- **Presets:**
  - **Day** (*Zi*): 100% brightness, 30% warm
  - **Evening** (*Seară*): 45% brightness, 80% warm
  - **Night** (*Noapte*): 8% brightness, 100% warm

Sliders send when you release your finger. If the last power command was `OFF` (or unset), adjusting brightness or warmth automatically sends `ON` first. Wait for the current transmission to finish before sending the next command. Minimum dimming level and dual-channel white support depend on the lamp hardware.

---

## How It Works

- **`MainActivity`** and **`LumaTile`** share a singleton **`Controller`** inside the app process, so closing the UI does not cancel an active BLE burst.
- **`SharedPreferences`** stores the active profile and per-profile state (ID, counter, brightness, warmth, last `ON`/`OFF`).
- **BLE advertising formats:**
  - *Zhi Guang* and *Zhi Jia*: manufacturer-specific data (AD type `0xFF`, 16 or 26 bytes).
  - *LampSmart Pro* and *FanLamp Pro*: ordered list of 13 little-endian 16-bit service UUIDs (AD type `0x03`, 26 bytes), with AES-ECB-signed payloads on `v3`.
- **Timing:** Low-latency, high-TX-power advertising bursts — `600 ms` for pairing and `500 ms` for commands (Android timeout capped at `1000 ms`, plus a `4000 ms` watchdog if the callback never arrives).
- **Permissions:** Only `BLUETOOTH_ADVERTISE` and `BLUETOOTH_CONNECT`.

---

## Building from Source (Windows)

Requirements: JDK 21, Android SDK 35 (Build Tools `34.0.0`, Platform Tools), Gradle Wrapper 8.9, AGP 8.7.3, Kotlin 2.0.21. Configure `JAVA_HOME` and `ANDROID_HOME`, enable USB debugging, and authorize the PC on your phone.

```powershell
# Run unit tests, build debug APK, and verify signature
.\deploy.ps1 -BuildOnly

# Build, test, verify, install, and launch on a connected device
.\deploy.ps1

# Install offline on a specific device serial with the optional voice launchers
.\deploy.ps1 -Offline -Voice -Serial <ADB_SERIAL>

# Run Android Lint
.\gradlew.bat :app:lintDebug

# View runtime logs
& "$env:ANDROID_HOME\platform-tools\adb.exe" logcat -s Luma AndroidRuntime
```

Outputs:
- `app/build/outputs/apk/debug/app-debug.apk`
- `voice/build/outputs/apk/on/debug/voice-on-debug.apk` (with `-Voice`)
- `voice/build/outputs/apk/off/debug/voice-off-debug.apk` (with `-Voice`)

---

## Verification

- **Unit tests** (`app/src/test`): JUnit reference vectors covering pairing, `ON`, `OFF`, brightness, and color temperature across all 13 profiles, plus counter rollover, storage isolation, frame length, and command ordering.
- **Hardware testing:** Pairing, `ON`/`OFF` over `Zhijia v0`, the Quick Settings tile, and `Luma ON`/`Luma OFF` voice launch via Gemini were confirmed on a Samsung Galaxy A53. Additional protocol profiles and light adjustment commands match upstream reference vectors and still need broader testing on physical lamps.

---

## License & Credits

Luma is licensed under the [MIT License](LICENSE).

Protocol encoders, advertising formats, and reference test vectors are adapted from:

- [BLE-ADV-for-Humans](https://github.com/geethut-stack/BLE-ADV-for-Humans) (MIT)
- [ha-ble-adv](https://github.com/NicoIIT/ha-ble-adv) (MIT)

Full third-party MIT attribution notices are bundled in the APK at [app/src/main/assets/THIRD_PARTY_LICENSES.txt](app/src/main/assets/THIRD_PARTY_LICENSES.txt).
