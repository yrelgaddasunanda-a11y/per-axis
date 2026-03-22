# ─── Stage 1: Build ─────────────────────────────────────────
FROM maven:3.9.6-eclipse-temurin-17 AS build
WORKDIR /app

# Copy the entire multi-module source tree
COPY . .

# Build only this specific module and its dependencies (e.g., monitoring module)
RUN mvn clean package -pl auth-service -am -DskipTests -B

# --- Stage 2: Runtime ----------------------------------------
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Non-root user for security
RUN addgroup -S peraxis && adduser -S peraxis -G peraxis
USER peraxis

# Copy artifact from build stage
COPY --from=build /app/auth-service/target/*.jar auth-service.jar

EXPOSE 8081

# Health check via Spring Boot Actuator
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
  CMD wget --no-verbose --tries=1 --spider http://localhost:8081/actuator/health || exit 1

# Optimized JVM flags for containers
ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-XX:+UseG1GC", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "auth-service.jar"]
