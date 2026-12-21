# syntax=docker/dockerfile:1

# ---------- Build ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app

# Dépendances d'abord : mises en cache tant que pom.xml ne change pas
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline

COPY src ./src
RUN mvn -B -ntp package -DskipTests \
    && cp target/vault_backend-*.jar app.jar

# ---------- Runtime ----------
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Utilisateur sans privilèges
RUN addgroup -S vault && adduser -S vault -G vault
COPY --from=build --chown=vault:vault /app/app.jar app.jar
USER vault

EXPOSE 8080
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75"

HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
    CMD wget -qO- http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
