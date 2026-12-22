#!/usr/bin/env bash
# Static verification for the devbhasha package. Runs everything that does not need Java.
# The Firestore emulator suites are printed at the end — run them on a machine with Java 21.
set -uo pipefail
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
print(f"  PASS  {len(d['indexes'])} indexes: " + ", ".join(sorted({i['collectionGroup'] for i in d['indexes']})))
PY

step "Rules identical across packages (needs the sibling zips unpacked next to this one)"
if [ -f ../dev-panel/firestore.rules ] || [ -f ../devsadhak/firestore.rules ]; then
  md5sum firestore.rules ../dev-panel/firestore.rules ../devsadhak/firestore.rules 2>/dev/null
  n=$(md5sum firestore.rules ../dev-panel/firestore.rules ../devsadhak/firestore.rules 2>/dev/null | awk '{print $1}' | sort -u | wc -l)
  [ "$n" = "1" ] && echo "  PASS  identical" || { echo "  FAIL  copies differ"; fail=1; }
else
  echo "  SKIP  unpack dev-panel / devsadhak next to this folder to compare"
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
