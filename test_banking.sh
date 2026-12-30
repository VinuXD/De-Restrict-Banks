#!/usr/bin/env bash
# Mock test suite for Banking Mode (runs completely offline on Linux/Termux).
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BANKING="$SCRIPT_DIR/banking"
chmod +x "$BANKING"

TMP_ROOT="$(mktemp -d)"
trap 'rm -rf "$TMP_ROOT"' EXIT

PASS=0
FAIL=0

pass() { printf '[PASS] %s\n' "$1"; PASS=$((PASS + 1)); }
fail() { printf '[FAIL] %s: %s\n' "$1" "$2"; FAIL=$((FAIL + 1)); }

assert_contains() {
  local name="$1" haystack="$2" needle="$3"
  if [[ "$haystack" == *"$needle"* ]]; then
    pass "$name"
  else
    fail "$name" "expected output to contain '$needle' (got: $haystack)"
  fi
}

assert_eq() {
  local name="$1" actual="$2" expected="$3"
  if [[ "$actual" == "$expected" ]]; then
    pass "$name"
  else
    fail "$name" "expected '$expected', got '$actual'"
  fi
}

# Helper to create a mock Android bin/ environment
setup_mock_restricted() {
  local dir="$1"
  mkdir -p "$dir/bin" "$dir/home"
  cat >"$dir/bin/pm" <<'EOF'
#!/usr/bin/env bash
echo "cmd: Failure calling service package: Failed transaction (2147483646)" >&2
exit 1
EOF
  cat >"$dir/bin/settings" <<'EOF'
#!/usr/bin/env bash
echo "cmd: Failure calling service settings: Failed transaction (2147483646)" >&2
exit 1
EOF
  cat >"$dir/bin/dumpsys" <<'EOF'
#!/usr/bin/env bash
echo "cmd: Failure calling service activity: Failed transaction (2147483646)" >&2
exit 1
EOF
  cat >"$dir/bin/am" <<'EOF'
#!/usr/bin/env bash
echo "cmd: Failure calling service activity: Failed transaction (2147483646)" >&2
exit 1
EOF
  cat >"$dir/bin/ime" <<'EOF'
#!/usr/bin/env bash
echo "cmd: Failure calling service input_method: Failed transaction (2147483646)" >&2
exit 1
EOF
  chmod +x "$dir/bin/"*
}

setup_mock_privileged() {
  local dir="$1"
  mkdir -p "$dir/bin" "$dir/home" "$dir/db"

  # Initial mock secure settings
  printf '%s' "com.akshaykadam.pixelboard/com.android.inputmethod.latin.LatinIME" >"$dir/db/default_input_method"
  printf '%s' "com.example.other/.OtherService:io.github.sds100.keymapper/.MyAccessibilityService" >"$dir/db/enabled_accessibility_services"
  printf '%s' "1" >"$dir/db/accessibility_enabled"
  # First line is consumed by check_permissions()'s read-only dumpsys probe.
  printf '%s\n' "com.nothing.launcher" "com.hdfcbank.payzapp" "com.nothing.launcher" >"$dir/db/fg_sequence"
  printf '%s' "0" >"$dir/db/fg_index"
  printf '%s' "0" >"$dir/db/silent_put_fail"

  cat >"$dir/bin/pm" <<'EOF'
#!/usr/bin/env bash
if [[ "${1:-}" == "list" && "${2:-}" == "packages" ]]; then
  cat <<PKGS
package:com.hdfcbank.payzapp
package:io.github.sds100.keymapper
package:com.google.android.inputmethod.latin
package:com.akshaykadam.pixelboard
PKGS
  exit 0
fi
exit 1
EOF

  cat >"$dir/bin/settings" <<EOF
#!/usr/bin/env bash
DB="$dir/db"
action="\${1:-}"
ns="\${2:-}"
key="\${3:-}"
val="\${4:-}"
[[ "\$ns" == "secure" ]] || exit 1
case "\$action" in
  get)
    if [[ -f "\$DB/\$key" ]]; then
      cat "\$DB/\$key"
    else
      echo "null"
    fi
    ;;
  put)
    if [[ "\$(cat "\$DB/silent_put_fail")" == "1" ]]; then
      # Simulate a write that exits 0 but doesn't persist
      exit 0
    fi
    printf '%s' "\$val" >"\$DB/\$key"
    ;;
  delete)
    rm -f "\$DB/\$key"
    ;;
  *) exit 1 ;;
esac
EOF

  cat >"$dir/bin/am" <<EOF
#!/usr/bin/env bash
if [[ "\$#" -eq 0 ]]; then
  echo "Activity manager (activity) commands:"
  exit 0
fi
echo "\$*" >>"$dir/db/am_calls.log"
echo "Starting: Intent { \$* }"
exit 0
EOF

  cat >"$dir/bin/monkey" <<EOF
#!/usr/bin/env bash
echo "\$*" >>"$dir/db/monkey_calls.log"
echo "Events injected: 1"
exit 0
EOF

  cat >"$dir/bin/dumpsys" <<EOF
#!/usr/bin/env bash
DB="$dir/db"
if [[ "\${1:-}" == "activity" && "\${2:-}" == "activities" ]]; then
  idx="\$(cat "\$DB/fg_index")"
  total="\$(wc -l <"\$DB/fg_sequence")"
  line_num=\$((idx + 1))
  if [[ "\$line_num" -gt "\$total" ]]; then
    line_num="\$total"
  else
    printf '%s' "\$line_num" >"\$DB/fg_index"
  fi
  pkg="\$(sed -n "\${line_num}p" "\$DB/fg_sequence")"
  echo "  topResumedActivity=ActivityRecord{1234 u0 \${pkg}/.MainActivity t10}"
  exit 0
fi
exit 1
EOF

  cat >"$dir/bin/ime" <<'EOF'
#!/usr/bin/env bash
echo "com.google.android.inputmethod.latin/com.android.inputmethod.latin.LatinIME"
echo "com.akshaykadam.pixelboard/com.android.inputmethod.latin.LatinIME"
exit 0
EOF

  chmod +x "$dir/bin/"*
}

# 1. Syntax check
if bash -n "$BANKING"; then
  pass "bash -n syntax check"
else
  fail "bash -n syntax check" "syntax errors found"
fi

# 2. Restricted Termux simulation (matches Nothing Phone 3a audit)
RDIR="$TMP_ROOT/restricted"
setup_mock_restricted "$RDIR"
out="$(PATH="$RDIR/bin:/usr/bin:/bin" BANKING_HOME="$RDIR/home" "$BANKING" doctor 2>&1)"
assert_contains "restricted doctor reports pm blocked" "$out" "pm list packages       : BLOCKED"
assert_contains "restricted doctor reports settings blocked" "$out" "settings get secure    : BLOCKED"
assert_contains "restricted doctor reports Binder 2147483646" "$out" "2147483646"
assert_contains "restricted doctor reports dumpsys blocked" "$out" "dumpsys foreground     : BLOCKED"

out="$(PATH="$RDIR/bin:/usr/bin:/bin" BANKING_HOME="$RDIR/home" BANKING_NON_INTERACTIVE=1 "$BANKING" 2>&1)"
assert_contains "restricted start prints manual fallback" "$out" "Manual Fallback Required"
assert_contains "restricted start says no automated changes" "$out" "No automated setting changes required restoration."
assert_contains "restricted start creates state.json" "$(cat "$RDIR/home/state.json")" '"changed_ime": false'

out="$(PATH="$RDIR/bin:/usr/bin:/bin" BANKING_HOME="$RDIR/home" "$BANKING" status 2>&1)"
assert_contains "restricted status reports unavailable" "$out" "Unavailable"

out="$(PATH="$RDIR/bin:/usr/bin:/bin" BANKING_HOME="$RDIR/home" "$BANKING" logs 2>&1)"
assert_contains "logs displays activity" "$out" "Starting banking mode session"

# 3. Full privileged workflow simulation (preserves other Accessibility Services!)
PDIR="$TMP_ROOT/priv"
setup_mock_privileged "$PDIR"
out="$(PATH="$PDIR/bin:/usr/bin:/bin" BANKING_HOME="$PDIR/home" BANKING_ASSUME_WRITE_SECURE=1 "$BANKING" doctor 2>&1)"
assert_contains "priv doctor detects PayZapp" "$out" "com.hdfcbank.payzapp"
assert_contains "priv doctor detects Key Mapper" "$out" "io.github.sds100.keymapper (installed)"
assert_contains "priv doctor detects Gboard" "$out" "com.google.android.inputmethod.latin (installed)"
assert_contains "priv doctor detects PixelBoard" "$out" "com.akshaykadam.pixelboard"

# Reset mock foreground sequence after doctor's read-only dumpsys probe
printf '%s' "0" >"$PDIR/db/fg_index"
out="$(PATH="$PDIR/bin:/usr/bin:/bin" BANKING_HOME="$PDIR/home" BANKING_ASSUME_WRITE_SECURE=1 BANKING_POLL_INTERVAL=1 BANKING_LAUNCH_GRACE=2 "$BANKING" 2>&1)"
assert_contains "priv workflow switches keyboard" "$out" "Default keyboard switched to Gboard (verified)."
assert_contains "priv workflow disables Key Mapper" "$out" "Key Mapper Accessibility Service disabled (verified)."
assert_contains "priv workflow launches PayZapp" "$out" "Launched com.hdfcbank.payzapp"
assert_contains "priv workflow detects foreground" "$out" "Detected com.hdfcbank.payzapp in foreground."
assert_contains "priv workflow detects exit" "$out" "Exited com.hdfcbank.payzapp"
assert_contains "priv workflow restores keyboard" "$out" "Original keyboard restored (verified)."
assert_contains "priv workflow restores accessibility" "$out" "Original Accessibility Services restored (verified)."

assert_eq "restored exact keyboard" \
  "$(cat "$PDIR/db/default_input_method")" \
  "com.akshaykadam.pixelboard/com.android.inputmethod.latin.LatinIME"
assert_eq "restored exact accessibility list" \
  "$(cat "$PDIR/db/enabled_accessibility_services")" \
  "com.example.other/.OtherService:io.github.sds100.keymapper/.MyAccessibilityService"

# 4. Read-back verification catches silent write failures
FDIR="$TMP_ROOT/silentfail"
setup_mock_privileged "$FDIR"
printf '1' >"$FDIR/db/silent_put_fail"
out="$(PATH="$FDIR/bin:/usr/bin:/bin" BANKING_HOME="$FDIR/home" BANKING_ASSUME_WRITE_SECURE=1 BANKING_NON_INTERACTIVE=1 BANKING_POLL_INTERVAL=1 BANKING_LAUNCH_GRACE=2 "$BANKING" 2>&1)"
assert_contains "silent failure caught by read-back" "$out" "Verification mismatch"
assert_contains "silent failure does not mark changed_ime" "$(cat "$FDIR/home/state.json")" '"changed_ime": false'

# 5. Never overwrite original backup when unrestored changes exist
ODIR="$TMP_ROOT/nooverwrite"
setup_mock_privileged "$ODIR"
mkdir -p "$ODIR/home"
cat >"$ODIR/home/backup.json" <<'EOF'
{
  "schema_version": 1,
  "saved_at": "2026-12-30T00:00:00Z",
  "default_input_method_known": true,
  "default_input_method": "com.akshaykadam.pixelboard/com.android.inputmethod.latin.LatinIME",
  "enabled_accessibility_services_known": true,
  "enabled_accessibility_services": "io.github.sds100.keymapper/.MyAccessibilityService",
  "accessibility_enabled_known": true,
  "accessibility_enabled": "1"
}
EOF
cat >"$ODIR/home/state.json" <<'EOF'
{
  "schema_version": 1,
  "phase": "active",
  "session_active": true,
  "changed_ime": true,
  "changed_accessibility": true,
  "changed_accessibility_enabled": false
}
EOF
if out="$(PATH="$ODIR/bin:/usr/bin:/bin" BANKING_HOME="$ODIR/home" BANKING_ASSUME_WRITE_SECURE=1 "$BANKING" 2>&1)"; then
  fail "backup overwrite guard" "expected non-zero exit when unrestored changes exist"
else
  assert_contains "backup overwrite guard blocks start" "$out" "unrestored banking-mode changes"
fi

# Emergency restore clears the unrestored state and restores original values
printf '%s' "com.google.android.inputmethod.latin/com.android.inputmethod.latin.LatinIME" >"$ODIR/db/default_input_method"
printf '%s' "" >"$ODIR/db/enabled_accessibility_services"
out="$(PATH="$ODIR/bin:/usr/bin:/bin" BANKING_HOME="$ODIR/home" BANKING_ASSUME_WRITE_SECURE=1 "$BANKING" restore 2>&1)"
assert_contains "emergency restore succeeds" "$out" "Emergency restore completed."
assert_eq "emergency restore restored keyboard" \
  "$(cat "$ODIR/db/default_input_method")" \
  "com.akshaykadam.pixelboard/com.android.inputmethod.latin.LatinIME"
assert_eq "emergency restore restored accessibility" \
  "$(cat "$ODIR/db/enabled_accessibility_services")" \
  "io.github.sds100.keymapper/.MyAccessibilityService"

# 6. Restore ONLY settings changed by script (keyboard already Gboard)
CDIR="$TMP_ROOT/partial"
setup_mock_privileged "$CDIR"
printf '%s' "com.google.android.inputmethod.latin/com.android.inputmethod.latin.LatinIME" >"$CDIR/db/default_input_method"
out="$(PATH="$CDIR/bin:/usr/bin:/bin" BANKING_HOME="$CDIR/home" BANKING_ASSUME_WRITE_SECURE=1 BANKING_POLL_INTERVAL=1 BANKING_LAUNCH_GRACE=2 "$BANKING" 2>&1)"
assert_contains "partial skips already-Gboard" "$out" "Keyboard is already Gboard"
if [[ "$out" == *"Restoring original keyboard"* ]]; then
  fail "partial does not restore unchanged keyboard" "unexpectedly restored keyboard"
else
  pass "partial does not restore unchanged keyboard"
fi
assert_contains "partial still restores Key Mapper" "$out" "Original Accessibility Services restored (verified)."

# 7. PayZapp crash / never reaches foreground
CRDIR="$TMP_ROOT/crash"
setup_mock_privileged "$CRDIR"
printf '%s\n' "com.nothing.launcher" "com.nothing.launcher" >"$CRDIR/db/fg_sequence"
out="$(PATH="$CRDIR/bin:/usr/bin:/bin" BANKING_HOME="$CRDIR/home" BANKING_ASSUME_WRITE_SECURE=1 BANKING_POLL_INTERVAL=1 BANKING_LAUNCH_GRACE=1 "$BANKING" 2>&1)"
assert_contains "crash/early exit detected" "$out" "did not appear in foreground"
assert_eq "crash/early exit still restores keyboard" \
  "$(cat "$CRDIR/db/default_input_method")" \
  "com.akshaykadam.pixelboard/com.android.inputmethod.latin.LatinIME"

# 8. Concurrent instance lock & stale lock cleanup
LDIR="$TMP_ROOT/lock"
setup_mock_restricted "$LDIR"
mkdir -p "$LDIR/home/lock.dir"
printf '%s\n' "$$" >"$LDIR/home/lock.dir/pid"
if out="$(PATH="$LDIR/bin:/usr/bin:/bin" BANKING_HOME="$LDIR/home" BANKING_NON_INTERACTIVE=1 "$BANKING" 2>&1)"; then
  fail "concurrent lock" "expected second instance to fail while PID $$ holds lock"
else
  assert_contains "concurrent lock blocks second instance" "$out" "already running"
fi

# Stale lock (non-existent PID) is cleaned automatically
printf '%s\n' "999999" >"$LDIR/home/lock.dir/pid"
out="$(PATH="$LDIR/bin:/usr/bin:/bin" BANKING_HOME="$LDIR/home" BANKING_NON_INTERACTIVE=1 "$BANKING" 2>&1)"
assert_contains "stale lock removed automatically" "$out" "Removing stale lock"

# 9. SIGTERM trap triggers restoration
SDIR="$TMP_ROOT/sigterm"
setup_mock_privileged "$SDIR"
printf '%s\n' "com.hdfcbank.payzapp" >"$SDIR/db/fg_sequence"
PATH="$SDIR/bin:/usr/bin:/bin" BANKING_HOME="$SDIR/home" BANKING_ASSUME_WRITE_SECURE=1 BANKING_POLL_INTERVAL=10 BANKING_LAUNCH_GRACE=10 "$BANKING" >"$SDIR/out.log" 2>&1 &
bp=$!
sleep 2
kill -TERM "$bp" 2>/dev/null || true
wait "$bp" || true
assert_contains "SIGTERM trap triggered restore" "$(cat "$SDIR/out.log")" "Caught signal TERM"
assert_eq "SIGTERM restored keyboard" \
  "$(cat "$SDIR/db/default_input_method")" \
  "com.akshaykadam.pixelboard/com.android.inputmethod.latin.LatinIME"
assert_eq "SIGTERM restored accessibility" \
  "$(cat "$SDIR/db/enabled_accessibility_services")" \
  "com.example.other/.OtherService:io.github.sds100.keymapper/.MyAccessibilityService"
if [[ -d "$SDIR/home/lock.dir" ]]; then
  fail "SIGTERM released lock" "lock.dir still exists"
else
  pass "SIGTERM released lock"
fi

printf '\n=== Summary: %d passed, %d failed ===\n' "$PASS" "$FAIL"
[[ "$FAIL" -eq 0 ]]
