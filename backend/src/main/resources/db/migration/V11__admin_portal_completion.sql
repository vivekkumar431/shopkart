
-- ============================================================
-- SHOPKART E-COMMERCE APPLICATION
-- Migration : V10__admin_portal.sql
-- Phase     : 9 - Admin Portal
-- Database  : MySQL
--
-- Modules:
-- 1. Coupon Management
-- 2. Coupon Usage Tracking
-- 3. Audit Logs
-- 4. Permissions
-- 5. Admin Role Permissions
-- 6. Staff Role Permissions
-- 7. Default Store Settings
-- ============================================================


-- ============================================================
-- 1. COUPONS TABLE
-- ============================================================

CREATE TABLE IF NOT EXISTS coupons (

    id BIGINT PRIMARY KEY AUTO_INCREMENT,

    code VARCHAR(50) NOT NULL UNIQUE,

    discount_type VARCHAR(20) NOT NULL,

    discount_value DECIMAL(12, 2) NOT NULL,

    minimum_order_amount DECIMAL(12, 2)
        NOT NULL DEFAULT 0,

    maximum_discount DECIMAL(12, 2),

    usage_limit INT NOT NULL DEFAULT 100,

    used_count INT NOT NULL DEFAULT 0,

    starts_at DATETIME NOT NULL,

    expires_at DATETIME NOT NULL,

    active BOOLEAN NOT NULL DEFAULT TRUE,

    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    -- Validation constraints

    CONSTRAINT chk_coupon_discount_type
        CHECK (discount_type IN ('PERCENTAGE', 'FIXED')),

    CONSTRAINT chk_coupon_discount_value
        CHECK (discount_value > 0),

    CONSTRAINT chk_coupon_usage_limit
        CHECK (usage_limit > 0),

    CONSTRAINT chk_coupon_used_count
        CHECK (used_count >= 0),

    CONSTRAINT chk_coupon_dates
        CHECK (expires_at > starts_at)

);


-- ============================================================
-- 2. COUPON USAGES TABLE
-- ============================================================

CREATE TABLE IF NOT EXISTS coupon_usages (

    id BIGINT PRIMARY KEY AUTO_INCREMENT,

    coupon_id BIGINT NOT NULL,

    user_id BIGINT NOT NULL,

    order_id BIGINT NOT NULL,

    discount_amount DECIMAL(12, 2) NOT NULL,

    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    -- Foreign key constraints

    CONSTRAINT fk_coupon_usage_coupon
        FOREIGN KEY (coupon_id)
        REFERENCES coupons(id),

    CONSTRAINT fk_coupon_usage_user
        FOREIGN KEY (user_id)
        REFERENCES users(id),

    CONSTRAINT fk_coupon_usage_order
        FOREIGN KEY (order_id)
        REFERENCES orders(id),

    -- Prevent duplicate coupon usage for the same order

    CONSTRAINT uk_coupon_usage_order
        UNIQUE (coupon_id, order_id)

);


-- ============================================================
-- 3. AUDIT LOGS TABLE
-- ============================================================

CREATE TABLE IF NOT EXISTS audit_logs (

    id BIGINT PRIMARY KEY AUTO_INCREMENT,

    actor_email VARCHAR(255) NOT NULL,

    action VARCHAR(100) NOT NULL,

    resource_type VARCHAR(100),

    resource_id VARCHAR(100),

    description VARCHAR(1000),

    ip_address VARCHAR(100),

    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    -- Indexes for faster searching

    INDEX idx_audit_actor (actor_email),

    INDEX idx_audit_created (created_at)

);


-- ============================================================
-- 4. INSERT APPLICATION PERMISSIONS
-- ============================================================

INSERT IGNORE INTO permissions (name)
VALUES

    -- Dashboard permissions
    ('DASHBOARD_READ'),

    -- Customer permissions
    ('CUSTOMER_READ'),
    ('CUSTOMER_MANAGE'),

    -- Staff and role permissions
    ('STAFF_MANAGE'),
    ('ROLE_MANAGE'),

    -- Coupon permissions
    ('COUPON_READ'),
    ('COUPON_MANAGE'),

    -- Product permissions
    ('PRODUCT_READ'),
    ('PRODUCT_CREATE'),
    ('PRODUCT_UPDATE'),
    ('PRODUCT_DELETE'),

    -- Inventory permissions
    ('INVENTORY_MANAGE'),

    -- Order permissions
    ('ORDER_READ'),
    ('ORDER_UPDATE'),

    -- Refund permissions
    ('REFUND_MANAGE'),

    -- Store settings permissions
    ('SETTINGS_READ'),
    ('SETTINGS_MANAGE'),

    -- Audit permissions
    ('AUDIT_READ');


-- ============================================================
-- 5. ASSIGN ALL PERMISSIONS TO ADMIN ROLE
-- ============================================================

INSERT IGNORE INTO role_permissions (
    role_id,
    permission_id
)

SELECT
    r.id,
    p.id

FROM roles r

CROSS JOIN permissions p

WHERE r.name = 'ROLE_ADMIN';


-- ============================================================
-- 6. ASSIGN LIMITED PERMISSIONS TO STAFF ROLE
-- ============================================================

INSERT IGNORE INTO role_permissions (
    role_id,
    permission_id
)

SELECT
    r.id,
    p.id

FROM roles r

JOIN permissions p
    ON p.name IN (
        'DASHBOARD_READ',
        'PRODUCT_READ',
        'ORDER_READ',
        'CUSTOMER_READ',
        'COUPON_READ'
    )

WHERE r.name = 'ROLE_STAFF';


-- ============================================================
-- 7. INSERT DEFAULT STORE SETTINGS
-- ============================================================

INSERT IGNORE INTO store_settings (
    setting_key,
    setting_value
)

VALUES

    -- Store contact information
    ('store_email', 'support@example.com'),
    ('store_phone', ''),
    ('store_address', ''),

    -- Tax information
    ('gst_number', ''),

    -- Shipping configuration
    ('free_shipping_minimum', '999'),
    ('shipping_charge', '49'),

    -- Return policy
    ('return_window_days', '7'),

    -- Store maintenance
    ('maintenance_mode', 'false');


-- ============================================================
-- END OF MIGRATION
-- ============================================================
