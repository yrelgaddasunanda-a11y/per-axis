"""
engines/hybrid.py
Weighted combination of collaborative (60%) + content-based (40%) engines,
with per-context weight adjustments.
"""
import logging

from engines.collaborative import CollaborativeFilteringEngine
from engines.content_based  import ContentBasedEngine
from engines.trending       import TrendingEngine

logger = logging.getLogger(__name__)

# Context → (collaborative_weight, content_weight)
CONTEXT_WEIGHTS: dict[str, tuple[float, float]] = {
    "homepage":     (0.60, 0.40),   # balance personalisation + discovery
    "product_page": (0.30, 0.70),   # emphasise similarity  
    "cart":         (0.50, 0.50),   # blend frequently-bought-together
    "search":       (0.20, 0.80),   # content dominates for relevance
    "default":      (0.60, 0.40),
}


class HybridEngine:
    """
    Merges collaborative and content-based scores with context-sensitive weighting.
    Falls back gracefully when one engine has no data for a user.
    """

    @staticmethod
    def get_recommendations(
        user_id: str,
        context: str = "homepage",
        limit: int = 10,
        seed_product_id: str | None = None,
    ) -> list[dict]:
        collab_w, content_w = CONTEXT_WEIGHTS.get(context, CONTEXT_WEIGHTS["default"])
        logger.info("Hybrid recs for user=%s  context=%s  weights=(%.2f, %.2f)",
                    user_id, context, collab_w, content_w)

        # ── Get collaborative scores ─────────────────────────────────────────
        collab_recs: list[dict] = CollaborativeFilteringEngine.get_user_recommendations(user_id, limit=50)
        collab_map: dict[str, float] = {r["productId"]: r["score"] for r in collab_recs}

        # ── Get content-based scores ──────────────────────────────────────────
        # Use seed_product_id (e.g. currently viewed product) if supplied; otherwise
        # fall back to the top collaborative recommendation as the seed.
        seed = seed_product_id or (collab_recs[0]["productId"] if collab_recs else None)
        content_map: dict[str, float] = {}
        if seed:
            for r in ContentBasedEngine.get_similar_products(seed, limit=50):
                content_map[r["productId"]] = r["similarityScore"]

        # ── Merge ─────────────────────────────────────────────────────────────
        all_product_ids = set(collab_map) | set(content_map)

        if not all_product_ids:
            # Complete cold start → return trending
            logger.info("No data for user %s — returning trending", user_id)
            return TrendingEngine.get_trending(limit=limit)

        def hybrid_score(pid: str) -> float:
            c_score  = collab_map.get(pid, 0.0)
            ct_score = content_map.get(pid, 0.0)
            return collab_w * c_score + content_w * ct_score

        ranked = sorted(
            (
                {
                    "productId": pid,
                    "score":     hybrid_score(pid),
                    "reason":    _derive_reason(pid, collab_map, content_map),
                    "context":   context,
                }
                for pid in all_product_ids
            ),
            key=lambda x: x["score"],
            reverse=True,
        )

        return ranked[:limit]


def _derive_reason(pid: str, collab: dict, content: dict) -> str:
    in_c  = pid in collab
    in_ct = pid in content
    if in_c and in_ct:
        return "Personalised & similar to your interests"
    if in_c:
        return "Based on your history"
    return "Similar to what you viewed"
