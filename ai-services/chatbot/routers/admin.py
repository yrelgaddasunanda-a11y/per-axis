"""
routers/admin.py — admin endpoints for chat logs and statistics.
"""
import logging
from datetime import datetime, timezone

from fastapi import APIRouter, Query

from database import get_db

logger = logging.getLogger(__name__)
router = APIRouter()


@router.get("/chat/logs")
async def get_chat_logs(
    page:      int           = Query(0, ge=0),
    size:      int           = Query(20, ge=1, le=100),
    user_id:   str | None    = Query(None),
    from_date: str | None    = Query(None),
    to_date:   str | None    = Query(None),
    resolved:  bool | None   = Query(None),
):
    """
    Paginated chat_sessions log for admin review and AI improvement.
    Filters: userId, date range (ISO 8601), isResolved.
    """
    db     = get_db()
    match: dict = {}

    if user_id:
        match["userId"] = user_id
    if resolved is not None:
        match["isResolved"] = resolved
    if from_date or to_date:
        dt_filter: dict = {}
        if from_date:
            dt_filter["$gte"] = datetime.fromisoformat(from_date)
        if to_date:
            dt_filter["$lte"] = datetime.fromisoformat(to_date)
        match["startedAt"] = dt_filter

    total   = await db["chat_sessions"].count_documents(match)
    cursor  = (
        db["chat_sessions"]
        .find(match, {"messages": 0})        # exclude full message body for listing
        .sort("startedAt", -1)
        .skip(page * size)
        .limit(size)
    )
    sessions = []
    async for doc in cursor:
        doc["_id"] = str(doc["_id"])
        sessions.append(doc)

    return {
        "content":       sessions,
        "page":          page,
        "size":          size,
        "totalElements": total,
        "totalPages":    (total + size - 1) // size,
    }


@router.get("/chat/stats")
async def get_chat_stats():
    """
    Aggregated statistics:
    - Total sessions and messages
    - Average satisfaction rating
    - Resolution rate
    - Handoff-to-human rate
    """
    db = get_db()

    pipeline = [
        {
            "$group": {
                "_id":             None,
                "totalSessions":   {"$sum": 1},
                "totalMessages":   {"$sum": {"$size": {"$ifNull": ["$messages", []]}}},
                "resolvedCount":   {"$sum": {"$cond": ["$isResolved", 1, 0]}},
                "handoffCount":    {"$sum": {"$cond": ["$handedOffToHuman", 1, 0]}},
                "ratingSum":       {"$sum": {"$ifNull": ["$satisfactionRating", 0]}},
                "ratingCount":     {
                    "$sum": {"$cond": [{"$gt": ["$satisfactionRating", None]}, 1, 0]}
                },
            }
        }
    ]

    result = await db["chat_sessions"].aggregate(pipeline).to_list(1)
    if not result:
        return {"totalSessions": 0, "totalMessages": 0, "resolutionRate": "0%", "avgRating": None}

    r = result[0]
    total         = r["totalSessions"]
    resolution    = round(r["resolvedCount"] / max(total, 1) * 100, 1)
    handoff       = round(r["handoffCount"]  / max(total, 1) * 100, 1)
    avg_rating    = round(r["ratingSum"] / max(r["ratingCount"], 1), 2) if r["ratingCount"] else None

    return {
        "totalSessions":    total,
        "totalMessages":    r["totalMessages"],
        "resolvedCount":    r["resolvedCount"],
        "resolutionRate":   f"{resolution}%",
        "handoffToHumanRate": f"{handoff}%",
        "avgSatisfactionRating": avg_rating,
        "ratedSessionCount": r["ratingCount"],
    }
