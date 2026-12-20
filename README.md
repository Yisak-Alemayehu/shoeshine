# ShineBot

Native Android controller for **ShineBot**, Yisak Alemayehu’s HCI university project: an automatic shoe shine machine driven by an Arduino Uno over Classic Bluetooth (HC-05 / HC-06).

The phone talks to the machine with Bluetooth Serial Port Profile (RFCOMM SPP). A built-in **Demo / Simulator** mode runs the same Arduino protocol so the full UI can be presented when the hardware is not powered on.

## Features

- Splash, onboarding, paired-device picker, Home, live shining countdown, Done / rating, History, and Settings
- Dark-first Material 3 UI with light theme support, matching the ShineBot design system
- Classic Bluetooth SPP (`00001101-0000-1000-8000-00805F9B34FB`)
- Runtime permissions for Android 12+ (`BLUETOOTH_CONNECT`, `BLUETOOTH_SCAN`) and Android 8–11 (`BLUETOOTH`, `BLUETOOTH_ADMIN`, `ACCESS_FINE_LOCATION`)
- Parser for every Arduino status line, including remaining seconds, limit switch, and ultrasonic distance
- Emergency stop, shoe-lifted safety dialog, Bluetooth-lost dialog, and no-shoe guard
- Demo mode with simulated shoe placement, countdown, stop, and completion

## Open in Android Studio

1. Install [Android Studio](https://developer.android.com/studio) with Android SDK 35.
2. **File → Open** and choose this repository.
3. Let Gradle sync, then run the `app` configuration on a phone or emulator (API 26+).

Bluetooth hardware needs a real phone. The emulator can still run Demo mode.

## Build an APK

```bash
./gradlew assembleDebug
```

The installable file is:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Install it with:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Run unit tests:

```bash
./gradlew testDebugUnitTest
```

## Pair with HC-05 / HC-06

1. Power the Arduino and Bluetooth module. The module UART is **9600 baud**.
2. On the phone, open **Settings → Bluetooth**.
3. Pair **HC-05** or **HC-06**. The PIN is usually **`1234`** or **`0000`**.
4. Open ShineBot, grant Bluetooth permission, pick the module, and tap **Connect**.
5. Place a shoe on the stand, choose Quick / Normal / Deep, then press **START**.

The app only lists devices that are already paired in Android settings. Pair first, then connect from ShineBot.

## Serial protocol

App → Arduino (single ASCII characters):

| Command | Meaning |
| --- | --- |
| `1` | Quick mode (15 s) |
| `2` | Normal mode (30 s) |
| `3` | Deep mode (45 s) |
| `S` | Start shining |
| `X` | Emergency stop |
| `?` | Request status and sensor readings |

Arduino → App (newline-delimited):

- `Auto Shoe Shine Machine READY! Send ? to check sensors.`
- `Shoe detected! Choose mode (A/B/C/D or 1/2/3) & press * or S.`
- `Mode selected: Quick (15s)` / `Normal (30s)` / `Deep (45s)` / `Custom (<N>s)`
- `Shining started: <mode>`
- `Remaining: <N>s`
- `STOPPED: <reason>`
- `DONE! Remove your shoe.`
- `Place a shoe on the platform first!`
- `Shoe removed. Back to IDLE.`
- `Status: <IDLE\|READY\|SHINING> \| Mode: <mode> \| Switch: <PRESSED\|OPEN> \| Dist: <N>cm`

Custom time (5–90 s) is fully supported in Demo mode. The documented hardware commands are `1`, `2`, `3`, `S`, `X`, and `?`.

## Demo mode

On the Connect screen or in Settings, turn on **Demo / Simulator**. ShineBot then uses a software Arduino that emits the same protocol lines. Use **Place shoe** / **Lift shoe** on Home to drive the sensor states.

## Architecture

- **UI:** Jetpack Compose screens
- **ViewModel:** `ShineViewModel` owns connection, machine, and navigation state
- **Protocol:** `ArduinoProtocol` parses every inbound line
- **Transport:** `BluetoothSppManager` for hardware, `ShineSimulator` for demo
- **Tests:** protocol parser, simulator, and ViewModel state transitions

## Project owner

Yisak Alemayehu · HCI course project · Unity University
