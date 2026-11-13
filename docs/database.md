# Database

Application use case가 transaction 경계를 소유한다. JPA adapter는 domain port를 구현하며 schema는 `ddl-auto=validate`와 Flyway migration으로 관리한다.
