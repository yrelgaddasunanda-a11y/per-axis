"""
engines/collaborative.py
SVD-based collaborative filtering using TruncatedSVD from scikit-learn.
"""
import os
import json
import pickle
import logging
from datetime import datetime, timezone

import numpy as np
import pandas as pd
from scipy.sparse import csr_matrix
from sklearn.decomposition import TruncatedSVD
from sklearn.preprocessing import normalize

from database import get_sync_db, get_redis

logger = logging.getLogger(__name__)

MODEL_PATH      = os.getenv("MODEL_PATH", "/tmp/collab_model.pkl")
CACHE_TTL       = 6 * 3600       # 6 hours
SVD_COMPONENTS  = int(os.getenv("SVD_COMPONENTS", "50"))
MIN_INTERACTIONS = 5             # minimum interactions to include user in training


class CollaborativeFilteringEngine:
    """
    Collaborative filtering via matrix factorisation (TruncatedSVD).

    Interaction matrix: users × products
    Values: weighted sum of events (view=1, add_to_cart=3, purchase=5)
    """

    _model:     TruncatedSVD | None = None
    _user_vecs: np.ndarray   | None = None   # (n_users, k)
    _item_vecs: np.ndarray   | None = None   # (n_items, k)
    _user_idx:  dict         = {}            # userId → row index
    _item_idx:  dict         = {}            # productId → col index
    _item_ids:  list         = []            # col_index → productId
    _n_interactions_at_train: int = 0

    EVENT_WEIGHTS = {"product.viewed": 1, "add_to_cart": 3, "purchase": 5}

    # ── Training ─────────────────────────────────────────────────────────────
    @classmethod
    def train(cls) -> dict:
        logger.info("CollaborativeFilteringEngine: starting training…")
        db = get_sync_db()
        events = list(db["user_activity"].find(
            {"eventType": {"$in": list(cls.EVENT_WEIGHTS.keys())}},
            {"userId": 1, "productId": 1, "eventType": 1, "_id": 0},
        ))

        if not events:
            logger.warning("No user_activity events found — skipping training")
            return {"status": "skipped", "reason": "no data"}

        df = pd.DataFrame(events)
        df["weight"] = df["eventType"].map(cls.EVENT_WEIGHTS).fillna(1)

        # Aggregate weights per (user, product) pair
        matrix_df = (
            df.groupby(["userId", "productId"])["weight"]
            .sum()
            .reset_index()
        )

        # Filter users with too few interactions
        user_counts = matrix_df.groupby("userId")["productId"].count()
        active_users = user_counts[user_counts >= MIN_INTERACTIONS].index
        matrix_df = matrix_df[matrix_df["userId"].isin(active_users)]

        if matrix_df.empty:
            return {"status": "skipped", "reason": "insufficient interactions"}

        users   = matrix_df["userId"].unique().tolist()
        items   = matrix_df["productId"].unique().tolist()
        u_map   = {u: i for i, u in enumerate(users)}
        i_map   = {p: i for i, p in enumerate(items)}

        rows = matrix_df["userId"].map(u_map).values
        cols = matrix_df["productId"].map(i_map).values
        vals = matrix_df["weight"].values

        sparse = csr_matrix((vals, (rows, cols)), shape=(len(users), len(items)))

        n_components = min(SVD_COMPONENTS, min(sparse.shape) - 1)
        svd = TruncatedSVD(n_components=n_components, random_state=42)
        user_vecs = normalize(svd.fit_transform(sparse), norm="l2")
        item_vecs = normalize(svd.components_.T, norm="l2")

        cls._model             = svd
        cls._user_vecs         = user_vecs
        cls._item_vecs         = item_vecs
        cls._user_idx          = u_map
        cls._item_idx          = i_map
        cls._item_ids          = items
        cls._n_interactions_at_train = len(df)

        # Persist to disk
        with open(MODEL_PATH, "wb") as f:
            pickle.dump({
                "user_vecs": user_vecs, "item_vecs": item_vecs,
                "user_idx":  u_map,     "item_idx":  i_map,
                "item_ids":  items,     "n_interactions": len(df),
                "trained_at": datetime.now(timezone.utc).isoformat(),
            }, f)

        logger.info("Training complete: %d users, %d items, %d components",
                    len(users), len(items), n_components)
        return {"status": "success", "users": len(users), "items": len(items)}

    @classmethod
    def load_model(cls):
        with open(MODEL_PATH, "rb") as f:
            data = pickle.load(f)
        cls._user_vecs         = data["user_vecs"]
        cls._item_vecs         = data["item_vecs"]
        cls._user_idx          = data["user_idx"]
        cls._item_idx          = data["item_idx"]
        cls._item_ids          = data["item_ids"]
        cls._n_interactions_at_train = data.get("n_interactions", 0)
        logger.info("Collaborative model loaded (trained at %s)", data.get("trained_at"))

    # ── Inference ─────────────────────────────────────────────────────────────
    @classmethod
    def get_user_recommendations(cls, user_id: str, limit: int = 10) -> list[dict]:
        redis  = get_redis()
        cache_key = f"rec:user:{user_id}"

        # 1. Cache hit
        cached = redis.get(cache_key)
        if cached:
            return json.loads(cached)[:limit]

        # 2. Model not trained yet → fallback
        if cls._user_vecs is None or user_id not in cls._user_idx:
            logger.info("User %s not in model — returning empty list", user_id)
            return []

        # 3. Compute scores
        u_vec = cls._user_vecs[cls._user_idx[user_id]]          # (k,)
        scores = cls._item_vecs @ u_vec                           # (n_items,)

        # 4. Filter already-purchased products
        db          = get_sync_db()
        purchased   = set(
            e["productId"] for e in db["user_activity"].find(
                {"userId": user_id, "eventType": "purchase"},
                {"productId": 1, "_id": 0},
            )
        )

        ranked = sorted(
            (
                {"productId": pid, "score": float(scores[idx]), "reason": "Based on your history"}
                for pid, idx in cls._item_idx.items()
                if pid not in purchased
            ),
            key=lambda x: x["score"],
            reverse=True,
        )[:50]                                                   # cache top-50

        # 5. Cache
        redis.setex(cache_key, CACHE_TTL, json.dumps(ranked))
        return ranked[:limit]
