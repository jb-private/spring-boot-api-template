# Spring Boot Kotlin Domain Template

Spring MVC, Kotlin, JPA, PostgreSQL과 Flyway를 사용하는 domain-first API template이다.

```bash
docker compose up -d db
./gradlew bootRun
```

`./scripts/docker-run-health.sh`는 PostgreSQL과 API를 빌드하고 시작한 뒤 health 상태를 확인한다. 기본 host port는 `8080`이며 `HOST_PORT`, `HEALTH_RETRIES`, `HEALTH_INTERVAL_SECONDS`, `HEALTH_REQUEST_TIMEOUT_SECONDS`로 설정을 변경할 수 있다. 종료하려면 `docker compose down`을 실행한다.

`GET /health`, `GET /ready`, `POST /api/v1/examples`, `GET /api/v1/examples/{id}`를 제공한다. 새 프로젝트에서는 group/package, application name, database credentials, example domain과 extension 설정을 변경한다.
