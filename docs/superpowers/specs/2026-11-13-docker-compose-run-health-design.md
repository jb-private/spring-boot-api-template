# Spring Boot Docker Build, Run, Health Design

## 목적

`spring-boot-template`에서 단일 Bash 명령으로 PostgreSQL과 API image를 준비하고 실행한 뒤 `GET /health`를 확인한다.

## 실행 인터페이스

```bash
./scripts/docker-run-health.sh
```

스크립트는 기존 `compose.yaml`을 사용해 `db`와 `api`를 `--build`로 백그라운드 실행한다. PostgreSQL의 기존 healthcheck와 `depends_on` 조건으로 API 시작 순서를 보장하고, API의 `/health`를 제한 횟수만큼 재시도한다.

## 설정

| 환경변수 | 기본값 | 설명 |
|---|---:|---|
| `HOST_PORT` | `8080` | 호스트에 공개할 API port |
| `HEALTH_RETRIES` | `60` | health 요청 최대 횟수 |
| `HEALTH_INTERVAL_SECONDS` | `1` | health 요청 사이 대기 시간 |

`compose.yaml`의 API port mapping은 `${HOST_PORT:-8080}:8080`으로 변경한다. Database 연결 정보는 기존 compose 환경변수를 그대로 사용한다.

## 동작과 오류 처리

1. `docker`, `curl`과 입력값을 검증한다.
2. `docker compose up -d --build db api`를 실행한다.
3. `http://localhost:${HOST_PORT}/health`를 재시도한다.
4. 성공 시 health URL과 `docker compose ps`를 출력하고 `0`으로 종료한다.
5. API가 조기에 종료되거나 재시도가 끝나면 `docker compose logs api db`를 출력하고 `1`로 종료한다.

`set -Eeuo pipefail`을 사용한다. 실패한 서비스는 진단을 위해 남기며 volume이나 다른 Docker 리소스를 삭제하지 않는다.

## 테스트와 문서

- mock `docker`와 `curl`을 사용하는 Bash 계약 테스트를 추가한다.
- `bash -n`과 설치된 경우 `shellcheck`를 실행한다.
- README에 기본 실행법, 환경변수, 종료 명령 `docker compose down`을 기록한다.
- 실제 Docker compose build/run 후 `/health`의 `{"status":"UP"}` 응답을 확인한다.
- 기존 Gradle 테스트를 실행해 회귀 여부를 확인한다.
