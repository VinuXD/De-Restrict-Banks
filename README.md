# De-Restrict Banks

A lightweight, generic Android app that helps anyone switch away from third-party keyboards and third-party Accessibility Services before opening a banking/UPI app — and restore their previous setup afterwards.

No Termux. No root. No Shizuku. No ADB (not even one-time). No special permissions.

---

## How It Works

1. **Choose a banking app** (remembered for next time).
   - Filter by **UPI Apps** (apps handling `upi://pay`) or browse **All Apps**, with live search.
2. **Tap "Open Banking App (Guided)"**:
   - Snapshots your current third-party keyboard and enabled third-party Accessibility Services (without overwriting an active snapshot).
   - Takes you straight to **Keyboard settings** if a third-party keyboard is active.
   - When you press **Back** and return to the app, automatically takes you to **Accessibility settings** if any third-party Accessibility Services are enabled.
   - When you press **Back** again, automatically launches your selected banking app.
3. **Tap "Restore Previous Settings"** after banking:
   - Shows the exact keyboard and Accessibility Services saved before you switched.
   - Guides you back through Keyboard and Accessibility settings to turn them back on.

---

## Why Switching Is Guided (Not Silent)

Android restricts `WRITE_SECURE_SETTINGS` to privileged/system apps. Without root, Shizuku, or ADB, no regular Android app can silently:

- change the default keyboard (`default_input_method`), or
- enable/disable third-party Accessibility Services (`enabled_accessibility_services`).

Using only standard, non-privileged Android APIs, **De-Restrict Banks** can:

- read your current active keyboard and detect whether it is a system or third-party keyboard,
- read which third-party Accessibility Services are currently enabled,
- discover UPI apps via `<queries>` (`upi://pay`) and launchable apps without `QUERY_ALL_PACKAGES`,
- remember your selected banking app and pre-banking settings snapshot locally,
- jump straight to the exact system Settings screens (and system Keyboard Picker),
- auto-advance when you press Back and launch your banking app automatically.

---

## Project Structure

```text
app/src/main/java/com/derestrictbanks/app/
  MainActivity.kt       # Dashboard, live status, guided flow & restore controller
  AppPickerActivity.kt  # Searchable app selector with UPI / All Apps filter chips
  FlowCoordinator.kt    # Pure Kotlin workflow state machine (unit tested)
  SavedStateStore.kt    # SharedPreferences storage with non-overwriting snapshot
  SystemInspector.kt    # Read-only Android API inspector (IME, A11y, UPI apps)
```

---

## Build & Test

Requires Java 17+ and Android SDK (API 35).

```bash
gradle testDebugUnitTest assembleDebug
```

Debug APK output:

```text
app/build/outputs/apk/debug/app-debug.apk
```
