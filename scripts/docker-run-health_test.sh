#!/usr/bin/env bash
set -Eeuo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SCRIPT="${ROOT_DIR}/scripts/docker-run-health.sh"
TMP_DIR="$(mktemp -d)"
trap 'rm -rf "${TMP_DIR}"' EXIT

fail() { printf 'FAIL: %s\n' "$*" >&2; exit 1; }
assert_contains() {
  local file=$1 expected=$2
  grep -Fq -- "${expected}" "${file}" || fail "${file} does not contain: ${expected}"
}

make_mocks() {
  local bin_dir=$1
  mkdir -p "${bin_dir}"
  cat >"${bin_dir}/docker" <<'MOCK'
#!/usr/bin/env bash
set -u
printf 'docker %s\n' "$*" >>"${MOCK_LOG}"
if [[ "${1:-}" == compose && "${2:-}" == version ]]; then exit 0; fi
if [[ "${1:-}" == compose && "${2:-}" == up ]]; then exit 0; fi
if [[ "${1:-}" == compose && "${2:-}" == ps ]]; then
  if [[ "$*" == *'--status running --services api'* ]]; then
    [[ "${MOCK_API_RUNNING:-true}" == true ]] && printf 'api\n'
  else
    printf 'NAME STATUS\napi running\ndb running\n'
  fi
  exit 0
fi
if [[ "${1:-}" == compose && "${2:-}" == logs ]]; then exit 0; fi
exit 1
MOCK
  cat >"${bin_dir}/curl" <<'MOCK'
#!/usr/bin/env bash
set -u
count=0
[[ -f "${MOCK_CURL_COUNT}" ]] && count=$(<"${MOCK_CURL_COUNT}")
count=$((count + 1))
printf '%s' "${count}" >"${MOCK_CURL_COUNT}"
printf 'curl %s\n' "$*" >>"${MOCK_LOG}"
((count >= ${MOCK_CURL_SUCCEED_AT:-1}))
MOCK
  cat >"${bin_dir}/sleep" <<'MOCK'
#!/usr/bin/env bash
printf 'sleep %s\n' "$*" >>"${MOCK_LOG}"
MOCK
  chmod +x "${bin_dir}/docker" "${bin_dir}/curl" "${bin_dir}/sleep"
}

run_success_test() {
  local case_dir="${TMP_DIR}/success" bin_dir="${TMP_DIR}/success/bin"
  mkdir -p "${case_dir}"
  make_mocks "${bin_dir}"
  MOCK_LOG="${case_dir}/calls.log" MOCK_CURL_COUNT="${case_dir}/curl-count" \
  MOCK_CURL_SUCCEED_AT=2 PATH="${bin_dir}:${PATH}" HOST_PORT=18081 \
  HEALTH_RETRIES=4 HEALTH_INTERVAL_SECONDS=0 \
    "${SCRIPT}" >"${case_dir}/stdout" 2>"${case_dir}/stderr"
  assert_contains "${case_dir}/calls.log" 'docker compose up -d --build db api'
  assert_contains "${case_dir}/calls.log" 'curl --fail --silent --show-error --max-time 5 http://localhost:18081/health'
  assert_contains "${case_dir}/calls.log" 'docker compose ps'
  assert_contains "${case_dir}/stdout" 'Health check passed: http://localhost:18081/health'
}

run_failure_test() {
  local case_dir="${TMP_DIR}/failure" bin_dir="${TMP_DIR}/failure/bin"
  mkdir -p "${case_dir}"
  make_mocks "${bin_dir}"
  if MOCK_LOG="${case_dir}/calls.log" MOCK_CURL_COUNT="${case_dir}/curl-count" \
    MOCK_CURL_SUCCEED_AT=99 MOCK_API_RUNNING=true PATH="${bin_dir}:${PATH}" \
    HEALTH_RETRIES=2 HEALTH_INTERVAL_SECONDS=0 \
    "${SCRIPT}" >"${case_dir}/stdout" 2>"${case_dir}/stderr"; then
    fail 'health failure must return non-zero'
  fi
  assert_contains "${case_dir}/calls.log" 'docker compose logs api db'
  assert_contains "${case_dir}/stderr" 'Health check failed after 2 attempts'
}

run_invalid_timeout_test() {
  local case_dir="${TMP_DIR}/invalid-timeout" bin_dir="${TMP_DIR}/invalid-timeout/bin"
  mkdir -p "${case_dir}"
  make_mocks "${bin_dir}"
  if MOCK_LOG="${case_dir}/calls.log" MOCK_CURL_COUNT="${case_dir}/curl-count" \
    PATH="${bin_dir}:${PATH}" HEALTH_REQUEST_TIMEOUT_SECONDS=0 \
    "${SCRIPT}" >"${case_dir}/stdout" 2>"${case_dir}/stderr"; then
    fail 'zero request timeout must return non-zero'
  fi
  assert_contains "${case_dir}/stderr" 'HEALTH_REQUEST_TIMEOUT_SECONDS must be a positive number: 0'
}

run_success_test
run_failure_test
run_invalid_timeout_test
printf 'PASS: spring docker-run-health tests\n'
