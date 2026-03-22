"""
models.py — Pydantic models for the chatbot service.
"""
from __future__ import annotations
from datetime import datetime, timezone
from typing import Optional
from uuid import uuid4

from pydantic import BaseModel, Field


# ── Chat message (persisted inside a session) ─────────────────────────────────
class ChatMessage(BaseModel):
    role:      str       # "user" | "assistant"
    content:   str
    timestamp: datetime = Field(default_factory=lambda: datetime.now(timezone.utc))


# ── Chat session (MongoDB document) ─────────────────────────────────────────
class ChatSession(BaseModel):
    sessionId:         str     = Field(default_factory=lambda: str(uuid4()))
    userId:            Optional[str] = None
    messages:          list[ChatMessage] = []
    startedAt:         datetime = Field(default_factory=lambda: datetime.now(timezone.utc))
    lastActivityAt:    datetime = Field(default_factory=lambda: datetime.now(timezone.utc))
    isResolved:        bool    = False
    handedOffToHuman:  bool    = False
    satisfactionRating: Optional[int] = None    # 1–5
    satisfactionFeedback: Optional[str] = None


# ── Request / Response DTOs ───────────────────────────────────────────────────
class MessageContext(BaseModel):
    currentProductId: Optional[str] = None
    currentPage:      Optional[str] = None


class ChatRequest(BaseModel):
    sessionId: Optional[str] = None
    message:   str
    userId:    Optional[str] = None
    context:   MessageContext = Field(default_factory=MessageContext)


class ChatResponse(BaseModel):
    sessionId:        str
    reply:            str
    suggestedActions: list[str] = []
    sources:          list[str] = []


class EndSessionRequest(BaseModel):
    sessionId: str


class RateRequest(BaseModel):
    sessionId: str
    rating:    int   # 1–5
    feedback:  Optional[str] = None
