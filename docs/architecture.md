# Architecture

각 도메인은 domain, application, infrastructure, presentation 경계를 가진다. Domain은 Spring/JPA를 import하지 않으며 repository port를 소유한다.
