"""
context_fetcher.py — Fetches product and order data to inject into the Gemini prompt.
Calling the product-service and order-service APIs via httpx.
"""
import os
import logging
from typing import Optional

import httpx
from database import get_db

logger = logging.getLogger(__name__)

PRODUCT_SERVICE_URL = os.getenv("PRODUCT_SERVICE_URL", "http://product-service:8082")
ORDER_SERVICE_URL   = os.getenv("ORDER_SERVICE_URL",   "http://order-service:8083")
TIMEOUT             = 5.0   # seconds


async def fetch_product_context(product_id: str) -> Optional[str]:
    """
    Fetch a product from MongoDB (direct read — same DB as product-service).
    Returns a compact text snippet suitable for prompt injection.
    """
    try:
        db   = get_db()
        prod = await db["products"].find_one(
            {"$or": [{"_id": product_id}, {"slug": product_id}]},
            {"name": 1, "description": 1, "basePrice": 1, "salePrice": 1,
             "stock": 1, "brand": 1, "category": 1, "tags": 1, "status": 1,
             "variants": 1},
        )
        if not prod:
            return None

        lines = [
            f"Product: {prod.get('name')}",
            f"Brand: {prod.get('brand','')}  |  Category: {prod.get('category','')}",
            f"Price: ₹{prod.get('basePrice','')}",
        ]
        if prod.get("salePrice"):
            lines.append(f"Sale Price: ₹{prod['salePrice']}")
        stock = prod.get("stock", 0)
        lines.append(f"Stock: {'In stock (' + str(stock) + ' units)' if stock > 0 else 'OUT OF STOCK'}")
        if prod.get("description"):
            lines.append(f"Description: {str(prod['description'])[:300]}…")
        if prod.get("tags"):
            lines.append(f"Tags: {', '.join(prod['tags'][:8])}")
        return "\n".join(lines)

    except Exception as e:
        logger.warning("fetch_product_context error: %s", e)
        return None


async def fetch_order_context(order_number_or_id: str, user_id: Optional[str] = None) -> Optional[str]:
    """
    Call order-service REST API to get order status.
    Falls back to a generic guidance message if the service is unavailable.
    """
    try:
        params: dict = {"orderNumber": order_number_or_id}
        if user_id:
            params["userId"] = user_id

        async with httpx.AsyncClient(timeout=TIMEOUT) as client:
            resp = await client.get(f"{ORDER_SERVICE_URL}/api/orders/by-number/{order_number_or_id}")
            if resp.status_code == 200:
                o = resp.json()
                lines = [
                    f"Order #: {o.get('orderNumber')}",
                    f"Status: {o.get('status')}",
                    f"Total: ₹{o.get('totalAmount')}",
                    f"Placed: {o.get('createdAt','')}",
                ]
                if o.get("trackingNumber"):
                    lines.append(f"Tracking #: {o['trackingNumber']}")
                if o.get("trackingUrl"):
                    lines.append(f"Tracking URL: {o['trackingUrl']}")
                return "\n".join(lines)

    except httpx.RequestError as e:
        logger.warning("order-service unreachable: %s", e)
    except Exception as e:
        logger.warning("fetch_order_context error: %s", e)

    return None


def extract_order_number(message: str) -> Optional[str]:
    """
    Simple heuristic to detect an order number in the user's message.
    Per-axis order format: ORD-XXXXXXXX or alphanumeric 8+ chars prefixed with #
    """
    import re
    patterns = [
        r"\bORD-[A-Z0-9]{6,12}\b",
        r"#([A-Z0-9]{6,12})\b",
        r"\border\s+(?:number|#|no\.?|id)\s*[:\s]*([A-Z0-9-]{6,})\b",
    ]
    for pat in patterns:
        m = re.search(pat, message, re.IGNORECASE)
        if m:
            return m.group(0).strip().lstrip("#").upper()
    return None
