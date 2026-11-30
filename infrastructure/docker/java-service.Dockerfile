# syntax=docker/dockerfile:1.7
FROM maven:3.9.9-eclipse-temurin-21 AS build

WORKDIR /workspace

ARG MODULE_PATH
ARG ARTIFACT_ID

COPY pom.xml ./
COPY shared/event-contracts/pom.xml shared/event-contracts/pom.xml
COPY infrastructure/discovery-server/pom.xml infrastructure/discovery-server/pom.xml
COPY infrastructure/config-server/pom.xml infrastructure/config-server/pom.xml
COPY infrastructure/api-gateway/pom.xml infrastructure/api-gateway/pom.xml
COPY services/customer-service/pom.xml services/customer-service/pom.xml
COPY services/inventory-service/pom.xml services/inventory-service/pom.xml
COPY services/order-service/pom.xml services/order-service/pom.xml
COPY services/analytics-service/pom.xml services/analytics-service/pom.xml

COPY shared shared
COPY infrastructure infrastructure
COPY services services

RUN --mount=type=cache,target=/root/.m2,sharing=locked \
    MAVEN_OPTS="-Djava.net.preferIPv4Stack=true" \
    mvn -B -Dmaven.artifact.threads=2 -Dmaven.wagon.http.retryHandler.count=5 -pl "${MODULE_PATH}" -am -DskipTests package && \
    cp "${MODULE_PATH}/target/${ARTIFACT_ID}-1.0.0.jar" /workspace/app.jar

FROM eclipse-temurin:21-jre

ARG SERVER_PORT=8080

RUN apt-get update && \
    apt-get install -y --no-install-recommends curl && \
    rm -rf /var/lib/apt/lists/* && \
    groupadd -r app && useradd -r -g app -m -d /home/app app

WORKDIR /app
COPY --from=build /workspace/app.jar /app/app.jar
RUN chown -R app:app /app

USER app

ENV SERVER_PORT=${SERVER_PORT}
EXPOSE ${SERVER_PORT}

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
