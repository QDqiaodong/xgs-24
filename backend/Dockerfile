ARG DOCKER_REGISTRY=docker.io/library

FROM ${DOCKER_REGISTRY}/eclipse-temurin:17 AS builder

WORKDIR /app

COPY pom.xml .

RUN apt-get update && apt-get install -y maven && \
    mvn dependency:go-offline -q \
      -Dmaven.repo.local=/app/.m2/repository

COPY src ./src

RUN mvn package -DskipTests -q -Dmaven.repo.local=/app/.m2/repository

FROM ${DOCKER_REGISTRY}/eclipse-temurin:17

WORKDIR /app

COPY --from=builder /app/target/booth-management-1.0.0.jar app.jar

EXPOSE ${BACKEND_PORT}

ENTRYPOINT ["java", "-jar", "app.jar"]