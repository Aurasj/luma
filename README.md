# Luma

Local Bluetooth Low Energy (BLE) remote for Android (12+) that controls Zhi Guang, Zhi Jia, LampSmart Pro, and FanLamp Pro lights directly over BLE advertising packets. Includes brightness and color temperature controls, a Quick Settings tile, and optional standalone voice-launcher apps.

No internet connection, no account, no cloud, and no persistent background service. The current in-app UI is in Romanian (labels are noted in parentheses below).

## Features

- **13 BLE protocol profiles** across 4 lighting families (Zhi Guang, Zhi Jia, LampSmart Pro, FanLamp Pro)
- **One-tap Quick Settings tile** that toggles ON/OFF and displays the last sent state
- **Brightness & color temperature sliders** (1–100% brightness, cool-to-warm white) with 3 built-in presets
- **Optional Gemini / voice launcher apps** (`Luma ON` and `Luma OFF`) with signature-protected IPC
- **Offline & privacy-friendly** — only requests `BLUETOOTH_ADVERTISE` and `BLUETOOTH_CONNECT`; no location, scanning, or internet permissions
- **Zero GATT connections** — transmits short legacy BLE advertising bursts directly from the app process

## Supported Protocols

Start with the app printed on your lamp's QR code or used by the manufacturer. If a variant does not respond, power-cycle the lamp and repeat pairing with the next variant.

| Family | Profiles | Notes |
| --- | --- | --- |
| **Zhi Guang** | `Zhijia v0`, `Zhijia v1`, `Zhijia v2`, `Zhimei v2` | Tested with `Zhijia v0` on an LMX ceiling lamp. For Zhi Guang 2, try `Zhimei v2`. |
| **Zhi Jia** | `v2`, `v1`, `v0` | Start with `v2`. Frames differ from Zhi Guang. |
| **LampSmart Pro** | `v3`, `v2`, `v1` | Start with `v3`. Send pairing within the first 5 seconds after power-on. |
| **FanLamp Pro** | `v3`, `v2`, `v1` | Start with `v3` and pair immediately after power-on. Controls the main light. |

Only one profile is active at a time and is shared by the main screen, Quick Settings tile, `Luma ON`, and `Luma OFF`. Each profile stores its own controller ID, rolling counter, light levels, and last ON/OFF state separately. Two lamps using the same profile cannot be addressed individually (group `0`).

## First-Time Setup

1. Turn on Bluetooth, open **Luma**, and tap **Allow Bluetooth** (*Permite Bluetooth*) to grant nearby devices access. Do **not** search for or pair the lamp in Android's system Bluetooth menu.
2. Open **Pairing** (*Asociere*), pick the manufacturer app and protocol version, and tap **Use \<profile\>** (*Folosește*) if you changed it. Move the phone close to the lamp and keep only the lamp(s) you want to pair powered on.
3. Turn the lamp **off** at the wall switch for 5 seconds, turn it back **on**, and immediately tap **Pair** (*Asociază*). A brief flash from the lamp may confirm pairing.
4. Test **OFF**, then **ON**. If the lamp does not respond, move closer and retry pairing right after power-on.
5. Tap **Add Luma to Quick Settings** (*Adaugă Luma în Setări rapide*) and confirm the prompt (Android 13+), or edit your Quick Settings panel manually and drag the Luma tile where you want it.

> **Note:** BLE advertising is one-way — the lamp does not send acknowledgments. The Power button and Quick Settings tile alternate ON/OFF starting with ON, and the subtitle reflects only the last command sent by Luma. If you use a physical remote, resync by tapping explicit **ON** or **OFF**. Do not clear app data if you want to keep your paired controller ID.

After Android reports that the tile is added, the in-app "Add to Quick Settings" button hides automatically (if you added it before an update, pull down the panel once until the icon is visible). Removing the tile makes the button reappear.

## Light Controls & Presets

Open **Light** (*Lumină*) to adjust:

- **Brightness** (*Luminozitate*): 1–100%
- **Color temperature** (*Nuanța luminii*): Cool (*Rece*, left) to Warm (*Caldă*, right)
- **Presets**:
  - **Day** (*Zi*): 100% brightness, 30% warm
  - **Evening** (*Seară*): 45% brightness, 80% warm
  - **Night** (*Noapte*): 8% brightness, 100% warm

Sliders transmit when you release your finger. If the last power command was `OFF` (or unset), adjusting brightness/warmth automatically sends `ON` first. Wait for the current sequence to finish before sending the next command.

Displayed percentages reflect the values transmitted by the phone; actual dimming floor and dual-channel white support depend on the lamp hardware.

## Optional Voice Launchers (Gemini)

The `:voice` module builds two tiny companion apps — **Luma ON** (`ro.aurasj.luma.on`) and **Luma OFF** (`ro.aurasj.luma.off`) — signed with the same key as Luma. Install them via `.\deploy.ps1 -Voice` (or download them from the release if included).

1. Confirm that `ON` and `OFF` work inside Luma first, and keep Bluetooth enabled.
2. With the phone unlocked, open Gemini and ask it to open **Luma ON** or **Luma OFF** (for example, on a tested Galaxy A53 in Romanian, saying *"Deschide lumina"* launched `Luma ON`).
3. You can also test both icons directly from the app drawer independently of assistant recognition.

Each launcher triggers a single fixed command and closes immediately. The internal `CommandActivity` is guarded by the signature-level permission `ro.aurasj.luma.permission.CONTROL` and accepts only `ON` and `OFF` actions. The companion apps request no microphone, internet, or Bluetooth permissions.

## Installation

Pre-built debug-signed APKs are attached to [GitHub Releases](https://github.com/Aurasj/luma/releases).

- `luma-0.5.0-debug.apk` — main Luma app (`ro.aurasj.luma`, Android 12+ / API 31+)

If you also want the **Luma ON** / **Luma OFF** companion apps, build and install all three together with the same signing key using `deploy.ps1 -Voice` so their signature permission matches.

## Architecture

- **`MainActivity`** and **`LumaTile`** share a singleton **`Controller`** inside the app process so closing the UI does not cancel an active advertising burst.
- **`SharedPreferences`** stores the active profile and, per profile, its generated controller ID, rolling counter, brightness/warmth values, and last ON/OFF state.
- **BLE frame formats**:
  - *Zhi Guang* and *Zhi Jia* use manufacturer-specific data (AD type `0xFF`, 16 or 26 bytes).
  - *LampSmart Pro* and *FanLamp Pro* use an ordered list of 13 little-endian 16-bit service UUIDs (AD type `0x03`, 26 bytes), with AES-ECB-signed payloads on `v3`.
- **Advertising parameters**: `ADVERTISE_MODE_LOW_LATENCY`, `ADVERTISE_TX_POWER_HIGH`, 600 ms burst for pairing and 500 ms for commands (Android timeout capped at 1000 ms, plus a 4000 ms watchdog for missing callbacks).
- **Permissions**: `BLUETOOTH_ADVERTISE` (transmit) and `BLUETOOTH_CONNECT` (adapter state check) only.

## Building from Source (Windows)

Requirements: JDK 21, Android SDK 35 (Build Tools `34.0.0`, Platform Tools), Gradle Wrapper 8.9, AGP 8.7.3, Kotlin 2.0.21. Set `JAVA_HOME` and `ANDROID_HOME`, enable USB debugging, and authorize the computer on your phone.

```powershell
# Run unit tests, build debug APK, and verify signature
.\deploy.ps1 -BuildOnly

# Build, test, verify, install, and launch on a connected device
.\deploy.ps1

# Install offline with a specific device serial and the optional voice launchers
.\deploy.ps1 -Offline -Voice -Serial <ADB_SERIAL>

# Run Android Lint
.\gradlew.bat :app:lintDebug

# View runtime logs
& "$env:ANDROID_HOME\platform-tools\adb.exe" logcat -s Luma AndroidRuntime
```

Built APK path: `app/build/outputs/apk/debug/app-debug.apk` (and `voice/build/outputs/apk/{on,off}/debug/voice-{on,off}-debug.apk` when using `-Voice`).

## Verification

- **Unit tests** (`app/src/test`): JUnit reference vectors for pairing, ON, OFF, brightness, and color temperature across all 13 profiles, plus counter rollover, storage isolation, frame sizing, and adjustment command ordering checks.
- **Hardware testing**: Pairing, ON/OFF control over `Zhijia v0`, the Quick Settings tile, and `Luma ON`/`Luma OFF` voice launch were verified on a Samsung Galaxy A53. Additional protocol profiles and light adjustment commands match upstream reference vectors and still need broader physical device verification.

## Credits & Third-Party Licenses

Protocol encoders, advertising formats, and test vectors are adapted from:

- [BLE-ADV-for-Humans](https://github.com/geethut-stack/BLE-ADV-for-Humans) (MIT)
- [ha-ble-adv](https://github.com/NicoIIT/ha-ble-adv) (MIT)

Full MIT attribution notices are bundled in the APK at [app/src/main/assets/THIRD_PARTY_LICENSES.txt](app/src/main/assets/THIRD_PARTY_LICENSES.txt).
