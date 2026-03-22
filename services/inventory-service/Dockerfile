# ── Stage 1: Build ─────────────────────────────────────────────
FROM maven:3.9.6-eclipse-temurin-17 AS build
WORKDIR /app
# Copy the entire multi-module source tree
COPY . .

# Build only this specific module and its dependencies (e.g., monitoring module)
RUN mvn clean package -pl inventory-service -am -DskipTests -B

# --- Stage 2: Runtime ----------------------------------------
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN addgroup -S peraxis && adduser -S peraxis -G peraxis
COPY --from=build /app/inventory-service/target/*.jar app.jar
USER peraxis
EXPOSE 8089
HEALTHCHECK --interval=30s --timeout=10s --start-period=90s --retries=3 \
  CMD wget -q -O- http://localhost:8089/actuator/health || exit 1
ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]
