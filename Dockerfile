# Stage 1: Build the Spring Boot JAR
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app

COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B -ntp dependency:go-offline

COPY src src
RUN ./mvnw -B -ntp clean package -DskipTests

# Stage 2: Lightweight runtime image
FROM eclipse-temurin:25-jre
WORKDIR /app

RUN addgroup --system appgroup && adduser --system --ingroup appgroup appuser
COPY --from=build /app/target/docmind-backend-*.jar app.jar
RUN chown appuser:appgroup app.jar
USER appuser

EXPOSE 8081

# Respect container memory limits (ideal for AWS t3.micro / small ECS tasks)
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
