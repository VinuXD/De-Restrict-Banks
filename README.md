<div align="center">

# De-Restrict Banks

**Guided keyboard and accessibility toggle for Android banking & UPI apps.**

[![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=flat-square&logo=android&logoColor=white)](#)
[![Permissions](https://img.shields.io/badge/Permissions-None-1E40AF?style=flat-square)](#privacy--security)
[![Root](https://img.shields.io/badge/Root%20%2F%20Shizuku-Not%20Required-1E40AF?style=flat-square)](#how-it-works)
[![Size](https://img.shields.io/badge/Size-~5.8%20MB-475569?style=flat-square)](#privacy--security)
[![License](https://img.shields.io/badge/License-MIT-blue?style=flat-square)](LICENSE)

[How It Works](#how-it-works) • [Screenshots](#screenshots) • [Privacy & Security](#privacy--security) • [Installation](#installation)

</div>

---

Many banking and UPI apps refuse to launch when a third-party keyboard or an Accessibility Service is active. **De-Restrict Banks** eliminates the manual back-and-forth through Android Settings by saving your current setup, guiding you straight to the exact Settings screens to toggle them off, launching your banking app automatically, and restoring your previous setup once you're done.

## Features

- **Smart App Picker** — Filters installed **UPI / banking apps** automatically, with a full searchable list of all installed apps by name or package ID.
- **Guided Launch Flow** — Snapshots your active keyboard and enabled Accessibility Services, opens the exact Settings pages you need, and auto-advances when you press Back.
- **One-Tap Restore** — Remembers your previous configuration (e.g., third-party keyboard and specific accessibility services) and guides you right back to re-enabling them.
- **Direct Launch Option** — Already cleared? Tap *Open Banking App Now* to jump straight in.
- **Zero Special Privileges** — Works on stock Android without Root, Shizuku, or ADB.

## How It Works

Because Android blocks regular apps from silently changing keyboards or disabling Accessibility Services without elevated privileges, De-Restrict Banks uses a fast, guided loop:

1. **Select** your banking or UPI app from the picker.
2. **Start Guided Launch** — De-Restrict Banks saves a snapshot of your current keyboard and active third-party Accessibility Services.
3. **Disable** flagged items when prompted by the on-screen toast, then press **Back**. The app automatically moves to the next required step.
4. **Use your banking app** — Once cleared, your banking app opens automatically.
5. **Restore** — Return to De-Restrict Banks when you're finished and tap **Restore Previous Settings** to revert everything in seconds.

## Screenshots

### Main Workflow

| Select Banking App | Flagged Settings Detected | Ready to Restore |
| :---: | :---: | :---: |
| <img src="assets/select-app.png" width="240" alt="Select Banking App" /> | <img src="assets/home-flagged.png" width="240" alt="Current Device Settings Flagged" /> | <img src="assets/home-restore.png" width="240" alt="Saved Settings to Restore" /> |

### Guided Settings Toggles

| 1. Switch Off Keyboard | 2. Disable Accessibility | 3. Restore Keyboard | 4. Re-enable Accessibility |
| :---: | :---: | :---: | :---: |
| <img src="assets/disable-keyboard.png" width="190" alt="Switch off third-party keyboard" /> | <img src="assets/disable-accessibility.png" width="190" alt="Disable third-party accessibility service" /> | <img src="assets/restore-keyboard.png" width="190" alt="Switch back to previous keyboard" /> | <img src="assets/restore-accessibility.png" width="190" alt="Re-enable accessibility service" /> |

## Privacy & Security

De-Restrict Banks is designed to be minimal and strictly offline:

| App Info |
| :---: |
| <img src="assets/app-info.png" width="240" alt="App Info showing zero permissions and zero data usage" /> |

- **No permissions requested** — No Accessibility access, no Overlay permission, no Storage access.
- **No network access** — `0 B` mobile/Wi-Fi data used. Nothing ever leaves your device.
- **No background drain** — `0%` battery usage in the background.
- **Lightweight** — Under `6 MB` installed.

## Installation

1. Download the latest APK from the [Releases](https://github.com/VinuXD/De-Restrict-Banks/releases) page.
2. Install the APK on your Android device.
3. Open **De-Restrict Banks**, pick your banking app, and tap **Open Banking App (Guided)**.

## Roadmap

- [ ] Custom shortcut / quick-tile support for frequently used UPI apps
- [ ] Optional auto-dismiss of saved snapshot after restore verification
- [ ] Improved detection for OEM-specific banking restrictions

## License

Licensed under the [MIT License](LICENSE).
