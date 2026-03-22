"""
middleware/monitoring.py — Shared monitoring middleware for Per-axis FastAPI services.
Provides:
  1. Structured JSON request/response logging (with X-Correlation-ID)
  2. Sentry error capture with request context
  3. User activity tracking helper
  4. /metrics endpoint data (via prometheus_client if available)

Usage in main.py:
    from middleware.monitoring import MonitoringMiddleware, init_sentry
    init_sentry()
    app.add_middleware(MonitoringMiddleware)
"""

import json
import logging
import time
import uuid
from typing import Callable, Optional

import sentry_sdk
from sentry_sdk.integrations.fastapi import FastApiIntegration
from sentry_sdk.integrations.starlette import StarletteIntegration
from starlette.middleware.base import BaseHTTPMiddleware
from starlette.requests import Request
from starlette.responses import Response

# ── Structured JSON logger ────────────────────────────────────────────────────

class JsonFormatter(logging.Formatter):
    """Formats log records as single-line JSON objects."""
    SERVICE_NAME = "ai-service"  # overridden by init_sentry()

    def format(self, record: logging.LogRecord) -> str:
        log_record = {
            "timestamp":     self.formatTime(record, self.datefmt),
            "level":         record.levelname,
            "service":       self.SERVICE_NAME,
            "logger":        record.name,
            "message":       record.getMessage(),
            "correlationId": getattr(record, "correlationId", "-"),
            "userId":        getattr(record, "userId", "anonymous"),
        }
        if record.exc_info:
            log_record["exception"] = self.formatException(record.exc_info)
        return json.dumps(log_record)


def setup_json_logging(service_name: str) -> None:
    """Call once at startup to switch all handlers to JSON output."""
    JsonFormatter.SERVICE_NAME = service_name
    formatter = JsonFormatter()
    for handler in logging.root.handlers:
        handler.setFormatter(formatter)
    # Add a console handler if none exist
    if not logging.root.handlers:
        ch = logging.StreamHandler()
        ch.setFormatter(formatter)
        logging.root.addHandler(ch)
    logging.root.setLevel(logging.INFO)


# ── Sentry init ───────────────────────────────────────────────────────────────

def init_sentry(dsn: Optional[str] = None, environment: str = "development",
                service_name: str = "ai-service") -> None:
    """Initialize Sentry SDK with FastAPI and Starlette integrations."""
    import os
    effective_dsn = dsn or os.getenv("SENTRY_DSN", "")
    if not effective_dsn:
        logging.getLogger(__name__).warning("[SENTRY] DSN not configured — skipping Sentry init")
        return

    sentry_sdk.init(
        dsn=effective_dsn,
        environment=environment,
        release=f"{service_name}@1.0.0",
        traces_sample_rate=0.1,
        integrations=[
            StarletteIntegration(transaction_style="url"),
            FastApiIntegration(transaction_style="url"),
        ],
        before_send=lambda event, hint: _scrub_pii(event),
    )
    logging.getLogger(__name__).info(f"[SENTRY] Initialized for service={service_name} env={environment}")


def _scrub_pii(event: dict) -> dict:
    """Remove sensitive fields before sending to Sentry."""
    if "request" in event and "data" in event["request"]:
        data = event["request"]["data"]
        for key in ("password", "token", "secret", "creditCard"):
            if isinstance(data, dict):
                data.pop(key, None)
    return event


# ── Starlette middleware ──────────────────────────────────────────────────────

logger = logging.getLogger("peraxis.monitoring")


class MonitoringMiddleware(BaseHTTPMiddleware):
    """
    Per-request middleware that:
    - Reads or creates X-Correlation-ID
    - Logs structured JSON for every request (method, path, status, duration_ms)
    - Captures unhandled exceptions to Sentry with request context
    - Adds X-Correlation-ID to the response
    """

    SKIP_PATHS = {"/health", "/metrics", "/docs", "/openapi.json", "/redoc"}

    async def dispatch(self, request: Request, call_next: Callable) -> Response:
        # Skip noisy health/metrics endpoints
        if request.url.path in self.SKIP_PATHS:
            return await call_next(request)

        correlation_id = request.headers.get("X-Correlation-ID", str(uuid.uuid4()))
        user_id        = request.headers.get("X-User-ID", "anonymous")
        start_ns       = time.perf_counter_ns()

        # Attach context to Sentry scope
        with sentry_sdk.configure_scope() as scope:
            scope.set_tag("correlationId", correlation_id)
            scope.set_tag("userId",        user_id)
            scope.set_user({"id": user_id})

        status_code = 500
        try:
            response     = await call_next(request)
            status_code  = response.status_code
        except Exception as exc:
            sentry_sdk.capture_exception(exc)
            logger.error(
                "Unhandled exception",
                extra={"correlationId": correlation_id, "userId": user_id},
                exc_info=True,
            )
            raise
        finally:
            duration_ms = (time.perf_counter_ns() - start_ns) / 1_000_000
            log_level   = logging.ERROR if status_code >= 500 else (
                          logging.WARNING if status_code >= 400 else logging.INFO)
            logger.log(log_level, "HTTP request", extra={
                "correlationId": correlation_id,
                "userId":        user_id,
                "method":        request.method,
                "path":          request.url.path,
                "status":        status_code,
                "duration_ms":   round(duration_ms, 2),
            })

        response.headers["X-Correlation-ID"] = correlation_id
        return response
