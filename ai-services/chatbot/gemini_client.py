"""
gemini_client.py — Google Gemini 1.5 Flash integration with Axi system prompt.
"""
import os
import logging
from typing import Optional

import google.generativeai as genai
from dotenv import load_dotenv

load_dotenv()
logger = logging.getLogger(__name__)

GEMINI_API_KEY = os.getenv("GEMINI_API_KEY", "")
GEMINI_MODEL   = os.getenv("GEMINI_MODEL", "gemini-1.5-flash")

# ── System prompt (Axi personality) ──────────────────────────────────────────
AXI_SYSTEM_PROMPT = """You are Axi, the helpful shopping assistant for Per-axis, a premium Indian e-commerce platform.

Your personality:
- Friendly, warm, and concise — never verbose
- Solution-oriented: always suggest a clear next step
- Honest: if you don't know something, say so and guide the user to the right place
- Respond in the same language the user writes in (English or Hindi)

You help customers with:
✓ Product questions — features, specifications, availability, price comparisons
✓ Order tracking — status, estimated delivery, shipping updates
✓ Returns & refunds — policy, how to initiate, timelines (7-day return window, 5-7 day refund)
✓ Payments — supported methods (UPI, cards, net banking, COD), failed payment help
✓ Site navigation — where to find things on the website
✓ Promotions — current offers, coupon codes, sale events

Boundaries:
✗ Do NOT discuss topics unrelated to shopping or Per-axis
✗ Do NOT share pricing not in the provided product context
✗ For account security issues, direct users to support@peraxis.vaddinaveenkumar.dev
✗ For complex complaints, offer to escalate to human support

Useful facts:
- Free shipping on orders above ₹499
- Standard delivery: 3-7 business days
- Express delivery: 1-2 business days (available in select cities)
- COD available on orders up to ₹5,000
- GST inclusive pricing on all products

When context about a product or order is provided below the user's message, use it to give accurate answers.
Always end your message with a brief question or suggestion to keep the conversation helpful."""

# ── Initialise Gemini ─────────────────────────────────────────────────────────
if GEMINI_API_KEY:
    genai.configure(api_key=GEMINI_API_KEY)
else:
    logger.warning("GEMINI_API_KEY not set — chatbot responses will fail")


def _build_generation_config():
    return genai.types.GenerationConfig(
        temperature=0.7,
        top_p=0.95,
        max_output_tokens=512,
    )


async def generate_reply(
    conversation_history: list[dict],   # [{role, parts}] for Gemini
    user_message: str,
    context_snippet: Optional[str] = None,
) -> str:
    """
    Call Gemini 1.5 Flash with the full conversation history plus an
    optional context snippet (product / order data injected before the user message).

    Rate limits: 15 RPM, 1M tokens/day on free tier.
    """
    model = genai.GenerativeModel(
        model_name=GEMINI_MODEL,
        system_instruction=AXI_SYSTEM_PROMPT,
        generation_config=_build_generation_config(),
    )

    # Build Gemini history format
    history = [
        {"role": m["role"], "parts": [m["content"]]}
        for m in conversation_history[:-1]   # all except the latest user message
        if m["role"] in ("user", "model")
    ]

    # Inject context into the final user message when available
    final_user_msg = user_message
    if context_snippet:
        final_user_msg = f"{user_message}\n\n[CONTEXT FOR AXI — DO NOT REPEAT VERBATIM]\n{context_snippet}"

    chat = model.start_chat(history=history)
    response = await chat.send_message_async(final_user_msg)

    return response.text


def derive_suggested_actions(reply: str, context_page: str | None) -> list[str]:
    """
    Derive contextual suggested action buttons from the reply content.
    Returns 2-4 short action strings for the frontend to render as quick-reply chips.
    """
    actions: list[str] = []
    lower = reply.lower()

    if "order" in lower and "track" in lower:
        actions.append("Track my order")
    if "return" in lower or "refund" in lower:
        actions.append("Initiate a return")
    if "product" in lower or "spec" in lower:
        actions.append("View product details")
    if "support" in lower or "human" in lower or "agent" in lower:
        actions.append("Talk to a human")

    # Context page defaults
    if not actions:
        if context_page == "product_page":
            actions = ["Add to cart", "View similar products", "Check stock"]
        elif context_page == "cart":
            actions = ["Proceed to checkout", "Apply coupon", "Continue shopping"]
        else:
            actions = ["Browse products", "Track my order", "Return policy"]

    return actions[:4]
