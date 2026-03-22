"""
main.py — FastAPI application entry point for the Peraxis AI Recommendation Service.
"""
import os
import logging
from contextlib import asynccontextmanager

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from dotenv import load_dotenv

from database import _MongoDB, get_redis
from middleware.monitoring import MonitoringMiddleware, setup_json_logging, init_sentry
from routers import recommendations, admin

load_dotenv()

# ── Structured JSON logging + Sentry ──────────────────────────────────────────
setup_json_logging("recommendation-service")
init_sentry(
    environment=os.getenv("APP_ENV", "development"),
    service_name="recommendation-service",
)
logger = logging.getLogger(__name__)


# ── Lifespan (startup / shutdown) ─────────────────────────────────────────────
@asynccontextmanager
async def lifespan(app: FastAPI):
    logger.info("Starting Peraxis Recommendation Service")
    # Warm up connections
    try:
        get_redis().ping()
        logger.info("Redis connection: OK")
    except Exception as e:
        logger.warning("Redis connection failed on startup: %s", e)

    # Start background Kafka consumer thread
    from kafka_consumer import start_kafka_consumer
    start_kafka_consumer()

    # Attempt initial model load (non-blocking)
    from engines.collaborative import CollaborativeFilteringEngine
    try:
        CollaborativeFilteringEngine.load_model()
        logger.info("Collaborative model loaded from cache")
    except Exception:
        logger.info("No cached collaborative model found — will train on first request")

    yield  # app is running

    logger.info("Shutting down Recommendation Service")
    _MongoDB.close()


# ── FastAPI app ───────────────────────────────────────────────────────────────
app = FastAPI(
    title="Peraxis Recommendation Service",
    description="AI-powered product recommendations using hybrid collaborative + content-based filtering",
    version="1.0.0",
    lifespan=lifespan,
    docs_url="/docs",
    redoc_url="/redoc",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=os.getenv("CORS_ORIGINS", "*").split(","),
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)
app.add_middleware(MonitoringMiddleware)  # X-Correlation-ID + structured request logs

# ── Routers ───────────────────────────────────────────────────────────────────
app.include_router(recommendations.router, prefix="/recommend",  tags=["Recommendations"])
app.include_router(admin.router,           prefix="/admin",       tags=["Admin"])


# ── Health ────────────────────────────────────────────────────────────────────
@app.get("/health", tags=["Health"])
async def health():
    checks: dict = {
        "status": "UP",
        "service": "recommendation-service",
        "version": "1.0.0",
    }
    try:
        redis = get_redis()
        redis.ping()
        checks["redis"] = "UP"
    except Exception as e:
        checks["redis"] = f"DOWN: {e}"
        checks["status"] = "DEGRADED"

    try:
        db = _MongoDB.async_db()
        await db.command("ping")
        checks["mongodb"] = "UP"
    except Exception as e:
        checks["mongodb"] = f"DOWN: {e}"
        checks["status"] = "DEGRADED"

    return checks


if __name__ == "__main__":
    import uvicorn
    uvicorn.run("main:app", host="0.0.0.0", port=8090, reload=False, workers=1)
