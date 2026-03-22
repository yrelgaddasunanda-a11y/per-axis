"""
session_manager.py — Redis-backed conversation history.
Max 20 messages, TTL 2 hours. Automatically creates a new session if sessionId is None.
"""
import json
import logging
from datetime import datetime, timezone
from uuid import uuid4

from database import get_redis
from models import ChatMessage, ChatSession

logger  = logging.getLogger(__name__)
TTL     = 2 * 3600   # 2 hours
MAX_MSG = 20         # max messages kept in context window


def _key(session_id: str) -> str:
    return f"chat:{session_id}"


def get_or_create_session(session_id: str | None, user_id: str | None = None) -> ChatSession:
    redis = get_redis()

    if session_id:
        raw = redis.get(_key(session_id))
        if raw:
            data = json.loads(raw)
            return ChatSession(**data)

    # New session
    session = ChatSession(sessionId=str(uuid4()), userId=user_id)
    _save(session)
    return session


def append_and_save(session: ChatSession, role: str, content: str) -> ChatSession:
    msg = ChatMessage(role=role, content=content, timestamp=datetime.now(timezone.utc))
    session.messages.append(msg)
    # Keep only the last MAX_MSG messages (sliding window)
    if len(session.messages) > MAX_MSG:
        session.messages = session.messages[-MAX_MSG:]
    session.lastActivityAt = datetime.now(timezone.utc)
    _save(session)
    return session


def get_session(session_id: str) -> ChatSession | None:
    redis = get_redis()
    raw   = redis.get(_key(session_id))
    if not raw:
        return None
    return ChatSession(**json.loads(raw))


def end_session(session_id: str):
    session = get_session(session_id)
    if session:
        session.isResolved = True
        _save(session)


def rate_session(session_id: str, rating: int, feedback: str | None):
    session = get_session(session_id)
    if session:
        session.satisfactionRating   = rating
        session.satisfactionFeedback = feedback
        _save(session)


def _save(session: ChatSession):
    redis = get_redis()
    redis.setex(
        _key(session.sessionId),
        TTL,
        session.model_dump_json(default=str),
    )
