#!/usr/bin/env bash
set -euo pipefail

if [ "$#" -ne 3 ]; then
  echo "Usage: $0 <surefire-reports-directory> <tested-api> <suite-step-outcome>" >&2
  exit 2
fi

reports="$1"
tested_api="$2"
suite_outcome="$3"

# finding|test|symptom, as Surefire escapes it|description
# The symptom is needed so that a known test failing for a new reason is not called expected.
expected_failures() {
  cat <<'EXPECTED'
F1|frontDeskCannotBookDatesAlreadyBooked|expected: &lt;409&gt; but was: &lt;201&gt;|The front desk can book dates that are already booked
F1|frontDeskCannotMoveABookingOntoBookedDates|expected: &lt;409&gt; but was: &lt;200&gt;|The front desk can move a booking onto dates that are already booked
F4|historyOfAFrontDeskBookingFollowsTheContract|null found, number expected|The history of a front desk booking has no price, which breaks the contract
EXPECTED
}

total() {
  sed -n "s/.*<testsuite .* $1=\"\([0-9]*\)\".*/\1/p" "$reports"/TEST-*.xml |
    awk '{ sum += $1 } END { print sum + 0 }'
}

# Prints one line for each expected failure (expected or changed) and each other failure (other).
classify() {
  expected_failures | awk -F'|' '
    NR == FNR { finding[$2] = $1; symptom[$2] = $3; text[$2] = $4; order[++count] = $2; next }
    /^ *<testcase / {
      name = $0; sub(/.* name="/, "", name); sub(/".*/, "", name)
      class = $0; sub(/.* classname="/, "", class); sub(/".*/, "", class); sub(/.*\./, "", class)
    }
    /^ *<(failure|error)[ >]/ {
      if (class == "KnownFindingsTest" && name in symptom && index($0, symptom[name]))
        seen[name] = 1
      else
        print "other|- `" class "." name "`"
    }
    END {
      for (i = 1; i <= count; i++) {
        name = order[i]
        print (seen[name] ? "expected" : "changed") "|- **" finding[name] "** " text[name] ": `" name "`"
      }
    }' - "$reports"/TEST-*.xml
}

lines() {
  sed -n "s/^$1|//p" <<<"$results"
}

results="$(classify)"
expected="$(lines expected)"
changed="$(lines changed)"
other="$(lines other)"
tests="$(total tests)"
failed="$(($(total failures) + $(total errors)))"

if [ "$tests" -eq 0 ]; then
  other="- No test results were found."
elif [ "$suite_outcome" != "success" ] && [ "$failed" -eq 0 ]; then
  other="- The run failed without reporting a failed test. Read the log of the \"Run the suite\" step."
fi

if [ -n "$expected" ]; then
  expected+=$'\n\nThese are defects in the API. The run stays red until they are fixed.'
fi

if [ -n "$other" ]; then
  verdict="Failed, with unexpected failures"
elif [ -n "$expected" ]; then
  verdict="Failed, only on known findings"
else
  verdict="Passed"
fi

cat <<SUMMARY
## Kakum Lodge API tests: $verdict

| Tests run | Failed | Skipped |
|---|---|---|
| $tests | $failed | $(total skipped) |

API tested: $tested_api

### Expected failures

${expected:-None.}

### Other failures

${other:-None. Nothing else failed.}

### Documented limits, tested as they are

The front desk can still book more guests than a cabin sleeps (**F2**), and a repeated front desk request creates a second booking (**F3**). See section 13 of \`docs/test-plan.md\`.
SUMMARY

if [ -n "$changed" ]; then
  cat <<CHANGED

### Known findings that did not fail as expected

$changed

Either the API has changed or the test did not get that far. Review section 13 of \`docs/test-plan.md\`.
CHANGED
fi
