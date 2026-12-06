<div align="center">

<img src="assets/ctrlx-hero.png" alt="CTRLX PC Remote Banner" width="100%" />

# CTRLX

**Wireless PC Remote, Precision Touchpad, & Virtual Xbox 360 Gamepad**

Turn your Android smartphone into a low-latency wireless mouse, keyboard, media remote, power controller, and Xbox 360 gamepad for Windows over local Wi-Fi or hotspot.

</div>

---

## Key Features

- **Zero-Config LAN & Hotspot Discovery**: Automatically finds your Windows PC via UDP broadcast, hotspot gateway probing, and mDNS—no manual IP typing required.
- **PIN-Verified Pairing**: Every connection requires entering the 6-digit PIN displayed on the PC dashboard for secure local access.
- **Precision Touchpad**: Smooth pointer tracking, tap-to-click, two-finger scrolling, and dedicated Left/Right mouse buttons.
- **Virtual Xbox 360 Gamepad**:
  - Dual analog joysticks (`LS` / `RS`), 4-way D-Pad, `A/B/X/Y`, `LB`/`RB`, `LT`/`RT`, `Back`, `Start`, and `Guid` buttons.
  - Responsive layout scaling across phone screen sizes + built-in **on-screen Layout Editor (`⚙`)** to drag and resize clusters to your hands.
  - Real-time Xbox 360 emulation on Windows via **ViGEmBus** (`ViGEmClient.dll` + JNA), supporting multiple simultaneous players.
- **Quick Actions Hub**:
  - **Soft Keyboard**: Type directly on your phone's keyboard and send text/keys to your PC.
  - **Media & Volume Deck**: Play/Pause, Next/Prev track, Volume Up/Down, and Mute.
  - **PC Power Controls**: Lock workstation, Sleep, Restart, or Shut Down remotely.

---

## Project Architecture

```text
ctrlx/
├── assets/             # App icons (mobile PNG, PC PNG/ICO) & product hero banner
├── bridge/             # Native ViGEmClient.dll for virtual Xbox 360 controller input
├── installer/          # Inno Setup script (ctrlx_setup.iss) for Windows installer
├── mobile-client/      # Android client (Java + Gradle)
├── network-server/     # Embedded TCP/UDP server, PIN pairing, input & ViGEm bridge
├── pc-client/          # JavaFX desktop dashboard & launcher
└── pom.xml             # Parent Maven build (network-server + pc-client)
```

---

## Prerequisites

- **Windows 10 / 11 (x64)**
- **Java JDK 25** (for `network-server` and `pc-client`)
- **Java JDK 21** + **Android SDK** (for building `mobile-client`)
- **Apache Maven 3.9+**
- **[ViGEmBus Driver](https://github.com/nefarius/ViGEmBus/releases)** installed on Windows (required only for virtual Xbox 360 gamepad emulation)

---

## Build & Run

### Build Everything (PC + Android)

1. **Android APK**:
   ```bat
   cd mobile-client
   gradlew.bat assembleDebug
   ```
   Install `mobile-client\app\build\outputs\apk\debug\app-debug.apk` on your phone (or via `adb install -r`).

2. **PC Receiver & Dashboard**:
   ```bat
   mvn install -DskipTests
   mvn -pl pc-client javafx:run
   ```

> **Tip**: A local gitignored `ctrlx.bat` helper can be kept at the root to build + install the APK and launch the PC dashboard in one click (`ctrlx.bat`, or `ctrlx.bat release` to package `dist/`).

---

## Quick Start

1. Connect your Windows PC and Android phone to the **same Wi-Fi network** (or use a mobile/Windows hotspot).
2. Launch **CTRLX** on your PC—your computer name and **6-digit Pairing PIN** appear on the dashboard.
3. Open **CTRLX** on your phone, tap your PC from **Available Computers**, and enter the PIN.
4. Switch between **Connect** (Quick Actions: Keyboard, Media, Power), **Touchpad**, and **Gamepad** from the bottom bar.
