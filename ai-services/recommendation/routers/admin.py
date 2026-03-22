"""
routers/admin.py — admin endpoints for model retraining and analytics stats.
"""
import logging
import threading

from fastapi import APIRouter, BackgroundTasks
from database import get_async_db

logger = router = APIRouter()
router = APIRouter()


@router.post("/retrain")
async def trigger_retrain(background_tasks: BackgroundTasks):
    """
    Trigger an asynchronous model retrain.
    Returns immediately; training happens in a background thread.
    """
    def _run():
        from engines.collaborative import CollaborativeFilteringEngine
        from engines.content_based  import ContentBasedEngine
        logger.info("Admin-triggered retrain started")
        result = CollaborativeFilteringEngine.train()
        ContentBasedEngine.build_product_features()
        logger.info("Admin-triggered retrain complete: %s", result)

    background_tasks.add_task(_run)
    return {"status": "retrain_started", "message": "Model retraining queued in background"}


@router.get("/stats")
async def model_stats():
    """
    Return model accuracy metrics, recommendation CTR, and conversion rates
    computed from recommendation_logs in MongoDB.
    """
    db = get_async_db()

    # Total impressions and clicks
    total_impressions = await db["recommendation_logs"].count_documents({"type": "user"})
    total_clicks      = await db["recommendation_logs"].count_documents({"event": "click"})

    ctr = round(total_clicks / max(total_impressions, 1) * 100, 2)

    # CTR by recommendation type
    pipeline = [
        {"$match": {"event": "click"}},
        {"$group": {"_id": "$recommendationType", "clicks": {"$sum": 1}}},
    ]
    ctr_by_type_raw = await db["recommendation_logs"].aggregate(pipeline).to_list(20)
    ctr_by_type = {r["_id"]: r["clicks"] for r in ctr_by_type_raw}

    # Collaborative model status
    from engines.collaborative import CollaborativeFilteringEngine
    model_status = {
        "trained":         CollaborativeFilteringEngine._user_vecs is not None,
        "n_users":         len(CollaborativeFilteringEngine._user_idx),
        "n_items":         len(CollaborativeFilteringEngine._item_ids),
        "n_interactions":  CollaborativeFilteringEngine._n_interactions_at_train,
    }

    return {
        "totalImpressions":    total_impressions,
        "totalClicks":         total_clicks,
        "overallCTR":          f"{ctr}%",
        "clicksByType":        ctr_by_type,
        "collaborativeModel":  model_status,
    }
