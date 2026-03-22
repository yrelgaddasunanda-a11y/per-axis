"""
main.py — FastAPI entry point for the Peraxis AI Chatbot Service (Axi).
"""
import os
import logging
from contextlib import asynccontextmanager

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from dotenv import load_dotenv

from database import _MongoDB, get_redis
from middleware.monitoring import MonitoringMiddleware, setup_json_logging, init_sentry
from routers import chat as chat_router
from routers import admin as admin_router

load_dotenv()

# ── Structured JSON logging + Sentry ──────────────────────────────────────────
setup_json_logging("chatbot-service")
init_sentry(
    environment=os.getenv("APP_ENV", "development"),
    service_name="chatbot-service",
)
logger = logging.getLogger(__name__)

# ── Lifespan ──────────────────────────────────────────────────────────────────
@asynccontextmanager
async def lifespan(app: FastAPI):
    logger.info("Starting Peraxis Chatbot Service (Axi)")
    try:
        get_redis().ping()
        logger.info("Redis: OK")
    except Exception as e:
        logger.warning("Redis unavailable on startup: %s", e)
    try:
        db = _MongoDB.async_db()
        await db.command("ping")
        logger.info("MongoDB: OK")
    except Exception as e:
        logger.warning("MongoDB unavailable on startup: %s", e)

    # Ensure index on sessionId for fast lookups
    try:
        await _MongoDB.async_db()["chat_sessions"].create_index("sessionId", unique=True)
        await _MongoDB.async_db()["chat_sessions"].create_index("userId")
        await _MongoDB.async_db()["chat_sessions"].create_index("startedAt")
    except Exception:
        pass

    yield

    logger.info("Shutting down Chatbot Service")
    _MongoDB.close()


# ── App ───────────────────────────────────────────────────────────────────────
app = FastAPI(
    title="Peraxis Chatbot Service — Axi",
    description="Gemini-powered shopping assistant for Per-axis e-commerce",
    version="1.0.0",
    lifespan=lifespan,
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=os.getenv("CORS_ORIGINS", "*").split(","),
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)
app.add_middleware(MonitoringMiddleware)  # X-Correlation-ID + structured request logs

app.include_router(chat_router.router,  prefix="/chat",  tags=["Chat"])
app.include_router(admin_router.router, prefix="/admin", tags=["Admin"])


@app.get("/health", tags=["Health"])
async def health():
    checks: dict = {"status": "UP", "service": "chatbot-service"}
    try:
        get_redis().ping()
        checks["redis"] = "UP"
    except Exception as e:
        checks["redis"] = f"DOWN: {e}"; checks["status"] = "DEGRADED"
    try:
        await _MongoDB.async_db().command("ping")
        checks["mongodb"] = "UP"
    except Exception as e:
        checks["mongodb"] = f"DOWN: {e}"; checks["status"] = "DEGRADED"
    return checks


if __name__ == "__main__":
    import uvicorn
    uvicorn.run("main:app", host="0.0.0.0", port=8091, reload=False)
