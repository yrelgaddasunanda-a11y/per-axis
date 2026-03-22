# ─── Stage 1: Build ─────────────────────────────────────────
FROM maven:3.9.6-eclipse-temurin-17 AS build
WORKDIR /app

# Copy the entire multi-module source tree
COPY . .

# Build only this specific module and its dependencies (e.g., monitoring module)
RUN mvn clean package -pl product-service -am -DskipTests -B

# --- Stage 2: Runtime ----------------------------------------
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Non-root user
RUN addgroup -S peraxis && adduser -S peraxis -G peraxis
USER peraxis

COPY --from=build /app/product-service/target/*.jar product-service.jar

EXPOSE 8082
# gRPC port
EXPOSE 9092

HEALTHCHECK --interval=30s --timeout=10s --start-period=90s --retries=3 \
  CMD wget --no-verbose --tries=1 --spider http://localhost:8082/actuator/health || exit 1

ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-XX:+UseG1GC", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "product-service.jar"]
