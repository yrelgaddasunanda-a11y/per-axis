# ─── Stage 1: Build ─────────────────────────────────────────
FROM maven:3.9.6-eclipse-temurin-17 AS build
WORKDIR /app

# Copy the entire multi-module source tree
COPY . .

# Build only this specific module and its dependencies (e.g., monitoring module)
RUN mvn clean package -pl api-gateway -am -DskipTests -B

# --- Stage 2: Runtime ----------------------------------------
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN addgroup -S peraxis && adduser -S peraxis -G peraxis
USER peraxis

COPY --from=build /app/api-gateway/target/*.jar api-gateway.jar

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
  CMD wget --no-verbose --tries=1 --spider http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-XX:+UseG1GC", \
  "-Dreactor.netty.http.server.accessLogEnabled=true", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "api-gateway.jar"]
