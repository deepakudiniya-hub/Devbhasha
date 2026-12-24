#!/usr/bin/env bash
# Static verification for the devbhasha package. Runs everything that does not need Java.
# The Firestore emulator suites are printed at the end — run them on a machine with Java 21.
set -uo pipefail
CALLER_PWD="$PWD"
cd "$(dirname "$0")"
fail=0
step() { printf '\n\033[1m== %s\033[0m\n' "$1"; }
check() { if "$@"; then echo "  PASS"; else echo "  FAIL"; fail=1; fi; }

step "Backend syntax (node --check)"
for f in functions/index.js functions/sessions.js functions/deletion.js functions/session-policy.js functions/backend-config.js functions/setAdmin.js functions/probe.cjs functions/scripts/*.cjs functions/scripts/*.js; do
  printf '  %-40s' "$f"
  if node --check "$f" 2>/dev/null; then echo OK; else echo FAIL; fail=1; fi
done

step "Unit tests (session policy)"
(cd functions && node --test session-policy.test.js >/tmp/db_policy.log 2>&1) && echo "  PASS" || { echo "  FAIL"; tail -20 /tmp/db_policy.log; fail=1; }

step "Indexes JSON"
python3 - <<'PY' || fail=1
import json, sys
d = json.load(open('firestore.indexes.json'))
bad = [i for i in d.get('indexes', []) if len(i.get('fields', [])) < 2]
if bad:
    print("  FAIL  single-field entries belong in fieldOverrides, not indexes:", bad, file=sys.stderr)
    sys.exit(1)
fo = d.get('fieldOverrides', [])
if not isinstance(fo, list) or len(fo) == 0:
    print("  FAIL  fieldOverrides must be a non-empty list", file=sys.stderr)
    sys.exit(1)
print(f"  PASS  {len(d['indexes'])} indexes, {len(fo)} fieldOverrides: " + ", ".join(sorted({i['collectionGroup'] for i in d['indexes']})))
PY

step "Rules identical across packages (pass sibling dirs/files as args, or unpack dev-panel* / devsadhak* next to this folder)"
compare_targets=()
missing_rules=0
if [ "$#" -gt 0 ]; then
  for arg in "$@"; do
    resolved="$arg"
    if [ ! -e "$resolved" ] && [ -e "$CALLER_PWD/$arg" ]; then
      resolved="$CALLER_PWD/$arg"
    fi
    if [ -d "$resolved" ]; then
      if [ -f "$resolved/firestore.rules" ]; then
        compare_targets+=("$resolved/firestore.rules")
      else
        echo "  FAIL  missing firestore.rules in $resolved"
        missing_rules=1
        fail=1
      fi
    elif [ -f "$resolved" ]; then
      compare_targets+=("$resolved")
    else
      echo "  FAIL  sibling path not found: $arg"
      missing_rules=1
      fail=1
    fi
  done
else
  for dir in ../dev-panel ../dev-panel_* ../devsadhak ../devsadhak_*; do
    [ -d "$dir" ] || continue
    if [ -f "$dir/firestore.rules" ]; then
      compare_targets+=("$dir/firestore.rules")
    else
      echo "  FAIL  missing firestore.rules in $dir"
      missing_rules=1
      fail=1
    fi
  done
fi

if [ "${#compare_targets[@]}" -gt 0 ]; then
  md5sum firestore.rules "${compare_targets[@]}"
  n=$(md5sum firestore.rules "${compare_targets[@]}" | awk '{print $1}' | sort -u | wc -l)
  [ "$n" = "1" ] && [ "$missing_rules" = "0" ] && echo "  PASS  identical" || { [ "$n" != "1" ] && echo "  FAIL  copies differ"; fail=1; }
elif [ "$missing_rules" = "0" ]; then
  echo "  SKIP  no sibling dev-panel*/devsadhak* dirs found (usage: bash verify.sh ../devsadhak_1 ...)"
fi

step "Not runnable without Java 21 + firebase-tools"
cat <<'EOF'
  cd <this folder> && npm ci && npm run test:rules
  (runs firestore.test.js, security-regression.test.js,
   functions/integration.test.js, functions/deletion.integration.test.js,
   functions/p0-security.integration.test.js)

  Not runnable here at all: Android seeker build, real deploy, device tests.
EOF

printf '\n'
[ "$fail" = "0" ] && echo "ALL LOCAL CHECKS PASSED" || echo "SOME CHECKS FAILED"
exit "$fail"
