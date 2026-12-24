#!/usr/bin/env bash
set -euo pipefail

if [ "$#" -ne 2 ]; then
  echo "Usage: $0 <surefire-reports-directory> <tested-api>" >&2
  exit 2
fi

total() {
  sed -n "s/.*<testsuite .* $1=\"\([0-9]*\)\".*/\1/p" "$reports"/TEST-*.xml |
    awk '{ sum += $1 } END { print sum + 0 }'
}

reports="$1"
tests="$(total tests)"
failed="$(($(total failures) + $(total errors)))"

if [ "$tests" -gt 0 ] && [ "$failed" -eq 0 ]; then
  verdict="✅ Passed"
else
  verdict="❌ Failed"
fi

cat <<SUMMARY
## Kakum Lodge API tests: $verdict

| Tests run | Failed | Skipped |
|---|---|---|
| $tests | $failed | $(total skipped) |

API tested: $2

> [!WARNING]
> **A pass does not mean the front desk cannot double-book a cabin.**
> The front desk endpoints accept overlapping dates, too many guests and repeated requests.
> See "Known findings" in \`docs/test-plan.md\`.
SUMMARY
