#!/usr/bin/env bash
# Runs Gradle and, if it fails, shows the cause on the workflow run page.
set -uo pipefail

log="$(mktemp)"
./gradlew "$@" 2>&1 | tee "$log"
status=${PIPESTATUS[0]}

if [ "$status" -ne 0 ]; then
  cause="$(
    grep -E '^e: | FAILED$' "$log" | head -n 40
    sed -n '/^\* What went wrong:/,/^\* Try:/p' "$log" | grep -v '^\* Try:' | head -n 80
  )"
  # Workflow commands need these characters escaped.
  cause="${cause//'%'/%25}"
  cause="${cause//$'\r'/%0D}"
  cause="${cause//$'\n'/%0A}"
  echo "::error title=gradlew $1 failed::${cause:-See the step log.}"
fi

exit "$status"
