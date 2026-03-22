#!/usr/bin/env bash
# =============================================================================
#  health-check.sh — Per-axis Deployment Health Check
#  Pings all service health endpoints, infrastructure connections, and
#  reports any unhealthy services. Useful for post-deployment verification.
#
#  Usage:
#    chmod +x health-check.sh
#    ./health-check.sh           # checks localhost (default)
#    BASE_URL=https://api.peraxis.vaddinaveenkumar.dev ./health-check.sh
# =============================================================================

set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost}"
TIMEOUT="${TIMEOUT:-10}"
PASS=0
FAIL=0

# ── Colors ────────────────────────────────────────────────────
GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
CYAN='\033[0;36m'
BOLD='\033[1m'
RESET='\033[0m'

print_header() {
  echo ""
  echo -e "${CYAN}${BOLD}═══════════════════════════════════════════════════${RESET}"
  echo -e "${CYAN}${BOLD}  Per-axis Health Check — $(date '+%Y-%m-%d %H:%M:%S')  ${RESET}"
  echo -e "${CYAN}${BOLD}═══════════════════════════════════════════════════${RESET}"
  echo ""
}

check_http() {
  local name="$1"
  local url="$2"
  local expected_field="${3:-status}"

  printf "  %-35s" "${name}"
  local response
  response=$(curl -sf --max-time "${TIMEOUT}" "${url}" 2>/dev/null || echo '{"status":"DOWN"}')
  local status
  status=$(echo "${response}" | grep -o '"status":"[^"]*"' | head -1 | cut -d'"' -f4 || echo "DOWN")

  if [[ "${status}" == "UP" ]]; then
    echo -e "${GREEN}✓  UP${RESET}"
    ((PASS++))
  else
    echo -e "${RED}✗  DOWN  (${url})${RESET}"
    ((FAIL++))
  fi
}

check_tcp() {
  local name="$1"
  local host="$2"
  local port="$3"

  printf "  %-35s" "${name}"
  if timeout "${TIMEOUT}" bash -c "echo >/dev/tcp/${host}/${port}" 2>/dev/null; then
    echo -e "${GREEN}✓  REACHABLE${RESET}"
    ((PASS++))
  else
    echo -e "${RED}✗  UNREACHABLE  (${host}:${port})${RESET}"
    ((FAIL++))
  fi
}

# ── Header ────────────────────────────────────────────────────
print_header

# ── Spring Boot Microservices ──────────────────────────────────
echo -e "${BOLD}▸ Spring Boot Microservices${RESET}"
check_http "API Gateway        :8080" "${BASE_URL}:8080/actuator/health"
check_http "Auth Service       :8081" "${BASE_URL}:8081/actuator/health"
check_http "Product Service    :8082" "${BASE_URL}:8082/actuator/health"
check_http "Order Service      :8083" "${BASE_URL}:8083/actuator/health"
check_http "Payment Service    :8084" "${BASE_URL}:8084/actuator/health"
check_http "Notification Svc   :8085" "${BASE_URL}:8085/actuator/health"
check_http "User Service       :8086" "${BASE_URL}:8086/actuator/health"
check_http "Admin Service      :8087" "${BASE_URL}:8087/actuator/health"
check_http "Search Service     :8088" "${BASE_URL}:8088/actuator/health"
check_http "Inventory Service  :8089" "${BASE_URL}:8089/actuator/health"

echo ""

# ── FastAPI AI Services ────────────────────────────────────────
echo -e "${BOLD}▸ FastAPI AI Services${RESET}"
check_http "Recommendation     :8090" "${BASE_URL}:8090/health"
check_http "Chatbot (Axi)      :8091" "${BASE_URL}:8091/health"
check_http "Smart Search       :8092" "${BASE_URL}:8092/health"

echo ""

# ── Infrastructure (TCP port checks) ──────────────────────────
INFRA_HOST="${INFRA_HOST:-localhost}"

echo -e "${BOLD}▸ Infrastructure Services${RESET}"
check_tcp "MongoDB            :27017" "${INFRA_HOST}" 27017
check_tcp "PostgreSQL         :5432"  "${INFRA_HOST}" 5432
check_tcp "Redis              :6379"  "${INFRA_HOST}" 6379
check_tcp "Zookeeper          :2181"  "${INFRA_HOST}" 2181
check_tcp "Kafka              :9092"  "${INFRA_HOST}" 9092
check_http "Meilisearch        :7700" "http://${INFRA_HOST}:7700/health"

echo ""

# ── Kafka Connectivity Test ────────────────────────────────────
echo -e "${BOLD}▸ Kafka Connectivity${RESET}"
KAFKA_HOST="${KAFKA_HOST:-localhost:9092}"

printf "  %-35s" "Kafka broker reachable"
if command -v kcat >/dev/null 2>&1; then
  if kcat -b "${KAFKA_HOST}" -L -t order.created >/dev/null 2>&1; then
    echo -e "${GREEN}✓  REACHABLE${RESET}"
    ((PASS++))
  else
    echo -e "${RED}✗  UNREACHABLE${RESET}"
    ((FAIL++))
  fi
elif command -v kafka-topics.sh >/dev/null 2>&1; then
  if kafka-topics.sh --bootstrap-server "${KAFKA_HOST}" --list >/dev/null 2>&1; then
    echo -e "${GREEN}✓  CONNECTED${RESET}"
    ((PASS++))
  else
    echo -e "${RED}✗  FAILED${RESET}"
    ((FAIL++))
  fi
else
  echo -e "${YELLOW}⚠  kcat/kafka-topics.sh not installed — skipping Kafka check${RESET}"
fi

echo ""

# ── Frontend Apps ─────────────────────────────────────────────
if [[ "${CHECK_FRONTEND:-false}" == "true" ]]; then
  echo -e "${BOLD}▸ Frontend Apps${RESET}"
  check_http "Next.js Storefront :3000" "${BASE_URL}:3000" "title"
  check_http "Customer App       :5173" "${BASE_URL}:5173" "title"
  check_http "Admin Dashboard    :5174" "${BASE_URL}:5174" "title"
  echo ""
fi

# ── Summary ───────────────────────────────────────────────────
TOTAL=$((PASS + FAIL))
echo -e "${CYAN}${BOLD}═══════════════════════════════════════════════════${RESET}"
echo -e "  Total   : ${TOTAL}"
echo -e "  ${GREEN}Healthy : ${PASS}${RESET}"

if [[ ${FAIL} -gt 0 ]]; then
  echo -e "  ${RED}Unhealthy: ${FAIL}${RESET}"
  echo -e "${CYAN}${BOLD}═══════════════════════════════════════════════════${RESET}"
  echo ""
  echo -e "${RED}${BOLD}⚠  Deployment is NOT fully healthy!${RESET}"
  echo ""
  exit 1
else
  echo -e "${CYAN}${BOLD}═══════════════════════════════════════════════════${RESET}"
  echo ""
  echo -e "${GREEN}${BOLD}✓  All services are healthy!${RESET}"
  echo ""
  exit 0
fi
