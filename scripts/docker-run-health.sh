#!/usr/bin/env bash
set -Eeuo pipefail

HOST_PORT="${HOST_PORT:-8080}"
HEALTH_RETRIES="${HEALTH_RETRIES:-60}"
HEALTH_INTERVAL_SECONDS="${HEALTH_INTERVAL_SECONDS:-1}"
HEALTH_REQUEST_TIMEOUT_SECONDS="${HEALTH_REQUEST_TIMEOUT_SECONDS:-5}"
HEALTH_URL="http://localhost:${HOST_PORT}/health"

command -v docker >/dev/null 2>&1 || {
  printf 'Required command not found: docker\n' >&2
  exit 1
}
command -v curl >/dev/null 2>&1 || {
  printf 'Required command not found: curl\n' >&2
  exit 1
}

[[ "${HOST_PORT}" =~ ^[1-9][0-9]*$ ]] || {
  printf 'HOST_PORT must be a positive integer: %s\n' "${HOST_PORT}" >&2
  exit 1
}
[[ "${HEALTH_RETRIES}" =~ ^[1-9][0-9]*$ ]] || {
  printf 'HEALTH_RETRIES must be a positive integer: %s\n' "${HEALTH_RETRIES}" >&2
  exit 1
}
[[ "${HEALTH_INTERVAL_SECONDS}" =~ ^([0-9]+([.][0-9]*)?|[.][0-9]+)$ ]] || {
  printf 'HEALTH_INTERVAL_SECONDS must be a non-negative number: %s\n' "${HEALTH_INTERVAL_SECONDS}" >&2
  exit 1
}
[[ "${HEALTH_REQUEST_TIMEOUT_SECONDS}" =~ ^([0-9]+([.][0-9]*)?|[.][0-9]+)$ && "${HEALTH_REQUEST_TIMEOUT_SECONDS}" =~ [1-9] ]] || {
  printf 'HEALTH_REQUEST_TIMEOUT_SECONDS must be a positive number: %s\n' "${HEALTH_REQUEST_TIMEOUT_SECONDS}" >&2
  exit 1
}

docker compose version >/dev/null

printf 'Building and starting db and api containers...\n'
docker compose up -d --build db api

for ((attempt = 1; attempt <= HEALTH_RETRIES; attempt++)); do
  if curl --fail --silent --show-error --max-time "${HEALTH_REQUEST_TIMEOUT_SECONDS}" "${HEALTH_URL}" >/dev/null; then
    printf 'Health check passed: %s\n' "${HEALTH_URL}"
    docker compose ps
    exit 0
  fi

  if ! docker compose ps --status running --services api | grep -Fxq api; then
    printf 'API container stopped before health check passed.\n' >&2
    break
  fi

  if ((attempt < HEALTH_RETRIES)); then
    sleep "${HEALTH_INTERVAL_SECONDS}"
  fi
done

printf 'Health check failed after %s attempts: %s\n' "${HEALTH_RETRIES}" "${HEALTH_URL}" >&2
docker compose logs api db >&2 || true
exit 1
