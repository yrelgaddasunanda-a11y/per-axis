"""
kafka_consumer.py — background thread consuming Kafka events for real-time data updates
and incremental model retraining trigger.
"""
import json
import logging
import threading
import time
from datetime import datetime, timezone

from database import get_sync_db, get_kafka_consumer, get_redis

logger = logging.getLogger(__name__)

TOPICS          = ["product.viewed", "add_to_cart", "purchase"]
GROUP_ID        = "recommendation-service"
RETRAIN_THRESHOLD = 0.10    # retrain if interaction count grew by >10%


def _process_event(event: dict, db):
    """Persist event to user_activity and invalidate relevant caches."""
    event_type  = event.get("eventType") or event.get("type")
    user_id     = event.get("userId")
    product_id  = event.get("productId")

    if not (user_id and product_id):
        return

    # Upsert interaction record
    db["user_activity"].update_one(
        {"userId": user_id, "productId": product_id, "eventType": event_type},
        {
            "$inc": {"count": 1},
            "$set": {
                "lastSeenAt": datetime.now(timezone.utc),
                "eventType":  event_type,
                "productId":  product_id,
                "userId":     user_id,
            },
            "$setOnInsert": {"createdAt": datetime.now(timezone.utc)},
        },
        upsert=True,
    )

    # Invalidate user recommendation cache so next request gets fresh results
    try:
        redis = get_redis()
        redis.delete(f"rec:user:{user_id}")
    except Exception:
        pass

    logger.debug("Processed %s event for user=%s product=%s", event_type, user_id, product_id)


def _should_retrain(db) -> bool:
    """Check if the interaction count has grown by >10% since last training."""
    from engines.collaborative import CollaborativeFilteringEngine
    last_n = CollaborativeFilteringEngine._n_interactions_at_train
    if last_n == 0:
        return True   # never trained
    current_n = db["user_activity"].count_documents({})
    growth = (current_n - last_n) / max(last_n, 1)
    logger.info("Interaction growth since last train: %.1f%%", growth * 100)
    return growth >= RETRAIN_THRESHOLD


def _consumer_loop():
    logger.info("Kafka consumer thread started — topics: %s", TOPICS)
    db = get_sync_db()

    while True:
        try:
            consumer = get_kafka_consumer(TOPICS, GROUP_ID)
            for msg in consumer:
                try:
                    event = msg.value if isinstance(msg.value, dict) else json.loads(msg.value)
                    # Normalise topic-name → eventType
                    if "eventType" not in event:
                        event["eventType"] = msg.topic
                    _process_event(event, db)
                except Exception as exc:
                    logger.error("Error processing Kafka message: %s", exc, exc_info=True)

            # After each poll cycle check retraining threshold
            if _should_retrain(db):
                logger.info("Retraining threshold reached — triggering model retrain")
                from engines.collaborative import CollaborativeFilteringEngine
                CollaborativeFilteringEngine.train()

        except Exception as exc:
            logger.error("Kafka consumer error: %s — retrying in 5s", exc)
            time.sleep(5)


def start_kafka_consumer():
    """Launch consumer in a daemon background thread."""
    t = threading.Thread(target=_consumer_loop, daemon=True, name="kafka-consumer")
    t.start()
    logger.info("Kafka consumer thread launched")
