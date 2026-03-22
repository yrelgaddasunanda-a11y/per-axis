-- ============================================================
--  Peraxis — PostgreSQL Schema
--  V1__init.sql  (Flyway migration)
--  Creates all core tables with ENUMs, FKs, and triggers
-- ============================================================

-- ─── Extensions ──────────────────────────────────────────────
CREATE EXTENSION IF NOT EXISTS "pgcrypto";   -- gen_random_uuid()
CREATE EXTENSION IF NOT EXISTS "citext";     -- case-insensitive email

-- ─── ENUM types ──────────────────────────────────────────────
CREATE TYPE user_role        AS ENUM ('CUSTOMER', 'ADMIN', 'SUPPORT');
CREATE TYPE address_label    AS ENUM ('HOME', 'WORK', 'OTHER');
CREATE TYPE order_status     AS ENUM (
    'PENDING', 'CONFIRMED', 'PROCESSING',
    'SHIPPED', 'OUT_FOR_DELIVERY', 'DELIVERED',
    'CANCELLED', 'REFUNDED'
);
CREATE TYPE payment_status   AS ENUM (
    'CREATED', 'ATTEMPTED', 'PAID',
    'FAILED', 'REFUNDED', 'PARTIALLY_REFUNDED'
);
CREATE TYPE payment_method   AS ENUM ('UPI', 'CARD', 'NETBANKING', 'WALLET');
CREATE TYPE ticket_status    AS ENUM (
    'OPEN', 'IN_PROGRESS', 'WAITING_CUSTOMER', 'RESOLVED', 'CLOSED'
);
CREATE TYPE ticket_priority  AS ENUM ('LOW', 'MEDIUM', 'HIGH', 'URGENT');
CREATE TYPE ticket_category  AS ENUM (
    'ORDER', 'PAYMENT', 'PRODUCT', 'ACCOUNT', 'SHIPPING', 'OTHER'
);
CREATE TYPE sender_type      AS ENUM ('CUSTOMER', 'ADMIN');
CREATE TYPE discount_type    AS ENUM ('PERCENTAGE', 'FIXED');
CREATE TYPE notification_type AS ENUM (
    'ORDER_UPDATE', 'PAYMENT', 'PROMOTION', 'SYSTEM', 'SECURITY'
);
CREATE TYPE email_status     AS ENUM ('SENT', 'FAILED', 'BOUNCED');

-- ─── Helper: auto-update updated_at ──────────────────────────
CREATE OR REPLACE FUNCTION trigger_set_updated_at()
RETURNS TRIGGER AS $$
BEGIN
  NEW.updated_at = NOW();
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- ════════════════════════════════════════════════════════════
--  1. USERS
-- ════════════════════════════════════════════════════════════
CREATE TABLE users (
    id                              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    email                           CITEXT       NOT NULL UNIQUE,
    password_hash                   VARCHAR(255),                           -- NULL for OAuth-only users
    first_name                      VARCHAR(100) NOT NULL,
    last_name                       VARCHAR(100) NOT NULL,
    phone                           VARCHAR(20),
    role                            user_role    NOT NULL DEFAULT 'CUSTOMER',
    email_verified                  BOOLEAN      NOT NULL DEFAULT FALSE,
    email_verification_token        VARCHAR(255),
    email_verification_expires_at   TIMESTAMPTZ,
    google_id                       VARCHAR(255) UNIQUE,
    avatar_url                      VARCHAR(500),
    is_active                       BOOLEAN      NOT NULL DEFAULT TRUE,
    is_banned                       BOOLEAN      NOT NULL DEFAULT FALSE,
    ban_reason                      TEXT,
    last_login_at                   TIMESTAMPTZ,
    created_at                      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at                      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    -- Constraint: non-OAuth users must have a password
    CONSTRAINT password_or_oauth CHECK (
        password_hash IS NOT NULL OR google_id IS NOT NULL
    )
);

CREATE TRIGGER set_users_updated_at
    BEFORE UPDATE ON users
    FOR EACH ROW EXECUTE FUNCTION trigger_set_updated_at();

-- ════════════════════════════════════════════════════════════
--  2. USER_ADDRESSES
-- ════════════════════════════════════════════════════════════
CREATE TABLE user_addresses (
    id              UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID          NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    label           address_label NOT NULL DEFAULT 'HOME',
    full_name       VARCHAR(200)  NOT NULL,
    phone           VARCHAR(20)   NOT NULL,
    address_line1   VARCHAR(300)  NOT NULL,
    address_line2   VARCHAR(300),
    city            VARCHAR(100)  NOT NULL,
    state           VARCHAR(100)  NOT NULL,
    pincode         VARCHAR(20)   NOT NULL,
    country         VARCHAR(100)  NOT NULL DEFAULT 'India',
    is_default      BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

CREATE TRIGGER set_user_addresses_updated_at
    BEFORE UPDATE ON user_addresses
    FOR EACH ROW EXECUTE FUNCTION trigger_set_updated_at();

-- Only one default address per user
CREATE UNIQUE INDEX udx_user_addresses_default
    ON user_addresses (user_id)
    WHERE is_default = TRUE;

-- ════════════════════════════════════════════════════════════
--  3. ORDERS
-- ════════════════════════════════════════════════════════════
CREATE TABLE orders (
    id                      UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    order_number            VARCHAR(20)   NOT NULL UNIQUE,          -- e.g. PA-2024-00001
    user_id                 UUID          NOT NULL REFERENCES users(id),
    status                  order_status  NOT NULL DEFAULT 'PENDING',
    subtotal                DECIMAL(10,2) NOT NULL CHECK (subtotal >= 0),
    discount_amount         DECIMAL(10,2) NOT NULL DEFAULT 0.00 CHECK (discount_amount >= 0),
    tax_amount              DECIMAL(10,2) NOT NULL DEFAULT 0.00 CHECK (tax_amount >= 0),
    shipping_amount         DECIMAL(10,2) NOT NULL DEFAULT 0.00 CHECK (shipping_amount >= 0),
    total_amount            DECIMAL(10,2) NOT NULL CHECK (total_amount >= 0),
    currency                VARCHAR(3)    NOT NULL DEFAULT 'INR',
    shipping_address_id     UUID          REFERENCES user_addresses(id),
    coupon_code             VARCHAR(50),
    notes                   TEXT,
    estimated_delivery_at   TIMESTAMPTZ,
    delivered_at            TIMESTAMPTZ,
    cancelled_at            TIMESTAMPTZ,
    cancellation_reason     TEXT,
    created_at              TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ   NOT NULL DEFAULT NOW(),

    CONSTRAINT total_check CHECK (
        total_amount = subtotal - discount_amount + tax_amount + shipping_amount
    )
);

CREATE TRIGGER set_orders_updated_at
    BEFORE UPDATE ON orders
    FOR EACH ROW EXECUTE FUNCTION trigger_set_updated_at();

-- Auto-generate order_number: PA-YYYY-NNNNN
CREATE SEQUENCE order_number_seq START 1 INCREMENT 1;

CREATE OR REPLACE FUNCTION generate_order_number()
RETURNS TRIGGER AS $$
BEGIN
    NEW.order_number := 'PA-' || TO_CHAR(NOW(), 'YYYY') || '-' ||
                        LPAD(NEXTVAL('order_number_seq')::TEXT, 5, '0');
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_order_number
    BEFORE INSERT ON orders
    FOR EACH ROW
    WHEN (NEW.order_number IS NULL OR NEW.order_number = '')
    EXECUTE FUNCTION generate_order_number();

-- ════════════════════════════════════════════════════════════
--  4. ORDER_ITEMS
-- ════════════════════════════════════════════════════════════
CREATE TABLE order_items (
    id                  UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id            UUID          NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    product_id          VARCHAR(255)  NOT NULL,       -- MongoDB ObjectId ref
    product_name        VARCHAR(500)  NOT NULL,
    product_image_url   VARCHAR(500),
    variant_id          VARCHAR(255),                 -- MongoDB ObjectId ref (nullable)
    variant_name        VARCHAR(255),                 -- e.g. "Red / XL"
    quantity            INT           NOT NULL CHECK (quantity > 0),
    unit_price          DECIMAL(10,2) NOT NULL CHECK (unit_price >= 0),
    total_price         DECIMAL(10,2) NOT NULL CHECK (total_price >= 0),
    created_at          TIMESTAMPTZ   NOT NULL DEFAULT NOW(),

    CONSTRAINT item_total_check CHECK (total_price = unit_price * quantity)
);

-- ════════════════════════════════════════════════════════════
--  5. PAYMENTS
-- ════════════════════════════════════════════════════════════
CREATE TABLE payments (
    id                      UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id                UUID            NOT NULL REFERENCES orders(id),
    user_id                 UUID            NOT NULL REFERENCES users(id),
    razorpay_order_id       VARCHAR(100)    NOT NULL UNIQUE,
    razorpay_payment_id     VARCHAR(100)    UNIQUE,
    razorpay_signature      VARCHAR(500),
    amount                  DECIMAL(10,2)   NOT NULL CHECK (amount > 0),
    currency                VARCHAR(3)      NOT NULL DEFAULT 'INR',
    status                  payment_status  NOT NULL DEFAULT 'CREATED',
    payment_method          payment_method,
    failure_reason          TEXT,
    refund_amount           DECIMAL(10,2)   CHECK (refund_amount >= 0),
    refund_id               VARCHAR(100),
    paid_at                 TIMESTAMPTZ,
    created_at              TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ     NOT NULL DEFAULT NOW()
);

CREATE TRIGGER set_payments_updated_at
    BEFORE UPDATE ON payments
    FOR EACH ROW EXECUTE FUNCTION trigger_set_updated_at();

-- ════════════════════════════════════════════════════════════
--  6. REFRESH_TOKENS
-- ════════════════════════════════════════════════════════════
CREATE TABLE refresh_tokens (
    id          UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token       VARCHAR(500) NOT NULL UNIQUE,     -- stored as SHA-256 hash
    device_info VARCHAR(500),
    ip_address  INET,
    is_revoked  BOOLEAN     NOT NULL DEFAULT FALSE,
    expires_at  TIMESTAMPTZ NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ════════════════════════════════════════════════════════════
--  7. SUPPORT_TICKETS
-- ════════════════════════════════════════════════════════════
CREATE SEQUENCE ticket_number_seq START 1 INCREMENT 1;

CREATE TABLE support_tickets (
    id              UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    ticket_number   VARCHAR(20)      NOT NULL UNIQUE,    -- e.g. TKT-001
    user_id         UUID             NOT NULL REFERENCES users(id),
    order_id        UUID             REFERENCES orders(id),
    subject         VARCHAR(500)     NOT NULL,
    status          ticket_status    NOT NULL DEFAULT 'OPEN',
    priority        ticket_priority  NOT NULL DEFAULT 'MEDIUM',
    category        ticket_category  NOT NULL DEFAULT 'OTHER',
    assigned_to     UUID             REFERENCES users(id),   -- must be ADMIN/SUPPORT role (enforced at app layer)
    resolved_at     TIMESTAMPTZ,
    created_at      TIMESTAMPTZ      NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ      NOT NULL DEFAULT NOW()
);

CREATE TRIGGER set_support_tickets_updated_at
    BEFORE UPDATE ON support_tickets
    FOR EACH ROW EXECUTE FUNCTION trigger_set_updated_at();

CREATE OR REPLACE FUNCTION generate_ticket_number()
RETURNS TRIGGER AS $$
BEGIN
    NEW.ticket_number := 'TKT-' || LPAD(NEXTVAL('ticket_number_seq')::TEXT, 6, '0');
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_ticket_number
    BEFORE INSERT ON support_tickets
    FOR EACH ROW
    WHEN (NEW.ticket_number IS NULL OR NEW.ticket_number = '')
    EXECUTE FUNCTION generate_ticket_number();

-- ════════════════════════════════════════════════════════════
--  8. SUPPORT_MESSAGES
-- ════════════════════════════════════════════════════════════
CREATE TABLE support_messages (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    ticket_id   UUID         NOT NULL REFERENCES support_tickets(id) ON DELETE CASCADE,
    sender_id   UUID         NOT NULL REFERENCES users(id),
    sender_type sender_type  NOT NULL,
    message     TEXT         NOT NULL,
    attachments JSONB        NOT NULL DEFAULT '[]'::JSONB,   -- array of {url, name, size}
    is_internal BOOLEAN      NOT NULL DEFAULT FALSE,          -- true = admin-only note
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- ════════════════════════════════════════════════════════════
--  9. COUPONS
-- ════════════════════════════════════════════════════════════
CREATE TABLE coupons (
    id                  UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    code                VARCHAR(50)   NOT NULL UNIQUE,
    description         TEXT,
    discount_type       discount_type NOT NULL,
    discount_value      DECIMAL(10,2) NOT NULL CHECK (discount_value > 0),
    min_order_amount    DECIMAL(10,2) NOT NULL DEFAULT 0.00 CHECK (min_order_amount >= 0),
    max_discount_amount DECIMAL(10,2) CHECK (max_discount_amount > 0),  -- NULL = no cap
    usage_limit         INT           CHECK (usage_limit > 0),          -- NULL = unlimited
    used_count          INT           NOT NULL DEFAULT 0 CHECK (used_count >= 0),
    is_active           BOOLEAN       NOT NULL DEFAULT TRUE,
    starts_at           TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    expires_at          TIMESTAMPTZ,
    created_at          TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ   NOT NULL DEFAULT NOW(),

    CONSTRAINT percentage_cap CHECK (
        discount_type <> 'PERCENTAGE' OR discount_value <= 100
    ),
    CONSTRAINT usage_not_exceeded CHECK (
        usage_limit IS NULL OR used_count <= usage_limit
    )
);

CREATE TRIGGER set_coupons_updated_at
    BEFORE UPDATE ON coupons
    FOR EACH ROW EXECUTE FUNCTION trigger_set_updated_at();

-- ════════════════════════════════════════════════════════════
--  10. NOTIFICATIONS
-- ════════════════════════════════════════════════════════════
CREATE TABLE notifications (
    id          UUID              PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID              NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type        notification_type NOT NULL,
    title       VARCHAR(255)      NOT NULL,
    message     TEXT              NOT NULL,
    data        JSONB             NOT NULL DEFAULT '{}'::JSONB,  -- e.g. {"order_id": "..."}
    is_read     BOOLEAN           NOT NULL DEFAULT FALSE,
    read_at     TIMESTAMPTZ,
    created_at  TIMESTAMPTZ       NOT NULL DEFAULT NOW()
);

-- Auto-set read_at when is_read flips to true
CREATE OR REPLACE FUNCTION trigger_set_read_at()
RETURNS TRIGGER AS $$
BEGIN
    IF NEW.is_read = TRUE AND OLD.is_read = FALSE THEN
        NEW.read_at = NOW();
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER set_notifications_read_at
    BEFORE UPDATE ON notifications
    FOR EACH ROW EXECUTE FUNCTION trigger_set_read_at();

-- ════════════════════════════════════════════════════════════
--  11. EMAIL_LOGS
-- ════════════════════════════════════════════════════════════
CREATE TABLE email_logs (
    id                  UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID         REFERENCES users(id) ON DELETE SET NULL,
    recipient_email     CITEXT       NOT NULL,
    subject             VARCHAR(500) NOT NULL,
    template_name       VARCHAR(100) NOT NULL,
    status              email_status NOT NULL DEFAULT 'SENT',
    resend_message_id   VARCHAR(100),
    error_message       TEXT,
    retry_count         INT          NOT NULL DEFAULT 0,
    sent_at             TIMESTAMPTZ,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- ════════════════════════════════════════════════════════════
--  12. AUDIT_LOGS
-- ════════════════════════════════════════════════════════════
CREATE TABLE audit_logs (
    id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id     UUID         REFERENCES users(id) ON DELETE SET NULL,
    action      VARCHAR(100) NOT NULL,   -- e.g. USER_LOGIN, ORDER_CREATED
    entity_type VARCHAR(100) NOT NULL,   -- e.g. USER, ORDER, PRODUCT
    entity_id   VARCHAR(255) NOT NULL,
    old_value   JSONB,
    new_value   JSONB,
    ip_address  INET,
    user_agent  TEXT,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
) PARTITION BY RANGE (created_at);      -- partition by month for scalability

-- Create initial partitions (first 6 months of 2024)
CREATE TABLE audit_logs_2024_01 PARTITION OF audit_logs
    FOR VALUES FROM ('2024-01-01') TO ('2024-02-01');
CREATE TABLE audit_logs_2024_02 PARTITION OF audit_logs
    FOR VALUES FROM ('2024-02-01') TO ('2024-03-01');
CREATE TABLE audit_logs_2024_03 PARTITION OF audit_logs
    FOR VALUES FROM ('2024-03-01') TO ('2024-04-01');
CREATE TABLE audit_logs_2024_04 PARTITION OF audit_logs
    FOR VALUES FROM ('2024-04-01') TO ('2024-05-01');
CREATE TABLE audit_logs_2024_05 PARTITION OF audit_logs
    FOR VALUES FROM ('2024-05-01') TO ('2024-06-01');
CREATE TABLE audit_logs_2024_06 PARTITION OF audit_logs
    FOR VALUES FROM ('2024-06-01') TO ('2024-07-01');
CREATE TABLE audit_logs_2025_01 PARTITION OF audit_logs
    FOR VALUES FROM ('2025-01-01') TO ('2025-02-01');
CREATE TABLE audit_logs_2025_02 PARTITION OF audit_logs
    FOR VALUES FROM ('2025-02-01') TO ('2025-03-01');
CREATE TABLE audit_logs_2025_03 PARTITION OF audit_logs
    FOR VALUES FROM ('2025-03-01') TO ('2025-04-01');
CREATE TABLE audit_logs_2025_04 PARTITION OF audit_logs
    FOR VALUES FROM ('2025-04-01') TO ('2025-05-01');
CREATE TABLE audit_logs_2025_05 PARTITION OF audit_logs
    FOR VALUES FROM ('2025-05-01') TO ('2025-06-01');
CREATE TABLE audit_logs_2025_06 PARTITION OF audit_logs
    FOR VALUES FROM ('2025-06-01') TO ('2025-07-01');
CREATE TABLE audit_logs_2025_07 PARTITION OF audit_logs
    FOR VALUES FROM ('2025-07-01') TO ('2025-08-01');
CREATE TABLE audit_logs_2025_08 PARTITION OF audit_logs
    FOR VALUES FROM ('2025-08-01') TO ('2025-09-01');
CREATE TABLE audit_logs_2025_09 PARTITION OF audit_logs
    FOR VALUES FROM ('2025-09-01') TO ('2025-10-01');
CREATE TABLE audit_logs_2025_10 PARTITION OF audit_logs
    FOR VALUES FROM ('2025-10-01') TO ('2025-11-01');
CREATE TABLE audit_logs_2025_11 PARTITION OF audit_logs
    FOR VALUES FROM ('2025-11-01') TO ('2025-12-01');
CREATE TABLE audit_logs_2025_12 PARTITION OF audit_logs
    FOR VALUES FROM ('2025-12-01') TO ('2026-01-01');
CREATE TABLE audit_logs_2026_01 PARTITION OF audit_logs
    FOR VALUES FROM ('2026-01-01') TO ('2026-02-01');
CREATE TABLE audit_logs_2026_02 PARTITION OF audit_logs
    FOR VALUES FROM ('2026-02-01') TO ('2026-03-01');
CREATE TABLE audit_logs_2026_03 PARTITION OF audit_logs
    FOR VALUES FROM ('2026-03-01') TO ('2026-04-01');
CREATE TABLE audit_logs_2026_04 PARTITION OF audit_logs
    FOR VALUES FROM ('2026-04-01') TO ('2026-05-01');
CREATE TABLE audit_logs_2026_05 PARTITION OF audit_logs
    FOR VALUES FROM ('2026-05-01') TO ('2026-06-01');
CREATE TABLE audit_logs_2026_06 PARTITION OF audit_logs
    FOR VALUES FROM ('2026-06-01') TO ('2026-07-01');
CREATE TABLE audit_logs_2026_07 PARTITION OF audit_logs
    FOR VALUES FROM ('2026-07-01') TO ('2026-08-01');
CREATE TABLE audit_logs_2026_08 PARTITION OF audit_logs
    FOR VALUES FROM ('2026-08-01') TO ('2026-09-01');
CREATE TABLE audit_logs_2026_09 PARTITION OF audit_logs
    FOR VALUES FROM ('2026-09-01') TO ('2026-10-01');
CREATE TABLE audit_logs_2026_10 PARTITION OF audit_logs
    FOR VALUES FROM ('2026-10-01') TO ('2026-11-01');
CREATE TABLE audit_logs_2026_11 PARTITION OF audit_logs
    FOR VALUES FROM ('2026-11-01') TO ('2026-12-01');
CREATE TABLE audit_logs_2026_12 PARTITION OF audit_logs
    FOR VALUES FROM ('2026-12-01') TO ('2027-01-01');
-- Add more partitions as needed (or use pg_partman for automation)

-- ════════════════════════════════════════════════════════════
--  13. USER_SESSIONS
-- ════════════════════════════════════════════════════════════
CREATE TABLE user_sessions (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    session_token   VARCHAR(500) NOT NULL UNIQUE,
    device_type     VARCHAR(50),    -- MOBILE, TABLET, DESKTOP
    device_name     VARCHAR(200),   -- e.g. "iPhone 15 Pro"
    browser         VARCHAR(100),
    os              VARCHAR(100),
    ip_address      INET,
    location_city   VARCHAR(100),
    location_country VARCHAR(100),
    is_active       BOOLEAN     NOT NULL DEFAULT TRUE,
    last_active_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    expires_at      TIMESTAMPTZ NOT NULL
);
