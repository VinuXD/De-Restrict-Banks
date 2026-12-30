# Banking Mode (Termux Utility)

A minimal, single-file Bash utility (`~/bin/banking`) for the **Nothing Phone (3a)** running **Nothing OS C5.0 / Android 17** with:

- **HDFC PayZapp** (`com.hdfcbank.payzapp`, legacy fallback `com.enstage.wibmo.hdfc`)
- **Key Mapper** (`io.github.sds100.keymapper`)
- **PixelBoard** (`com.akshaykadam.pixelboard` or `com.instodia.pixelboard`)
- **Gboard** (`com.google.android.inputmethod.latin`)

No new Android apps. No root. No Shizuku. No permanent ADB or Wireless Debugging. No APK or PayZapp modifications.

---

## Technical Investigation & Permission Limitations

Your initial device audit showed:

```text
cmd: Failure calling service package: Failed transaction (2147483646)
cmd: Failure calling service settings: Failed transaction (2147483646)
```

Why this happens on Android 17 (and modern Android generally):

1. **Binder IPC rejection (`2147483646` / `0x7ffffffe`)**: Termux executes as an unprivileged `untrusted_app` UID, not `shell` (UID 2000) or `root` (UID 0). SELinux and Binder checks reject direct `pm`, `settings`, `dumpsys`, and `ime` calls to `system_server`. Having those binaries installed does not grant permission to invoke system services.
2. **`WRITE_SECURE_SETTINGS` restrictions**: `WRITE_SECURE_SETTINGS` is a `signature|privileged|development` permission. Normal apps cannot grant it to themselves. On unprivileged Termux without root, Shizuku, or ADB, `default_input_method` and `enabled_accessibility_services` **cannot be modified automatically**.
3. **Foreground activity monitoring**: `dumpsys activity activities` and `UsageStatsManager` (`PACKAGE_USAGE_STATS`) are unavailable to unprivileged Termux shells. Automatic detection of exiting PayZapp is therefore impossible under strict Termux-only constraints.
4. **What `banking` actually does in restricted Termux**:
   - Probes real command/permission availability without mutating any settings (`banking doctor`).
   - Refuses to fake success when Binder rejects calls.
   - Guides you through the safe manual fallback (and attempts to open Android's Keyboard/Accessibility Settings pages directly only if `am start` is permitted).
   - Attempts to launch PayZapp if permitted; otherwise prompts you to open it manually.
   - Waits interactively (`Enter` or `Ctrl+C`) and reminds you to restore settings—never claiming automatic restoration ran for changes it didn't make.
5. **What `banking` also supports when authorized**:
   - Full backup → switch keyboard to Gboard → strip only Key Mapper from `enabled_accessibility_services` (preserving all other Accessibility Services) → mandatory read-back verification → launch → foreground monitoring → crash/early-exit detection → verified restoration of only the settings it changed.

> **Tip**: Key Mapper 4.6+/4.7+ includes per-app **Constraints** in its UI, which can reduce how often you need to toggle it manually without adding any new apps.

---

## Installation (Termux)

```bash
mkdir -p ~/bin
cp banking ~/bin/banking
chmod +x ~/bin/banking
```

Ensure `~/bin` is on your `PATH` (add to `~/.bashrc` if missing):

```bash
echo 'export PATH="$HOME/bin:$PATH"' >> ~/.bashrc
source ~/.bashrc
```

Optional environment overrides (if your device uses different package/component IDs):

```bash
export BANKING_PAYZAPP_PKG="com.hdfcbank.payzapp"
export BANKING_PIXELBOARD_PKG="com.akshaykadam.pixelboard"
export BANKING_KEYMAPPER_PKG="io.github.sds100.keymapper"
export BANKING_GBOARD_IME="com.google.android.inputmethod.latin/com.android.inputmethod.latin.LatinIME"
```

---

## Usage

| Command | Description |
| --- | --- |
| `banking` | Start the Banking Mode workflow (backup, switch/fallback, launch, monitor, restore) |
| `banking status` | Show session state, saved backup, and live settings (when readable) |
| `banking restore` | Emergency restore of saved settings that the script itself changed |
| `banking doctor` | Read-only diagnostic of permissions, Binder access, packages, and settings |
| `banking logs` | View recent entries from `~/.banking-mode/banking.log` |

Local state directory:

```text
~/.banking-mode/
  backup.json    # Original configuration snapshot (never overwritten while unrestored)
  state.json     # Active session phase and which settings were modified
  banking.log    # Timestamped activity log
  lock.dir/      # Atomic mkdir lock with PID to prevent duplicate instances
```

---

## Recovery Procedure

If Android kills Termux or the script terminates unexpectedly (`SIGKILL` / OOM kill cannot be trapped by Bash, so **automatic restoration after process death is not guaranteed**):

1. Open Termux and inspect what happened:
   ```bash
   banking status
   banking logs
   ```
2. Run emergency restoration:
   ```bash
   banking restore
   ```
3. If Termux lacks permission to restore automatically (expected in unprivileged Android 17 Termux), restore manually:
   - **Keyboard**: Android Settings → System → Keyboard → Default keyboard → **PixelBoard**
   - **Accessibility**: Android Settings → Accessibility → **Key Mapper** → **On**
4. If a stale lock remains from a killed session, the next `banking` or `banking restore` run automatically removes it once it verifies the recorded PID is no longer running.

---

## Mock Test Results

Verified offline with `./test_banking.sh` (**40 passed, 0 failed**):

- Syntax check (`bash -n banking`).
- **Restricted Termux simulation** (matches `Failed transaction (2147483646)` from the device audit): `doctor` reports `pm`, `settings`, `dumpsys` blocked without mutating anything; `banking` prints the manual fallback and records `changed_ime: false`; `status` and `logs` work cleanly.
- **Privileged workflow simulation**: detects PayZapp, Key Mapper, Gboard, and PixelBoard; switches keyboard to Gboard; disables only Key Mapper while preserving other Accessibility Services; verifies every write by reading back; launches PayZapp; detects foreground entry and exit; restores exact original keyboard and Accessibility Services list.
- **Reliability guards**: catches silent write failures on read-back; refuses to overwrite an unrestored `backup.json`; restores only settings the script changed; detects early PayZapp exit/crash; blocks concurrent instances with atomic `mkdir` lock and clears stale locks; restores settings and releases lock on `SIGTERM`.

Real on-device execution on your Nothing Phone (3a) should start with the read-only diagnostic:

```bash
banking doctor
```
