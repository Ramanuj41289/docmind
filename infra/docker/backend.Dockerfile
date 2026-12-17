# DocMind backend image. Built from infra/docker-compose.yml with context ../docmind-backend.

# ---------- Stage 1: build the Spring Boot JAR ----------
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app

# Download dependencies first so this layer is cached until pom.xml changes
COPY pom.xml .
RUN mvn -B -ntp -q dependency:go-offline

# Compile and package; tests already run in CI and in `mvn clean verify`
COPY src ./src
RUN mvn -B -ntp -q clean package -DskipTests

# ---------- Stage 2: small runtime image ----------
FROM eclipse-temurin:25-jre
WORKDIR /app

# Run as a non-root user
RUN addgroup --system appgroup && adduser --system --ingroup appgroup appuser
COPY --from=build --chown=appuser:appgroup /app/target/docmind-backend-*.jar app.jar
USER appuser

EXPOSE 8081

# Size the heap from the container memory limit instead of the host's RAM
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
