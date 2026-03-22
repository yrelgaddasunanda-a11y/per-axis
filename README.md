# Peraxis — Modern E-Commerce Platform

[![CI](https://github.com/yourusername/peraxis/actions/workflows/ci.yml/badge.svg)](https://github.com/yourusername/peraxis/actions/workflows/ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)
[![Docker](https://img.shields.io/badge/Docker-Compose-blue)](https://docs.docker.com/compose/)

**Peraxis** is a full-featured, production-ready e-commerce platform built as a microservices monorepo. It combines a blazing-fast SEO storefront, an authenticated customer app, a powerful admin dashboard, and a suite of intelligent AI services — all deployed on Render with GitHub Actions CI/CD.

---

## 📁 Project Structure

```
peraxis/
├── frontend/
│   ├── storefront/          # Next.js 14 — SEO pages (homepage, product, category)
│   └── app/                 # React + Vite — authenticated app (cart, checkout, orders)
├── admin/                   # React + Vite — admin dashboard
├── services/
│   ├── api-gateway/         # Spring Cloud Gateway  :8080
│   ├── auth-service/        # JWT, OAuth2, email verification  :8081
│   ├── product-service/     # Catalog, cart, wishlist, reviews  :8082
│   ├── order-service/       # Orders, coupons, tracking  :8083
│   ├── payment-service/     # Razorpay integration  :8084
│   ├── notification-service/# Kafka consumer, Resend emails  :8085
│   ├── user-service/        # Profiles, addresses  :8086
│   ├── admin-service/       # Admin APIs, audit logs  :8087
│   ├── search-service/      # Meilisearch integration  :8088
│   ├── inventory-service/   # Stock management  :8089
│   └── monitoring/          # Shared AOP monitoring library
├── ai-services/
│   ├── recommendation/      # Collaborative filtering + SVD  :8090
│   ├── chatbot/             # Gemini-powered shopping assistant  :8091
│   └── smart-search/        # Semantic + keyword hybrid search  :8092
├── docker-compose.yml       # Full local dev stack
├── render.yaml              # Render IaC (all services)
├── .env.example             # All environment variable definitions
└── .github/workflows/       # CI (ci.yml), deploy-backend.yml, deploy-frontend.yml
```

---

## 🛠️ Tech Stack

| Layer | Technology |
|---|---|
| SEO Storefront | Next.js 14, Tailwind CSS, Framer Motion |
| Customer App | React + Vite, Zustand, React Query, Tailwind |
| Backend APIs | Spring Boot 3.x, Spring Cloud Gateway |
| AI Services | Python 3.11, FastAPI, scikit-learn, sentence-transformers |
| Auth | JWT (HS256), OAuth2 Google, Spring Security |
| Databases | PostgreSQL 16 (transactional) · MongoDB 7 (catalog/events) |
| Caching | Redis 7 (Upstash in prod) |
| Search | Meilisearch v1.7 |
| Messaging | Apache Kafka 3.6 + Zookeeper |
| Payments | Razorpay |
| Email | Resend |
| AI LLM | Google Gemini 1.5 Flash |
| Monitoring | Prometheus + Grafana · Sentry · Structured JSON logging |
| CI/CD | GitHub Actions → Docker Hub → Render |

---

## 🚀 Local Development Setup

### Prerequisites

| Tool | Version |
|---|---|
| Docker Desktop | 24+ |
| Node.js | 20 LTS |
| Java (Temurin) | 17+ |
| Python | 3.11+ |
| Maven | 3.9+ |

### Step 1 — Environment variables

```bash
cp .env.example .env
# Fill in your secrets (JWT_SECRET, GEMINI_API_KEY, RAZORPAY, etc.)
```

### Step 2 — Start infrastructure only (quick dev)

```bash
# Start MongoDB, PostgreSQL, Redis, Kafka, Meilisearch
docker-compose up -d mongodb postgres redis zookeeper kafka meilisearch

# Verify all healthy:
docker-compose ps
```

### Step 3a — Full stack via Docker Compose (recommended)

```bash
# Build & start everything (takes ~5 min first time)
docker-compose up -d

# Tail logs for a specific service
docker-compose logs -f auth-service

# Stop everything
docker-compose down
```

### Step 3b — Run individual Spring Boot services from source

```bash
# Install monitoring module first (required!)
cd services
mvn install -pl monitoring -am -q

# Then start any service
cd auth-service && mvn spring-boot:run
cd product-service && mvn spring-boot:run
# ...etc
```

### Step 3c — Run AI services

```bash
cd ai-services/recommendation
pip install -r requirements.txt
uvicorn main:app --reload --port 8090

cd ai-services/chatbot
pip install -r requirements.txt
uvicorn main:app --reload --port 8091

cd ai-services/smart-search
pip install -r requirements.txt
uvicorn main:app --reload --port 8092
```

### Step 4 — Start frontends

```bash
# Storefront (Next.js)
cd frontend/storefront && npm install && npm run dev
# → http://localhost:3000

# Customer App (React + Vite)
cd frontend/app && npm install && npm run dev
# → http://localhost:5173

# Admin Dashboard
cd admin && npm install && npm run dev
# → http://localhost:5174
```

---

## 🌐 Service Port Reference

| Service | Port | Health Check |
|---|---|---|
| **API Gateway** | 8080 | `GET /actuator/health` |
| **Auth Service** | 8081 | `GET /actuator/health` |
| **Product Service** | 8082 | `GET /actuator/health` |
| **Order Service** | 8083 | `GET /actuator/health` |
| **Payment Service** | 8084 | `GET /actuator/health` |
| **Notification Service** | 8085 | `GET /actuator/health` |
| **User Service** | 8086 | `GET /actuator/health` |
| **Admin Service** | 8087 | `GET /actuator/health` |
| **Search Service** | 8088 | `GET /actuator/health` |
| **Inventory Service** | 8089 | `GET /actuator/health` |
| **AI Recommendation** | 8090 | `GET /health` |
| **AI Chatbot (Axi)** | 8091 | `GET /health` |
| **AI Smart Search** | 8092 | `GET /health` |
| Next.js Storefront | 3000 | — |
| Customer App | 5173 | — |
| Admin Dashboard | 5174 | — |
| MongoDB | 27017 | — |
| PostgreSQL | 5432 | — |
| Redis | 6379 | — |
| Zookeeper | 2181 | — |
| Kafka | 9092 | — |
| Meilisearch | 7700 | `GET /health` |

---

## 📖 API Documentation

All Swagger UIs are available locally via the API Gateway or directly on service ports:

| Docs | URL |
|---|---|
| API Gateway routes | http://localhost:8080/swagger-ui.html |
| Auth Service | http://localhost:8081/swagger-ui.html |
| Product Service | http://localhost:8082/swagger-ui.html |
| Order Service | http://localhost:8083/swagger-ui.html |
| Payment Service | http://localhost:8084/swagger-ui.html |
| AI Recommendation | http://localhost:8090/docs |
| AI Chatbot | http://localhost:8091/docs |
| AI Smart Search | http://localhost:8092/docs |

---

## 🔐 Environment Variables Guide

Copy `.env.example` to `.env`. Key variables:

| Variable | Description |
|---|---|
| `DATABASE_URL` | PostgreSQL JDBC URL |
| `MONGODB_URI` | MongoDB Atlas connection string |
| `REDIS_URL` | Redis URL (Upstash format in prod) |
| `JWT_SECRET` | ≥64 character random string |
| `GOOGLE_CLIENT_ID/SECRET` | OAuth2 Google app credentials |
| `RAZORPAY_KEY_ID/SECRET` | Razorpay API keys |
| `CLOUDINARY_*` | Image upload credentials |
| `RESEND_API_KEY` | Email sending API key |
| `GEMINI_API_KEY` | Google AI Studio key |
| `MEILISEARCH_HOST` | Meilisearch URL |
| `KAFKA_BOOTSTRAP_SERVERS` | Kafka broker address |
| `SENTRY_DSN` | Error monitoring DSN |

> ⚠️ **Never commit `.env` to git.** It is in `.gitignore` by default.

---

## 🚢 Deployment (Render)

### Prerequisites
1. Create a [Render](https://render.com) account
2. Push your repo to GitHub
3. Create a Docker Hub account and set `DOCKER_USERNAME` / `DOCKER_PASSWORD` as GitHub Secrets

### GitHub Secrets required

Add these in **GitHub → Settings → Secrets and variables → Actions**:

```
DOCKER_USERNAME          # Docker Hub username
DOCKER_PASSWORD          # Docker Hub password/token
SLACK_WEBHOOK_URL        # Optional: Slack failure alerts
VERCEL_TOKEN             # Vercel deploy token
VERCEL_ORG_ID            # Vercel org ID
VERCEL_PROJECT_ID_STOREFRONT
VERCEL_PROJECT_ID_APP
VERCEL_PROJECT_ID_ADMIN
RENDER_DEPLOY_HOOK_*     # One per backend service (from Render dashboard)
NEXT_PUBLIC_API_URL      # https://api.peraxis.vaddinaveenkumar.dev
NEXT_PUBLIC_RAZORPAY_KEY_ID
VITE_API_URL
```

### Deploy workflows

| Workflow | Trigger | Action |
|---|---|---|
| `ci.yml` | Every PR | Build, lint, test all services |
| `deploy-backend.yml` | Push to `main` (services/**) | Docker build+push → Render hooks → health checks |
| `deploy-frontend.yml` | Push to `main` (frontend/**) | Vercel production deploy |

### Render IaC

```bash
# The render.yaml at the root defines all 13 services.
# To apply: link your repo in Render dashboard and use "sync" mode.
# Or trigger deploys manually via deploy hooks in deploy-backend.yml.
```

---

## 📊 Monitoring

| Tool | Purpose | URL |
|---|---|---|
| Actuator | Health, metrics, loggers | `:PORT/actuator/health` |
| Prometheus | Metrics scrape | `:PORT/actuator/prometheus` |
| Grafana | Dashboard | Import `services/monitoring/src/main/resources/grafana-dashboard.json` |
| Sentry | Error tracking | Set `SENTRY_DSN` env var |

---

## 📄 License

[MIT License](LICENSE) — Vaddi Naveen Kumar
