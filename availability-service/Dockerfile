# syntax=docker/dockerfile:1.7
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY pom.xml .
COPY src ./src
RUN --mount=type=cache,id=haircutstyle-maven,target=/root/.m2,sharing=locked mvn -B -Dmaven.test.skip=true package

FROM eclipse-temurin:17-jre-jammy AS runtime
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system app \
    && useradd --system --gid app --home-dir /app app \
    && mkdir -p /app/data \
    && chown -R app:app /app
WORKDIR /app
COPY --from=build --chown=app:app /workspace/target/availability-service-*.jar /app/app.jar
ENV SERVER_PORT=8083
EXPOSE 8083 9090
HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 CMD curl --fail --silent "http://127.0.0.1:${SERVER_PORT}/actuator/health" || exit 1
USER app
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
