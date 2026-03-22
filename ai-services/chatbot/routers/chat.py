"""
routers/chat.py — chat endpoints (message, history, end, rate).
"""
import logging
from datetime import datetime, timezone

from fastapi import APIRouter, HTTPException

from database import get_db
from models import ChatRequest, ChatResponse, EndSessionRequest, RateRequest
from session_manager import (
    get_or_create_session, append_and_save, get_session, end_session, rate_session
)
from gemini_client import generate_reply, derive_suggested_actions
from context_fetcher import fetch_product_context, fetch_order_context, extract_order_number

logger = logging.getLogger(__name__)
router = APIRouter()


@router.post("/message", response_model=ChatResponse)
async def send_message(body: ChatRequest):
    """
    Main chat endpoint.
    1. Load / create session from Redis
    2. Detect context (product / order number in message)
    3. Fetch relevant context snippet
    4. Build Gemini history
    5. Call Gemini API
    6. Append both user + assistant turn to session
    7. Persist session to MongoDB
    8. Return reply + suggested actions
    """
    db = get_db()

    # ── 1. Session ─────────────────────────────────────────────────────────────
    session = get_or_create_session(body.sessionId, body.userId)

    # ── 2. Context Detection ───────────────────────────────────────────────────
    context_parts: list[str] = []
    sources:       list[str] = []

    # Product context from current page OR explicit product ID
    product_id = body.context.currentProductId
    if product_id:
        snippet = await fetch_product_context(product_id)
        if snippet:
            context_parts.append(f"[Product on page]\n{snippet}")
            sources.append(f"product:{product_id}")

    # Order number detection in message
    order_number = extract_order_number(body.message)
    if order_number:
        snippet = await fetch_order_context(order_number, body.userId)
        if snippet:
            context_parts.append(f"[Order info]\n{snippet}")
            sources.append(f"order:{order_number}")

    context_snippet = "\n\n".join(context_parts) if context_parts else None

    # ── 3. Append user message ─────────────────────────────────────────────────
    session = append_and_save(session, "user", body.message)

    # ── 4. Build Gemini history ────────────────────────────────────────────────
    history = [
        {"role": m.role if m.role != "assistant" else "model", "content": m.content}
        for m in session.messages
    ]

    # ── 5. Call Gemini ─────────────────────────────────────────────────────────
    try:
        reply_text = await generate_reply(history, body.message, context_snippet)
    except Exception as e:
        logger.error("Gemini API error: %s", e, exc_info=True)
        reply_text = (
            "I'm having a little trouble right now. "
            "Please try again in a moment or contact support@peraxis.vaddinaveenkumar.dev."
        )

    # ── 6. Append assistant reply ──────────────────────────────────────────────
    session = append_and_save(session, "assistant", reply_text)

    # ── 7. Persist to MongoDB (fire-and-forget) ────────────────────────────────
    try:
        doc = session.model_dump(mode="json")
        await db["chat_sessions"].replace_one(
            {"sessionId": session.sessionId},
            {**doc, "updatedAt": datetime.now(timezone.utc)},
            upsert=True,
        )
    except Exception as e:
        logger.warning("MongoDB persist error: %s", e)

    # ── 8. Response ────────────────────────────────────────────────────────────
    suggested = derive_suggested_actions(reply_text, body.context.currentPage)

    return ChatResponse(
        sessionId=session.sessionId,
        reply=reply_text,
        suggestedActions=suggested,
        sources=sources,
    )


@router.get("/history/{session_id}")
async def get_history(session_id: str):
    """Return the stored conversation history for a session."""
    session = get_session(session_id)
    if not session:
        raise HTTPException(status_code=404, detail="Session not found or expired")
    return {"sessionId": session_id, "messages": session.messages, "isResolved": session.isResolved}


@router.post("/end/{session_id}")
async def end_chat(session_id: str):
    """Mark a chat session as resolved."""
    db = get_db()
    end_session(session_id)
    await db["chat_sessions"].update_one(
        {"sessionId": session_id},
        {"$set": {"isResolved": True, "endedAt": datetime.now(timezone.utc)}},
    )
    return {"status": "ended", "sessionId": session_id}


@router.post("/rate")
async def rate_chat(body: RateRequest):
    """Store a user's satisfaction rating for a session."""
    db = get_db()
    if not 1 <= body.rating <= 5:
        raise HTTPException(status_code=422, detail="Rating must be between 1 and 5")
    rate_session(body.sessionId, body.rating, body.feedback)
    await db["chat_sessions"].update_one(
        {"sessionId": body.sessionId},
        {"$set": {"satisfactionRating": body.rating, "satisfactionFeedback": body.feedback}},
    )
    return {"status": "rated", "rating": body.rating}
