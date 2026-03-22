"""
engines/content_based.py
TF-IDF + cosine similarity content-based filtering.
"""
import json
import logging

import numpy as np
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.metrics.pairwise import cosine_similarity

from database import get_sync_db, get_redis

logger = logging.getLogger(__name__)

CACHE_TTL = 3 * 3600    # 3 hours for similar-product results


class ContentBasedEngine:
    """
    Content-based filtering over the products collection.

    Feature document per product:
        "{name} {description} {brand} {tags...} {category}"

    The TF-IDF matrix is computed lazily and cached in process memory.
    """

    _vectorizer: TfidfVectorizer | None = None
    _tfidf_matrix = None                # (n_products, n_vocab) sparse
    _product_ids: list = []             # row → productId mapping
    _product_meta: list = []            # row → {name, price, category, …}

    @classmethod
    def _ensure_built(cls):
        if cls._tfidf_matrix is not None:
            return
        cls.build_product_features()

    @classmethod
    def build_product_features(cls):
        """Fetch product data from MongoDB and build TF-IDF matrix."""
        logger.info("ContentBasedEngine: building product features…")
        db = get_sync_db()
        products = list(db["products"].find(
            {"status": "ACTIVE"},
            {"_id": 1, "name": 1, "description": 1, "brand": 1,
             "tags": 1, "category": 1, "basePrice": 1},
        ))

        if not products:
            logger.warning("No products found for content-based engine")
            return

        docs, ids, meta = [], [], []
        for p in products:
            pid  = str(p["_id"])
            text = " ".join(filter(None, [
                p.get("name", ""),
                p.get("description", "")[:200] if p.get("description") else "",
                p.get("brand", ""),
                " ".join(p.get("tags", [])),
                p.get("category", ""),
            ]))
            docs.append(text)
            ids.append(pid)
            meta.append({
                "productId": pid,
                "name":      p.get("name"),
                "category":  p.get("category"),
                "basePrice": p.get("basePrice"),
            })

        vectorizer = TfidfVectorizer(max_features=10_000, ngram_range=(1, 2), stop_words="english")
        matrix     = vectorizer.fit_transform(docs)

        cls._vectorizer   = vectorizer
        cls._tfidf_matrix = matrix
        cls._product_ids  = ids
        cls._product_meta = meta
        logger.info("TF-IDF matrix built: %d products × %d features", *matrix.shape)

    @classmethod
    def get_similar_products(cls, product_id: str, limit: int = 10) -> list[dict]:
        redis     = get_redis()
        cache_key = f"rec:similar:{product_id}"

        cached = redis.get(cache_key)
        if cached:
            return json.loads(cached)[:limit]

        cls._ensure_built()
        if cls._tfidf_matrix is None or product_id not in cls._product_ids:
            return []

        idx   = cls._product_ids.index(product_id)
        vec   = cls._tfidf_matrix[idx]                                   # (1, vocab)
        sims  = cosine_similarity(vec, cls._tfidf_matrix).flatten()      # (n_products,)
        sims[idx] = -1                                                    # exclude self

        top_n = int(np.argsort(sims)[::-1][:50])                        # top-50 to cache
        results = [
            {
                **cls._product_meta[i],
                "similarityScore": float(sims[i]),
                "reason": "Similar product",
            }
            for i in np.argsort(sims)[::-1][:50]
        ]

        redis.setex(cache_key, CACHE_TTL, json.dumps(results))
        return results[:limit]

    @classmethod
    def get_frequently_bought_together(cls, product_id: str, limit: int = 10) -> list[dict]:
        """
        Products that frequently appear in the same order as product_id.
        Queries order_items in MongoDB for co-purchase analysis.
        """
        db = get_sync_db()

        # Find orders containing this product
        orders_with_product = [
            str(row["orderId"])
            for row in db["order_items"].find({"productId": product_id}, {"orderId": 1, "_id": 0})
        ]
        if not orders_with_product:
            return []

        # Count co-occurring products
        pipeline = [
            {"$match": {"orderId": {"$in": orders_with_product}, "productId": {"$ne": product_id}}},
            {"$group": {"_id": "$productId", "count": {"$sum": 1}}},
            {"$sort": {"count": -1}},
            {"$limit": limit},
        ]
        results = list(db["order_items"].aggregate(pipeline))
        return [
            {"productId": r["_id"], "coOccurrences": r["count"], "reason": "Frequently bought together"}
            for r in results
        ]
