-- Phase 9: Platform-wide finance & settlement layer.
-- Single source of truth for payments, orders, invoices, settlements, wallets, payouts.

-- Extend coupons for platform/partner scope, limits, referrals
ALTER TABLE coupons ADD COLUMN IF NOT EXISTS partner_id UUID REFERENCES partners(id) ON DELETE SET NULL;
ALTER TABLE coupons ADD COLUMN IF NOT EXISTS scope VARCHAR(20) NOT NULL DEFAULT 'PLATFORM';
ALTER TABLE coupons ADD COLUMN IF NOT EXISTS usage_limit INTEGER;
ALTER TABLE coupons ADD COLUMN IF NOT EXISTS usage_count INTEGER NOT NULL DEFAULT 0;
ALTER TABLE coupons ADD COLUMN IF NOT EXISTS referral_user_id UUID;
ALTER TABLE coupons ADD COLUMN IF NOT EXISTS vertical VARCHAR(20);
CREATE INDEX IF NOT EXISTS idx_coupons_partner ON coupons(partner_id);
CREATE INDEX IF NOT EXISTS idx_coupons_scope ON coupons(scope, active);

-- Promotional campaigns
CREATE TABLE IF NOT EXISTS finance_promotions (
    id UUID PRIMARY KEY,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    promotion_type VARCHAR(30) NOT NULL DEFAULT 'DISCOUNT',
    percent_off NUMERIC(5,2),
    flat_off NUMERIC(14,2),
    max_discount NUMERIC(14,2),
    min_subtotal NUMERIC(14,2),
    valid_from DATE,
    valid_until DATE,
    featured BOOLEAN NOT NULL DEFAULT FALSE,
    seasonal BOOLEAN NOT NULL DEFAULT FALSE,
    vertical VARCHAR(20),
    usage_limit INTEGER,
    usage_count INTEGER NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);

-- Orders (one per booking across all verticals)
CREATE TABLE IF NOT EXISTS finance_orders (
    id UUID PRIMARY KEY,
    order_number VARCHAR(32) NOT NULL UNIQUE,
    entity_type VARCHAR(20) NOT NULL,
    booking_id UUID NOT NULL,
    user_id UUID NOT NULL,
    partner_id UUID NOT NULL,
    currency VARCHAR(8) NOT NULL DEFAULT 'INR',
    subtotal NUMERIC(14,2) NOT NULL DEFAULT 0,
    coupon_code VARCHAR(64),
    coupon_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    platform_fee NUMERIC(14,2) NOT NULL DEFAULT 0,
    tax_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    total_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    gst_percent NUMERIC(6,2) NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    description VARCHAR(512),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ,
    CONSTRAINT uq_finance_orders_booking UNIQUE (entity_type, booking_id)
);
CREATE INDEX IF NOT EXISTS idx_finance_orders_user ON finance_orders(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_finance_orders_partner ON finance_orders(partner_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_finance_orders_status ON finance_orders(status);

CREATE TABLE IF NOT EXISTS finance_order_items (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES finance_orders(id) ON DELETE CASCADE,
    label VARCHAR(255) NOT NULL,
    quantity INTEGER NOT NULL DEFAULT 1,
    unit_price NUMERIC(14,2) NOT NULL DEFAULT 0,
    amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    item_type VARCHAR(30) NOT NULL DEFAULT 'LINE_ITEM',
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_finance_order_items_order ON finance_order_items(order_id);

-- Payments
CREATE TABLE IF NOT EXISTS finance_payments (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES finance_orders(id) ON DELETE CASCADE,
    user_id UUID NOT NULL,
    provider VARCHAR(20) NOT NULL DEFAULT 'MOCK',
    provider_payment_id VARCHAR(255),
    provider_order_id VARCHAR(255),
    amount NUMERIC(14,2) NOT NULL,
    currency VARCHAR(8) NOT NULL DEFAULT 'INR',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    payment_method VARCHAR(30),
    idempotency_key VARCHAR(128) UNIQUE,
    authorized_at TIMESTAMPTZ,
    captured_at TIMESTAMPTZ,
    failed_at TIMESTAMPTZ,
    failure_reason VARCHAR(512),
    refunded_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    metadata_json TEXT,
    retry_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_finance_payments_order ON finance_payments(order_id);
CREATE INDEX IF NOT EXISTS idx_finance_payments_user ON finance_payments(user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_finance_payments_status ON finance_payments(status);
CREATE INDEX IF NOT EXISTS idx_finance_payments_provider ON finance_payments(provider, provider_payment_id);

-- Invoices
CREATE TABLE IF NOT EXISTS finance_invoices (
    id UUID PRIMARY KEY,
    invoice_number VARCHAR(32) NOT NULL UNIQUE,
    order_id UUID NOT NULL REFERENCES finance_orders(id) ON DELETE CASCADE,
    user_id UUID NOT NULL,
    partner_id UUID NOT NULL,
    currency VARCHAR(8) NOT NULL DEFAULT 'INR',
    subtotal NUMERIC(14,2) NOT NULL DEFAULT 0,
    coupon_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    platform_fee NUMERIC(14,2) NOT NULL DEFAULT 0,
    tax_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    total_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    gst_number VARCHAR(64),
    gst_percent NUMERIC(6,2) NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'ISSUED',
    pdf_content TEXT,
    issued_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_finance_invoices_order ON finance_invoices(order_id);
CREATE INDEX IF NOT EXISTS idx_finance_invoices_user ON finance_invoices(user_id, issued_at DESC);

-- Partner wallets
CREATE TABLE IF NOT EXISTS partner_wallets (
    id UUID PRIMARY KEY,
    partner_id UUID NOT NULL UNIQUE REFERENCES partners(id) ON DELETE CASCADE,
    currency VARCHAR(8) NOT NULL DEFAULT 'INR',
    pending_balance NUMERIC(14,2) NOT NULL DEFAULT 0,
    available_balance NUMERIC(14,2) NOT NULL DEFAULT 0,
    withdrawable_balance NUMERIC(14,2) NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_partner_wallets_partner ON partner_wallets(partner_id);

CREATE TABLE IF NOT EXISTS wallet_transactions (
    id UUID PRIMARY KEY,
    wallet_id UUID NOT NULL REFERENCES partner_wallets(id) ON DELETE CASCADE,
    partner_id UUID NOT NULL,
    order_id UUID REFERENCES finance_orders(id),
    settlement_id UUID,
    payout_id UUID,
    type VARCHAR(30) NOT NULL,
    amount NUMERIC(14,2) NOT NULL,
    currency VARCHAR(8) NOT NULL DEFAULT 'INR',
    balance_after NUMERIC(14,2) NOT NULL DEFAULT 0,
    description VARCHAR(512),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_wallet_tx_wallet ON wallet_transactions(wallet_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_wallet_tx_partner ON wallet_transactions(partner_id, created_at DESC);

-- Settlements
CREATE TABLE IF NOT EXISTS finance_settlements (
    id UUID PRIMARY KEY,
    settlement_number VARCHAR(32) NOT NULL UNIQUE,
    partner_id UUID NOT NULL REFERENCES partners(id) ON DELETE CASCADE,
    order_id UUID NOT NULL REFERENCES finance_orders(id),
    payment_id UUID REFERENCES finance_payments(id),
    currency VARCHAR(8) NOT NULL DEFAULT 'INR',
    gross_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    platform_fee NUMERIC(14,2) NOT NULL DEFAULT 0,
    commission_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    tax_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    partner_earnings NUMERIC(14,2) NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    scheduled_at TIMESTAMPTZ,
    paid_at TIMESTAMPTZ,
    hold_reason VARCHAR(512),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_finance_settlements_partner ON finance_settlements(partner_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_finance_settlements_status ON finance_settlements(status);
CREATE INDEX IF NOT EXISTS idx_finance_settlements_order ON finance_settlements(order_id);

-- Payout requests (extends legacy payouts concept)
CREATE TABLE IF NOT EXISTS finance_payout_requests (
    id UUID PRIMARY KEY,
    partner_id UUID NOT NULL REFERENCES partners(id) ON DELETE CASCADE,
    wallet_id UUID NOT NULL REFERENCES partner_wallets(id),
    amount NUMERIC(14,2) NOT NULL,
    currency VARCHAR(8) NOT NULL DEFAULT 'INR',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    bank_reference VARCHAR(128),
    approved_by UUID,
    approved_at TIMESTAMPTZ,
    processed_at TIMESTAMPTZ,
    failure_reason VARCHAR(512),
    auto_payout BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_finance_payout_requests_partner ON finance_payout_requests(partner_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_finance_payout_requests_status ON finance_payout_requests(status);

-- Webhook events (idempotent processing)
CREATE TABLE IF NOT EXISTS finance_webhook_events (
    id UUID PRIMARY KEY,
    provider VARCHAR(20) NOT NULL,
    event_id VARCHAR(255) NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    payload_json TEXT NOT NULL,
    signature VARCHAR(512),
    verified BOOLEAN NOT NULL DEFAULT FALSE,
    processed BOOLEAN NOT NULL DEFAULT FALSE,
    processed_at TIMESTAMPTZ,
    retry_count INTEGER NOT NULL DEFAULT 0,
    error_message VARCHAR(1024),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ,
    CONSTRAINT uq_finance_webhook_provider_event UNIQUE (provider, event_id)
);
CREATE INDEX IF NOT EXISTS idx_finance_webhook_unprocessed ON finance_webhook_events(processed, created_at);

-- Audit log
CREATE TABLE IF NOT EXISTS finance_audit_logs (
    id UUID PRIMARY KEY,
    actor_id UUID,
    actor_role VARCHAR(30),
    action VARCHAR(64) NOT NULL,
    entity_type VARCHAR(30),
    entity_id UUID,
    details_json TEXT,
    ip_address VARCHAR(64),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_finance_audit_entity ON finance_audit_logs(entity_type, entity_id);
CREATE INDEX IF NOT EXISTS idx_finance_audit_created ON finance_audit_logs(created_at DESC);

-- Link platform refunds to finance payments
ALTER TABLE platform_refunds ADD COLUMN IF NOT EXISTS finance_payment_id UUID;
ALTER TABLE platform_refunds ADD COLUMN IF NOT EXISTS provider_refund_id VARCHAR(255);
ALTER TABLE platform_refunds ADD COLUMN IF NOT EXISTS disbursed_at TIMESTAMPTZ;
