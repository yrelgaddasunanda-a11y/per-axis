"""
engines/trending.py — trending products based on view + purchase counts in last 7 days.
"""
import json
import logging
from datetime import datetime, timedelta, timezone

from database import get_sync_db, get_redis

logger = logging.getLogger(__name__)

CACHE_TTL = 3600    # 1 hour


class TrendingEngine:

    @staticmethod
    def get_trending(category: str | None = None, limit: int = 10) -> list[dict]:
        redis     = get_redis()
        cache_key = f"rec:trending:{category or 'all'}:{limit}"

        cached = redis.get(cache_key)
        if cached:
            return json.loads(cached)

        db    = get_sync_db()
        since = datetime.now(timezone.utc) - timedelta(days=7)

        match_stage: dict = {"date": {"$gte": since}}
        if category:
            match_stage["category"] = category

        pipeline = [
            {"$match": match_stage},
            {
                "$group": {
                    "_id": "$productId",
                    "viewCount":     {"$sum": "$viewCount"},
                    "purchaseCount": {"$sum": "$purchaseCount"},
                    "trendingScore": {
                        "$sum": {
                            "$add": [
                                "$viewCount",
                                {"$multiply": ["$purchaseCount", 5]},
                            ]
                        }
                    },
                }
            },
            {"$sort": {"trendingScore": -1}},
            {"$limit": limit},
        ]

        results = list(db["product_analytics"].aggregate(pipeline))
        trending = [
            {
                "productId":     str(r["_id"]),
                "viewCount":     r.get("viewCount", 0),
                "purchaseCount": r.get("purchaseCount", 0),
                "trendingScore": r.get("trendingScore", 0),
                "reason":        f"Trending{' in ' + category if category else ''}",
            }
            for r in results
        ]

        if trending:
            redis.setex(cache_key, CACHE_TTL, json.dumps(trending))
        return trending
