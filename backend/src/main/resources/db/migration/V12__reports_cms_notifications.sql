
-- =========================================================
-- PHASE 10: REPORTS, CMS, NOTIFICATIONS AND SUPPORT
-- =========================================================


-- =========================================================
-- 1. BANNERS
-- =========================================================

CREATE TABLE IF NOT EXISTS banners (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(200) NOT NULL,
    subtitle VARCHAR(500),
    image_url VARCHAR(1000) NOT NULL,
    target_url VARCHAR(500),
    button_text VARCHAR(100),
    display_order INT NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    starts_at DATETIME,
    ends_at DATETIME,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);


-- =========================================================
-- 2. CMS PAGES
-- =========================================================

CREATE TABLE IF NOT EXISTS cms_pages (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(200) NOT NULL,
    slug VARCHAR(200) NOT NULL UNIQUE,
    content LONGTEXT NOT NULL,
    meta_title VARCHAR(200),
    meta_description VARCHAR(500),
    published BOOLEAN NOT NULL DEFAULT FALSE,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP
);


-- =========================================================
-- 3. USER NOTIFICATIONS
-- =========================================================

CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    message VARCHAR(2000) NOT NULL,
    type VARCHAR(50) NOT NULL,
    read_at DATETIME,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (user_id)
        REFERENCES users(id),

    INDEX idx_notification_user (
        user_id,
        read_at,
        id
    )
);


-- =========================================================
-- 4. NOTIFICATION EMAIL QUEUE
-- =========================================================

CREATE TABLE IF NOT EXISTS notification_email_queue (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    recipient VARCHAR(255) NOT NULL,
    subject VARCHAR(200) NOT NULL,
    body TEXT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    attempts INT NOT NULL DEFAULT 0,
    next_attempt_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    INDEX idx_email_queue (
        status,
        next_attempt_at
    )
);


-- =========================================================
-- 5. SUPPORT TICKETS
-- =========================================================

CREATE TABLE IF NOT EXISTS support_tickets (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    order_id BIGINT,
    subject VARCHAR(200) NOT NULL,
    category VARCHAR(50) NOT NULL,
    priority VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (user_id)
        REFERENCES users(id),

    FOREIGN KEY (order_id)
        REFERENCES orders(id),

    INDEX idx_ticket_user (user_id),

    INDEX idx_ticket_status (status)
);


-- =========================================================
-- 6. SUPPORT TICKET MESSAGES
-- =========================================================

CREATE TABLE IF NOT EXISTS support_ticket_messages (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    ticket_id BIGINT NOT NULL,
    sender_id BIGINT NOT NULL,
    message TEXT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (ticket_id)
        REFERENCES support_tickets(id),

    FOREIGN KEY (sender_id)
        REFERENCES users(id)
);


-- =========================================================
-- 7. PAYMENT RECONCILIATION
-- =========================================================

CREATE TABLE IF NOT EXISTS payment_reconciliation (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    local_payment_id BIGINT NOT NULL,
    gateway_payment_id VARCHAR(150),
    local_amount DECIMAL(12, 2),
    gateway_amount DECIMAL(12, 2),
    local_status VARCHAR(50),
    gateway_status VARCHAR(50),
    result VARCHAR(30) NOT NULL,
    remarks VARCHAR(1000),
    checked_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    INDEX idx_reconciliation_result (result),

    INDEX idx_reconciliation_payment (local_payment_id)
);


-- =========================================================
-- 8. COUPON RESERVATIONS
-- =========================================================

CREATE TABLE IF NOT EXISTS coupon_reservations (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    coupon_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    order_id BIGINT NOT NULL UNIQUE,
    discount_amount DECIMAL(12, 2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'RESERVED',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (coupon_id)
        REFERENCES coupons(id),

    FOREIGN KEY (user_id)
        REFERENCES users(id),

    FOREIGN KEY (order_id)
        REFERENCES orders(id),

    CHECK (
        status IN (
            'RESERVED',
            'REDEEMED',
            'RELEASED'
        )
    ),

    INDEX idx_coupon_reservation (
        coupon_id,
        status
    )
);


-- =========================================================
-- 9. PHASE 10 PERMISSIONS
-- =========================================================

INSERT IGNORE INTO permissions (name)
VALUES
    ('REPORT_READ'),
    ('REPORT_EXPORT'),
    ('GST_REPORT_READ'),
    ('PAYMENT_RECONCILE'),
    ('CMS_READ'),
    ('CMS_MANAGE'),
    ('BANNER_MANAGE'),
    ('SUPPORT_READ'),
    ('SUPPORT_MANAGE');


-- =========================================================
-- 10. ASSIGN ALL PERMISSIONS TO ADMIN ROLE
-- =========================================================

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


-- =========================================================
-- 11. DEFAULT CMS PAGES
-- =========================================================

INSERT IGNORE INTO cms_pages (
    title,
    slug,
    content,
    published
)
VALUES
    (
        'About Us',
        'about-us',
        'Welcome to ShopKart.',
        TRUE
    ),
    (
        'Privacy Policy',
        'privacy-policy',
        'Draft policy.',
        FALSE
    ),
    (
        'Terms and Conditions',
        'terms-and-conditions',
        'Draft terms.',
        FALSE
    ),
    (
        'Return Policy',
        'return-policy',
        'Draft return policy.',
        FALSE
    );


-- =========================================================
-- END OF PHASE 10 MIGRATION
-- =========================================================
