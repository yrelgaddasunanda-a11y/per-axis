-- ============================================================
--  Peraxis — PostgreSQL Indexes
--  V2__create_indexes.sql  (Flyway migration)
--  All performance-critical indexes for the application
-- ============================================================

-- ════════════════════════════════════════════════════════════
--  USERS
-- ════════════════════════════════════════════════════════════

-- Primary lookup: email (already enforced UNIQUE, but make it explicit)
-- The UNIQUE constraint creates idx automatically; add extras:

-- Google OAuth login
CREATE INDEX idx_users_google_id
    ON users (google_id)
    WHERE google_id IS NOT NULL;

-- Admin: list users by registration date
CREATE INDEX idx_users_created_at
    ON users (created_at DESC);

-- Filter active/banned users
CREATE INDEX idx_users_is_active_role
    ON users (is_active, role);

-- Pending email verification cleanup jobs
CREATE INDEX idx_users_email_verification
    ON users (email_verification_expires_at)
    WHERE email_verified = FALSE AND email_verification_token IS NOT NULL;


-- ════════════════════════════════════════════════════════════
--  USER_ADDRESSES
-- ════════════════════════════════════════════════════════════

CREATE INDEX idx_user_addresses_user_id
    ON user_addresses (user_id);

CREATE INDEX idx_user_addresses_user_default
    ON user_addresses (user_id, is_default);


-- ════════════════════════════════════════════════════════════
--  ORDERS
-- ════════════════════════════════════════════════════════════

-- Customer: list my orders
CREATE INDEX idx_orders_user_id
    ON orders (user_id);

-- Admin: filter by status
CREATE INDEX idx_orders_status
    ON orders (status);

-- Admin: recent orders dashboard
CREATE INDEX idx_orders_created_at
    ON orders (created_at DESC);

-- Lookup by order_number (already UNIQUE, extra index for partial scans)
CREATE INDEX idx_orders_order_number
    ON orders (order_number);

-- Combined: customer orders sorted newest-first (v. common query pattern)
CREATE INDEX idx_orders_user_id_created_at
    ON orders (user_id, created_at DESC);

-- Admin: filter by status + date range
CREATE INDEX idx_orders_status_created_at
    ON orders (status, created_at DESC);

-- Scheduled jobs: find undelivered orders past estimated_delivery_at
CREATE INDEX idx_orders_estimated_delivery
    ON orders (estimated_delivery_at)
    WHERE status NOT IN ('DELIVERED', 'CANCELLED', 'REFUNDED');


-- ════════════════════════════════════════════════════════════
--  ORDER_ITEMS
-- ════════════════════════════════════════════════════════════

CREATE INDEX idx_order_items_order_id
    ON order_items (order_id);

-- Analytics: sales per product
CREATE INDEX idx_order_items_product_id
    ON order_items (product_id);


-- ════════════════════════════════════════════════════════════
--  PAYMENTS
-- ════════════════════════════════════════════════════════════

-- Webhook lookup: find payment by razorpay_order_id
CREATE INDEX idx_payments_razorpay_order_id
    ON payments (razorpay_order_id);

-- Lookup by Razorpay payment ID after capture
CREATE INDEX idx_payments_razorpay_payment_id
    ON payments (razorpay_payment_id)
    WHERE razorpay_payment_id IS NOT NULL;

-- Fetch all payments for an order
CREATE INDEX idx_payments_order_id
    ON payments (order_id);

-- Admin: filter by payment status
CREATE INDEX idx_payments_status
    ON payments (status);

-- Admin: payment status + date
CREATE INDEX idx_payments_status_created_at
    ON payments (status, created_at DESC);

-- User payment history
CREATE INDEX idx_payments_user_id
    ON payments (user_id);


-- ════════════════════════════════════════════════════════════
--  REFRESH_TOKENS
-- ════════════════════════════════════════════════════════════

CREATE INDEX idx_refresh_tokens_user_id
    ON refresh_tokens (user_id);

-- Cleanup job: find expired tokens
CREATE INDEX idx_refresh_tokens_expires_at
    ON refresh_tokens (expires_at)
    WHERE is_revoked = FALSE;


-- ════════════════════════════════════════════════════════════
--  SUPPORT_TICKETS
-- ════════════════════════════════════════════════════════════

-- Customer: list my tickets
CREATE INDEX idx_support_tickets_user_id
    ON support_tickets (user_id);

-- Admin: filter by status
CREATE INDEX idx_support_tickets_status
    ON support_tickets (status);

-- Admin: filter by priority
CREATE INDEX idx_support_tickets_priority
    ON support_tickets (priority);

-- Admin: combined status + priority dashboard
CREATE INDEX idx_support_tickets_status_priority
    ON support_tickets (status, priority DESC);

-- Agent: tickets assigned to me
CREATE INDEX idx_support_tickets_assigned_to
    ON support_tickets (assigned_to)
    WHERE assigned_to IS NOT NULL;

-- Lookup by order
CREATE INDEX idx_support_tickets_order_id
    ON support_tickets (order_id)
    WHERE order_id IS NOT NULL;

-- Admin: date range queries
CREATE INDEX idx_support_tickets_created_at
    ON support_tickets (created_at DESC);


-- ════════════════════════════════════════════════════════════
--  SUPPORT_MESSAGES
-- ════════════════════════════════════════════════════════════

CREATE INDEX idx_support_messages_ticket_id
    ON support_messages (ticket_id, created_at ASC);

-- Filter public messages (exclude internal notes for customer view)
CREATE INDEX idx_support_messages_public
    ON support_messages (ticket_id)
    WHERE is_internal = FALSE;


-- ════════════════════════════════════════════════════════════
--  COUPONS
-- ════════════════════════════════════════════════════════════

-- Coupon validation at checkout (code already UNIQUE)
CREATE INDEX idx_coupons_active_code
    ON coupons (code)
    WHERE is_active = TRUE AND (expires_at IS NULL OR expires_at > NOW());

CREATE INDEX idx_coupons_is_active
    ON coupons (is_active);

CREATE INDEX idx_coupons_expires_at
    ON coupons (expires_at)
    WHERE is_active = TRUE;


-- ════════════════════════════════════════════════════════════
--  NOTIFICATIONS
-- ════════════════════════════════════════════════════════════

-- Customer: fetch my unread notifications (very hot path)
CREATE INDEX idx_notifications_user_id_unread
    ON notifications (user_id, created_at DESC)
    WHERE is_read = FALSE;

-- Customer: all notifications sorted newest-first
CREATE INDEX idx_notifications_user_id_created_at
    ON notifications (user_id, created_at DESC);

-- Admin: filter by type
CREATE INDEX idx_notifications_type
    ON notifications (type);

-- Cleanup: delete old read notifications
CREATE INDEX idx_notifications_is_read_created_at
    ON notifications (is_read, created_at)
    WHERE is_read = TRUE;


-- ════════════════════════════════════════════════════════════
--  EMAIL_LOGS
-- ════════════════════════════════════════════════════════════

CREATE INDEX idx_email_logs_user_id
    ON email_logs (user_id)
    WHERE user_id IS NOT NULL;

CREATE INDEX idx_email_logs_recipient_email
    ON email_logs (recipient_email);

CREATE INDEX idx_email_logs_status
    ON email_logs (status);

CREATE INDEX idx_email_logs_resend_message_id
    ON email_logs (resend_message_id)
    WHERE resend_message_id IS NOT NULL;


-- ════════════════════════════════════════════════════════════
--  AUDIT_LOGS  (partitioned table — indexes on parent)
-- ════════════════════════════════════════════════════════════

-- All queries below are automatically applied to every partition

CREATE INDEX idx_audit_logs_user_id
    ON audit_logs (user_id, created_at DESC);

CREATE INDEX idx_audit_logs_action
    ON audit_logs (action, created_at DESC);

CREATE INDEX idx_audit_logs_entity
    ON audit_logs (entity_type, entity_id, created_at DESC);

-- Admin: date range scans (partition pruning will kick in)
CREATE INDEX idx_audit_logs_created_at
    ON audit_logs (created_at DESC);

-- Compliance: all actions by a user on a specific entity
CREATE INDEX idx_audit_logs_user_entity
    ON audit_logs (user_id, entity_type, entity_id);


-- ════════════════════════════════════════════════════════════
--  USER_SESSIONS
-- ════════════════════════════════════════════════════════════

CREATE INDEX idx_user_sessions_user_id
    ON user_sessions (user_id);

-- Active sessions for a user (e.g. "logged-in devices" view)
CREATE INDEX idx_user_sessions_user_active
    ON user_sessions (user_id, last_active_at DESC)
    WHERE is_active = TRUE;

-- Cleanup expired sessions
CREATE INDEX idx_user_sessions_expires_at
    ON user_sessions (expires_at)
    WHERE is_active = TRUE;
