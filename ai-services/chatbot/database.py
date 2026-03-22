"""
database.py — MongoDB and Redis connections for the chatbot service.
"""
import os
import logging
from functools import lru_cache

import redis as redis_lib
from motor.motor_asyncio import AsyncIOMotorClient
from pymongo import MongoClient
from dotenv import load_dotenv

load_dotenv()
logger = logging.getLogger(__name__)

MONGO_URI = os.getenv("MONGODB_URI", "mongodb://localhost:27017")
DB_NAME   = os.getenv("MONGO_DB_NAME", "peraxis")
REDIS_URL = os.getenv("REDIS_URL", "redis://localhost:6379")


class _MongoDB:
    _async_client: AsyncIOMotorClient | None = None

    @classmethod
    def async_db(cls):
        if cls._async_client is None:
            cls._async_client = AsyncIOMotorClient(MONGO_URI)
        return cls._async_client[DB_NAME]

    @classmethod
    def close(cls):
        if cls._async_client:
            cls._async_client.close()


def get_db():
    return _MongoDB.async_db()


@lru_cache(maxsize=1)
def get_redis() -> redis_lib.Redis:
    client = redis_lib.from_url(
        REDIS_URL,
        decode_responses=True,
        socket_connect_timeout=5,
        socket_timeout=5,
    )
    logger.info("Redis connected")
    return client
