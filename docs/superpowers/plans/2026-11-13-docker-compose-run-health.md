# Spring Boot Docker Compose Run Health Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Spring Boot API와 PostgreSQL을 Docker Compose로 build/run하고 `/health`를 확인하는 단일 Bash 명령을 제공한다.

**Architecture:** 기존 `compose.yaml`의 database health dependency를 재사용하고 API host port만 환경변수화한다. Bash 스크립트는 compose 실행과 HTTP polling을 담당하며, mock 기반 계약 테스트가 명령 인자와 성공·실패 경로를 Docker daemon 없이 검증한다.

**Tech Stack:** Bash, Docker Compose, curl, Spring Boot, Gradle

---

### Task 1: 실패하는 Bash 계약 테스트

**Files:**
- Create: `scripts/docker-run-health_test.sh`
- Test: `scripts/docker-run-health_test.sh`

- [ ] **Step 1: mock 계약 테스트 작성**

Create `scripts/docker-run-health_test.sh`:

```bash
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
  assert_contains "${case_dir}/calls.log" 'curl --fail --silent --show-error http://localhost:18081/health'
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

run_success_test
run_failure_test
printf 'PASS: spring docker-run-health tests\n'
```

- [ ] **Step 2: 구현 부재로 실패하는지 확인**

Run:

```bash
chmod +x scripts/docker-run-health_test.sh
bash scripts/docker-run-health_test.sh
```

Expected: non-zero exit와 `scripts/docker-run-health.sh` 부재 오류.

### Task 2: Compose 설정과 실행 스크립트 구현

**Files:**
- Create: `scripts/docker-run-health.sh`
- Modify: `compose.yaml`
- Test: `scripts/docker-run-health_test.sh`

- [ ] **Step 1: API host port 환경변수화**

Change the `api` port line in `compose.yaml`:

```yaml
    ports: ["${HOST_PORT:-8080}:8080"]
```

- [ ] **Step 2: 최소 실행 스크립트 작성**

Create `scripts/docker-run-health.sh`:

```bash
#!/usr/bin/env bash
set -Eeuo pipefail

HOST_PORT="${HOST_PORT:-8080}"
HEALTH_RETRIES="${HEALTH_RETRIES:-60}"
HEALTH_INTERVAL_SECONDS="${HEALTH_INTERVAL_SECONDS:-1}"
HEALTH_URL="http://localhost:${HOST_PORT}/health"

require_command() {
  command -v "$1" >/dev/null 2>&1 || {
    printf 'Required command not found: %s\n' "$1" >&2
    exit 1
  }
}
require_positive_integer() {
  local name=$1 value=$2
  [[ "${value}" =~ ^[1-9][0-9]*$ ]] || {
    printf '%s must be a positive integer: %s\n' "${name}" "${value}" >&2
    exit 1
  }
}

require_command docker
require_command curl
require_positive_integer HOST_PORT "${HOST_PORT}"
require_positive_integer HEALTH_RETRIES "${HEALTH_RETRIES}"
[[ "${HEALTH_INTERVAL_SECONDS}" =~ ^[0-9]+([.][0-9]+)?$ ]] || {
  printf 'HEALTH_INTERVAL_SECONDS must be a non-negative number: %s\n' "${HEALTH_INTERVAL_SECONDS}" >&2
  exit 1
}
docker compose version >/dev/null

printf 'Building and starting Spring Boot API with PostgreSQL\n'
docker compose up -d --build db api

for ((attempt = 1; attempt <= HEALTH_RETRIES; attempt++)); do
  if curl --fail --silent --show-error "${HEALTH_URL}" >/dev/null; then
    printf 'Health check passed: %s\n' "${HEALTH_URL}"
    docker compose ps
    exit 0
  fi
  if ! docker compose ps --status running --services api | grep -Fxq api; then
    printf 'API service stopped before becoming healthy\n' >&2
    break
  fi
  ((attempt < HEALTH_RETRIES)) && sleep "${HEALTH_INTERVAL_SECONDS}"
done

printf 'Health check failed after %s attempts: %s\n' "${HEALTH_RETRIES}" "${HEALTH_URL}" >&2
docker compose logs api db >&2 || true
exit 1
```

- [ ] **Step 3: GREEN 테스트와 정적 분석**

Run:

```bash
chmod +x scripts/docker-run-health.sh scripts/docker-run-health_test.sh
bash -n scripts/docker-run-health.sh scripts/docker-run-health_test.sh
bash scripts/docker-run-health_test.sh
if command -v shellcheck >/dev/null 2>&1; then
  shellcheck scripts/docker-run-health.sh scripts/docker-run-health_test.sh
fi
docker compose config --quiet
```

Expected: `PASS: spring docker-run-health tests`, compose config 유효, exit code `0`.

### Task 3: 문서와 실제 검증

**Files:**
- Modify: `README.md`
- Test: `scripts/docker-run-health.sh`

- [ ] **Step 1: README에 사용법 추가**

Add after the existing local-run code block:

````markdown
Docker image build, PostgreSQL/API 실행, health 확인을 한 번에 수행하려면:

```bash
./scripts/docker-run-health.sh
```

기본 host port는 `8080`이며 `HOST_PORT`, `HEALTH_RETRIES`, `HEALTH_INTERVAL_SECONDS` 환경변수로 재정의할 수 있다. 종료하려면 `docker compose down`을 실행한다.
````

- [ ] **Step 2: 실제 Docker smoke test**

Run:

```bash
HOST_PORT=18081 ./scripts/docker-run-health.sh
curl --fail --silent --show-error http://localhost:18081/health
```

Expected: health 성공, `api`와 `db` running, JSON `{"status":"UP"}`.

- [ ] **Step 3: Gradle 회귀 테스트**

Run:

```bash
./gradlew test
```

Expected: `BUILD SUCCESSFUL`, exit code `0`.
