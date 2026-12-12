#!/usr/bin/env bash
# Run Gradle from the PtcgRandomizer repo root. Retries only on Maven Central 429 / rate limits.
set -euo pipefail

MAX_ATTEMPTS="${GRADLE_MAVEN_RETRY_MAX:-3}"
WAIT_SECONDS="${GRADLE_MAVEN_RETRY_WAIT_SECONDS:-45}"

is_maven_rate_limit_log() {
  local log_file="$1"
  grep -qE 'Received status code 429|Too Many Requests' "$log_file"
}

run_gradle_with_maven_retry() {
  local log_file
  log_file="$(mktemp)"
  trap 'rm -f "$log_file"' RETURN

  local attempt
  for attempt in $(seq 1 "$MAX_ATTEMPTS"); do
    set +e
    bash ./gradlew "$@" --no-daemon --no-configuration-cache 2>&1 | tee "$log_file"
    local exit_code=${PIPESTATUS[0]}
    set -e

    if [ "$exit_code" -eq 0 ]; then
      return 0
    fi

    if is_maven_rate_limit_log "$log_file" && [ "$attempt" -lt "$MAX_ATTEMPTS" ]; then
      echo "Maven rate limit detected in Gradle output - waiting ${WAIT_SECONDS}s before retry" \
        "${attempt}/${MAX_ATTEMPTS}..."
      sleep "$WAIT_SECONDS"
      continue
    fi

    return "$exit_code"
  done
}

run_gradle_with_maven_retry "$@"