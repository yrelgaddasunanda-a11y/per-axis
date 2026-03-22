# Per-axis End-to-End Flow Documentation

## Architecture Overview

```
Frontend (Next.js / React)
    │
    ▼
API Gateway :8080  ──────────────────────────────────────────────────────────
    │                                                               │
    ▼                                                               ▼
Spring Boot Microservices                              FastAPI AI Services
(Auth, Product, Order, Payment,                       (Chatbot, Recommendation,
 Notification, User, Inventory,                        Smart Search)
 Search, Admin)
    │
    ├── PostgreSQL (auth, order, payment, user, inventory)
    ├── MongoDB (product catalog, cart, notifications)
    ├── Redis (JWT cache, sessions, cart cache)
    ├── Kafka (event bus)
    └── Meilisearch (product search index)
```

---

## Flow 1: User Registration & Email Verification

```
User fills register form
    │
    ▼
Frontend  POST /api/auth/register
          { name, email, password }
    │
    ▼
Auth Service
  ├── validates input
  ├── hashes password (BCrypt)
  ├── saves User to PostgreSQL (emailVerified=false)
  ├── generates verification token (UUID, 24h expiry)
  ├── publishes Kafka ── user.registered ──► Notification Service
  │                       { userId, email, name }          │
  │                                                         ▼
  │                                              Notification Service
  │                                                ├── consumes event
  │                                                └── calls Resend API → verification email sent
  └── returns 201 { userId, message: "Check your email" }

User clicks verification link in email
    │
    ▼
Frontend  GET /api/auth/verify-email?token=<uuid>
    │
    ▼
Auth Service
  ├── validates token (not expired, not used)
  ├── marks User.emailVerified = true
  ├── publishes Kafka ── user.verified ──► Notification Service
  │                                              └── sends welcome email via Resend
  ├── publishes Kafka ── user.registered ──► User Service
  │                                              └── creates shadow User record in user-service DB
  └── returns 200 { message: "Email verified" }

Frontend redirects → /login
```

---

## Flow 2: Login & JWT Lifecycle

```
Frontend  POST /api/auth/login
          { email, password }
    │
    ▼
Auth Service
  ├── checks emailVerified (throws 403 if false)
  ├── checks isBanned (throws 403 if banned)
  ├── validates BCrypt password
  ├── generates accessToken (JWT, 15min) ── payload: { sub: userId, roles, email }
  ├── generates refreshToken (UUID, 7 days) → stored in Redis
  ├── publishes audit_log: USER_LOGIN_SUCCESS
  └── returns { accessToken, refreshToken, user }
        │
        ▼
Frontend stores: accessToken in memory (Zustand), refreshToken in httpOnly cookie
        │
        ▼  (on 401 from any API call)
Frontend  POST /api/auth/refresh-token  { refreshToken }
    │
    ▼
Auth Service
  ├── validates refreshToken in Redis
  ├── issues new accessToken
  └── returns { accessToken }
```

---

## Flow 3: Product Browse & Search

```
User searches for a product
    │
    ▼
Frontend  GET /api/search?q=headphones&category=electronics&minPrice=500
    │
    ▼
API Gateway → Search Service :8088
  ├── keyword search via Meilisearch (fast, typo-tolerant)
  └── returns { products[], facets, totalCount }
                │
Also calls: AI Smart Search :8092
  ├── semantic_search("headphones") → sentence-transformers embeddings
  ├── cosine similarity vs stored product embeddings
  └── hybrid re-rank: 70% Meilisearch + 30% semantic

User views product page
    │
    ▼
Frontend  GET /api/products/{slug}  → Product Service :8082
  ├── product details from MongoDB
  ├── checks Redis cache (TTL 5min)
  └── returns { product, variants, images, reviews, stockStatus }

Also fires:
  ├── GET /api/ai/recommendations?productId=xxx  → Recommendation Service :8090
  │     └── returns similar products + "frequently bought together"
  └── AI chatbot widget available for product questions
```

---

## Flow 4: Cart → Order → Payment → Confirmation (Complete Purchase Flow)

```
USER ADDS TO CART
    │
Frontend  POST /api/cart/items  { productId, variantId, quantity }
    │
    ▼
Product Service :8082
  ├── validates product exists and is active
  ├── quick stock check (does not reserve)
  ├── saves cart to Redis (TTL 7 days) + MongoDB
  └── returns updated cart

──────────────────────────────────────────────────────────────────────────────
USER PLACES ORDER
    │
Frontend  POST /api/orders  { addressId, items[], couponCode }
    │
    ▼
Order Service :8083
  ├── validates JWT (userId from principal)
  ├── validates address via gRPC ──► User Service :9096  (getAddressById)
  ├── validates each item via gRPC ──► Product Service  (getProductById)
  ├── checks + reserves stock via gRPC ──► Inventory Service :9099 (reserveStock)
  │     └── Inventory Service: currentStock ok? → sets reservedStock += qty, expiresAt = now+30min
  ├── applies coupon discount (if any)
  ├── calculates totals (subtotal + shipping + tax - discount)
  ├── saves Order to PostgreSQL (status=PENDING)
  ├── publishes Kafka ── order.created ──► Notification Service
  │                                              └── sends "order received" email
  ├── publishes Kafka ── order.created ──► Inventory Service (backup, below gRPC)
  └── returns 201 { orderId, totalAmount, razorpayOrderId, status: "PENDING" }

──────────────────────────────────────────────────────────────────────────────
PAYMENT (Razorpay)
    │
Frontend opens Razorpay modal with { razorpayOrderId, amount, currency }
    │
User completes payment on Razorpay modal
    │
Razorpay calls webhook  POST /api/payments/webhook
    │                   (X-Razorpay-Signature header)
    ▼
Payment Service :8084
  ├── verifies HMAC-SHA256 signature
  ├── event = payment.captured:
  │     ├── updates Payment record → status=PAID
  │     └── publishes Kafka ── payment.success ──► Order Service
  │                                                       │
  │                                                       ▼
  │                                              Order Service :8083
  │                                                ├── updates Order → status=CONFIRMED
  │                                                ├── calls gRPC ──► Inventory Service (confirmReservation)
  │                                                │     └── currentStock -= qty, reservedStock -= qty, totalSold += qty
  │                                                │         publish product.out_of_stock if needed
  │                                                ├── clears cart from Redis + MongoDB (Product Service)
  │                                                ├── publishes Kafka ── order.confirmed ──► Notification Service
  │                                                │                                               └── sends payment receipt email
  │                                                │                                               └── sends order confirmed email
  │                                                └── awards loyalty points → User Service
  │
  └── event = payment.failed:
        ├── updates Payment record → status=FAILED
        └── publishes Kafka ── payment.failed ──► Order Service
                                                          │
                                                          ▼
                                                 Order Service
                                                   ├── updates Order → status=PAYMENT_FAILED
                                                   ├── calls gRPC ──► Inventory Service (releaseReservation)
                                                   │     └── reservedStock restored
                                                   └── publishes Kafka ── order.cancelled ──► Notification
                                                                                                  └── sends "payment failed" email

──────────────────────────────────────────────────────────────────────────────
FRONTEND RESULT
    │
Frontend polls  GET /api/orders/{orderId}  every 3s after payment
  ├── status = CONFIRMED → show success page, order summary
  └── status = PAYMENT_FAILED → show retry payment option
```

---

## Flow 5: Order Return & Refund

```
User requests return
    │
Frontend  POST /api/orders/{orderId}/return  { reason, items[] }
    │
    ▼
Order Service
  ├── validates order is DELIVERED
  ├── validates within return window (30 days)
  ├── creates ReturnRequest → status=PENDING
  └── notifies Admin via Kafka

Admin approves return → triggers refund
    │
Order Service  POST /api/payments/refund  { paymentId, amount }
    │
    ▼
Payment Service
  ├── calls Razorpay refund API
  └── publishes payment.refunded → Order Service updates status=REFUNDED
```

---

## Inter-Service Communication Reference

| From | To | Method | Purpose |
|---|---|---|---|
| Order Service | Inventory Service | gRPC | reserveStock, confirmReservation, releaseReservation |
| Order Service | Product Service | gRPC | getProductById, validateCart |
| Order Service | User Service | gRPC | getAddressById |
| Order Service | Payment Service | HTTP (internal) | initiatePayment |
| Auth Service | All | JWT | authentication principal |
| All Services | Notification Service | Kafka | email triggers |
| All Services | Inventory Service | Kafka | order lifecycle events |
| Product Service | Search Service | Kafka | product.created/updated → reindex |

---

## Data Flow Security

```
Public APIs (no auth):
  GET /api/products/**
  GET /api/search/**
  GET /api/categories/**
  POST /api/auth/register, /login, /refresh-token
  POST /api/payments/webhook  (signature-verified, no JWT)

User APIs (JWT required):
  GET/PUT /api/users/me/**
  GET/POST/DELETE /api/cart/**
  POST /api/orders
  GET /api/orders/**

Admin APIs (ROLE_ADMIN required):
  /api/admin/**  (all admin endpoints)
  PUT /api/products/**  (product management)
  GET /api/admin/inventory/**
```
