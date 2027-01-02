<div align="center">

# De-Restrict Banks

**Guided keyboard and accessibility toggle for Android banking & UPI apps.**

[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026)-3DDC84?style=flat-square&logo=android&logoColor=white)](#installation)
[![Permissions](https://img.shields.io/badge/Permissions-None-1E40AF?style=flat-square)](#privacy--security)
[![Root](https://img.shields.io/badge/Root%20%2F%20Shizuku-Not%20Required-1E40AF?style=flat-square)](#how-it-works)
[![Size](https://img.shields.io/badge/Size-~5.8%20MB-475569?style=flat-square)](#privacy--security)
[![License](https://img.shields.io/badge/License-MIT-blue?style=flat-square)](LICENSE)

[How It Works](#how-it-works) • [Screenshots](#screenshots) • [Privacy & Security](#privacy--security) • [Installation](#installation)

</div>

---

Many banking and UPI apps refuse to launch when a third-party keyboard or an Accessibility Service is active. **De-Restrict Banks** saves your current setup, guides you straight to the relevant Android system Settings screens so you can manually toggle them off, launches your banking app, and guides you back to restoring your previous setup once you're done.

## Features

- **Smart App Picker** — Filters installed **UPI / banking apps** automatically, with a full searchable list of all installed apps by name or package ID.
- **Guided Launch Flow** — Snapshots your active keyboard and enabled Accessibility Services, opens the relevant Android system Settings pages so you can manually turn them off, and auto-advances when you press Back.
- **Guided Restore** — Remembers your previous configuration (e.g., third-party keyboard and specific Accessibility Services) and guides you back to the system Settings screens to manually re-enable them.
- **Direct Launch Option** — Already cleared? Tap *Open Banking App Now* to jump straight in.
- **No Root or Special Privileges** — Does not silently change keyboard or Accessibility Service settings; all changes are made manually by the user in Android system Settings. Works on stock Android without Root, Shizuku, or ADB.

## How It Works

Because Android blocks regular apps from silently changing keyboards or disabling Accessibility Services without elevated privileges, De-Restrict Banks never modifies these settings automatically. Instead, it uses a guided manual loop:

1. **Select** your banking or UPI app from the picker.
2. **Start Guided Launch** — De-Restrict Banks saves a snapshot of your current keyboard and active third-party Accessibility Services.
3. **Disable manually** — When prompted by the on-screen toast, manually switch off flagged items in Android system Settings, then press **Back**. The app automatically moves to the next required step.
4. **Use your banking app** — Once cleared, your banking app opens automatically.
5. **Restore manually** — Return to De-Restrict Banks when you're finished, tap **Restore Previous Settings**, and manually re-enable your saved keyboard and Accessibility Services when prompted.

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

De-Restrict Banks is designed with minimal surface area:

| App Info |
| :---: |
| <img src="assets/app-info.png" width="240" alt="App Info on test device showing no permissions requested" /> |

- **No permissions declared** — `AndroidManifest.xml` declares no `<uses-permission>` entries (no `INTERNET`, no `QUERY_ALL_PACKAGES`, no Accessibility, Overlay, or Storage permissions).
- **Scoped package visibility** — Uses Android `<queries>` entries only for UPI apps, launcher apps, input methods, and accessibility services.
- **No network or analytics references found** — No networking or analytics libraries/references were found in `app/src/main` or `app/build.gradle*` during review.
- **Observed footprint** — Measured at `5.82 MB` installed on the test device shown above (actual size and battery/data stats may vary by device and Android version).

## Installation

**Requirements:** Android 8.0 or higher (`minSdk 26`, `targetSdk 35`, `compileSdk 35`).

1. Download the latest APK from the [Releases](https://github.com/VinuXD/De-Restrict-Banks/releases) page.
2. Install the APK on your Android device.
3. Open **De-Restrict Banks**, pick your banking app, and tap **Open Banking App (Guided)**.

## Roadmap

- [ ] Custom shortcut / quick-tile support for frequently used UPI apps
- [ ] Optional auto-dismiss of saved snapshot after restore verification
- [ ] Improved detection for OEM-specific banking restrictions

## License

Licensed under the [MIT License](LICENSE).
