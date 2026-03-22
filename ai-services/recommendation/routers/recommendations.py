"""
routers/recommendations.py — all recommendation endpoints.
"""
import logging
from datetime import datetime, timezone

from fastapi import APIRouter, Query, HTTPException
from pydantic import BaseModel

from database import get_async_db
from engines.hybrid        import HybridEngine
from engines.content_based import ContentBasedEngine
from engines.trending      import TrendingEngine

logger  = logging.getLogger(__name__)
router  = APIRouter()


# ── GET /recommend/user/{userId} ──────────────────────────────────────────────
@router.get("/user/{user_id}")
async def user_recommendations(
    user_id:    str,
    limit:      int    = Query(10, ge=1, le=50),
    context:    str    = Query("homepage"),
    product_id: str    = Query(None, description="Currently viewed product (for product_page context)"),
):
    """
    Hybrid personalised recommendations for a user.
    Falls back to trending for cold-start / anonymous users.
    """
    results = HybridEngine.get_recommendations(
        user_id=user_id, context=context, limit=limit, seed_product_id=product_id
    )

    # Log request to MongoDB (async, non-blocking)
    db = get_async_db()
    await db["recommendation_logs"].insert_one({
        "userId":    user_id,
        "context":   context,
        "type":      "user",
        "resultIds": [r["productId"] for r in results],
        "timestamp": datetime.now(timezone.utc),
    })

    return {"userId": user_id, "context": context, "recommendations": results}


# ── GET /recommend/similar/{productId} ────────────────────────────────────────
@router.get("/similar/{product_id}")
async def similar_products(
    product_id: str,
    limit:      int = Query(10, ge=1, le=50),
):
    """TF-IDF cosine-similarity similar products."""
    results = ContentBasedEngine.get_similar_products(product_id, limit=limit)
    return {"productId": product_id, "similar": results}


# ── GET /recommend/trending ───────────────────────────────────────────────────
@router.get("/trending")
async def trending_products(
    category: str | None = Query(None),
    limit:    int        = Query(10, ge=1, le=50),
):
    """Trending products by view + purchase counts in the last 7 days."""
    results = TrendingEngine.get_trending(category=category, limit=limit)
    return {"category": category, "trending": results}


# ── GET /recommend/frequently-bought-together/{productId} ─────────────────────
@router.get("/frequently-bought-together/{product_id}")
async def frequently_bought_together(
    product_id: str,
    limit:      int = Query(10, ge=1, le=30),
):
    """Products that co-occur most often in the same order as product_id."""
    results = ContentBasedEngine.get_frequently_bought_together(product_id, limit=limit)
    return {"productId": product_id, "frequentlyBoughtTogether": results}


# ── POST /recommend/track ─────────────────────────────────────────────────────
class TrackRequest(BaseModel):
    userId:             str
    productId:          str
    recommendationType: str   # "collaborative" | "content" | "hybrid" | "trending"


@router.post("/track")
async def track_click(body: TrackRequest):
    """
    Record a recommendation click.
    Used to compute CTR and train future models.
    """
    db = get_async_db()
    await db["recommendation_logs"].insert_one({
        "userId":             body.userId,
        "productId":          body.productId,
        "recommendationType": body.recommendationType,
        "event":              "click",
        "timestamp":          datetime.now(timezone.utc),
    })
    return {"status": "tracked"}
