# Event-Driven Order Management — CQRS & Event Sourcing

Academic project for the **Systèmes Distribués et DevOps** module at ENSET Mohammedia
(Université Hassan II de Casablanca), supervised by **Pr Mohamed YOUSSFI**.

The project implements an event-driven distributed order-management system using
Spring Cloud microservices, Axon Framework / Axon Server, CQRS, Event Sourcing,
Apache Kafka (including Kafka Streams analytics), MySQL read models, a React
frontend and Keycloak OAuth2/OIDC security.

> This README is the only documentation file versioned in the repository. The
> complete academic material (analysis, architecture notes, UML sources, report,
> screenshots) is generated locally under the Git-ignored `submission/` folder.

## Status

Project initialization. The architecture, services and delivery sections are
completed as each examination question is implemented.

## Technology baseline

| Area | Choice |
|---|---|
| Language | Java 21 |
| Backend | Spring Boot 3.4.13, Spring Cloud 2024.0.3 |
| Event sourcing | Axon Framework 4.13.2 (LTS) + Axon Server 2026.1.8 |
| Messaging | Apache Kafka 3.9.2 (KRaft) |
| Databases | MySQL 8.4 |
| Frontend | React + TypeScript + Vite |
| Security | Keycloak 26.8 with OAuth2 / OIDC |
| Packaging | Maven multi-module + Docker Compose |

## Build prerequisites

- JDK 21 (the build and runtime require Java 21)
- Maven 3.9+
- Node.js 22+ and npm 11+
- Docker Desktop / Docker Engine with Compose v2

Verify the Java version used by Maven:

```bash
java -version
mvn -version
```

Maven must report a Java 21 runtime.
