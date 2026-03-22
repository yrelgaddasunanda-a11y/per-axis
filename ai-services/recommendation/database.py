"""
database.py — MongoDB, Redis, and Kafka connection singletons.
"""
import os
import logging
from functools import lru_cache

import redis as redis_lib
from motor.motor_asyncio import AsyncIOMotorClient   # async motor for FastAPI
from pymongo import MongoClient                       # sync client for background engines
from dotenv import load_dotenv

load_dotenv()
logger = logging.getLogger(__name__)

# ── MongoDB ───────────────────────────────────────────────────────────────────
MONGO_URI = os.getenv("MONGODB_URI", "mongodb://localhost:27017")
DB_NAME   = os.getenv("MONGO_DB_NAME", "peraxis")


class _MongoDB:
    _async_client:  AsyncIOMotorClient | None = None
    _sync_client:   MongoClient        | None = None

    @classmethod
    def async_db(cls):
        if cls._async_client is None:
            cls._async_client = AsyncIOMotorClient(MONGO_URI)
        return cls._async_client[DB_NAME]

    @classmethod
    def sync_db(cls):
        if cls._sync_client is None:
            cls._sync_client = MongoClient(MONGO_URI)
        return cls._sync_client[DB_NAME]

    @classmethod
    def close(cls):
        if cls._async_client:
            cls._async_client.close()
        if cls._sync_client:
            cls._sync_client.close()


def get_async_db():
    return _MongoDB.async_db()


def get_sync_db():
    return _MongoDB.sync_db()


# ── Redis (Upstash) ───────────────────────────────────────────────────────────
REDIS_URL = os.getenv("REDIS_URL", "redis://localhost:6379")


@lru_cache(maxsize=1)
def get_redis() -> redis_lib.Redis:
    """Return a cached Redis connection (thread-safe pool)."""
    client = redis_lib.from_url(
        REDIS_URL,
        decode_responses=True,
        socket_connect_timeout=5,
        socket_timeout=5,
    )
    logger.info("Redis connected")
    return client


# ── Kafka ─────────────────────────────────────────────────────────────────────
KAFKA_BOOTSTRAP_SERVERS = os.getenv("KAFKA_BOOTSTRAP_SERVERS", "localhost:9092")


def get_kafka_consumer(topics: list[str], group_id: str):
    """Create a KafkaConsumer for background thread usage."""
    from kafka import KafkaConsumer
    import json

    return KafkaConsumer(
        *topics,
        bootstrap_servers=KAFKA_BOOTSTRAP_SERVERS.split(","),
        group_id=group_id,
        auto_offset_reset="latest",
        enable_auto_commit=True,
        value_deserializer=lambda m: json.loads(m.decode("utf-8")),
        consumer_timeout_ms=1000,
    )
