CREATE TABLE payments (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    checkout_id CHAR(36) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,

    payment_method VARCHAR(20) NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'INR',

    razorpay_order_id VARCHAR(100) UNIQUE,
    razorpay_payment_id VARCHAR(100) UNIQUE,

    status VARCHAR(30) NOT NULL,

    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (checkout_id)
        REFERENCES checkout_sessions(id),

    FOREIGN KEY (user_id)
        REFERENCES users(id),

    CHECK (payment_method IN ('RAZORPAY', 'COD')),
    CHECK (amount >= 0),

    INDEX idx_payment_status(status, updated_at)
);

CREATE TABLE orders (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_number VARCHAR(50) NOT NULL UNIQUE,

    checkout_id CHAR(36) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    payment_id BIGINT NOT NULL UNIQUE,

    shipping_address_json JSON NOT NULL,
    billing_address_json JSON NOT NULL,

    subtotal DECIMAL(12,2) NOT NULL,
    discount DECIMAL(12,2) NOT NULL,
    gst_amount DECIMAL(12,2) NOT NULL,
    shipping_charge DECIMAL(12,2) NOT NULL,
    total_amount DECIMAL(12,2) NOT NULL,

    coupon_code VARCHAR(50),
    payment_method VARCHAR(20) NOT NULL,
    payment_status VARCHAR(30) NOT NULL,
    order_status VARCHAR(30) NOT NULL
        DEFAULT 'CONFIRMED',

    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (checkout_id)
        REFERENCES checkout_sessions(id),

    FOREIGN KEY (user_id)
        REFERENCES users(id),

    FOREIGN KEY (payment_id)
        REFERENCES payments(id),

    INDEX idx_orders_user(user_id, created_at)
);

CREATE TABLE order_items (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    variant_id BIGINT NOT NULL,

    product_name VARCHAR(255) NOT NULL,
    sku VARCHAR(100) NOT NULL,

    quantity INT NOT NULL,
    unit_price DECIMAL(12,2) NOT NULL,
    discount_amount DECIMAL(12,2) NOT NULL,
    gst_rate DECIMAL(5,2) NOT NULL,
    gst_amount DECIMAL(12,2) NOT NULL,
    line_total DECIMAL(12,2) NOT NULL,

    FOREIGN KEY (order_id)
        REFERENCES orders(id),

    FOREIGN KEY (variant_id)
        REFERENCES product_variants(id)
);

CREATE TABLE payment_events (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    event_id VARCHAR(150) NOT NULL UNIQUE,
    event_type VARCHAR(100) NOT NULL,
    payload JSON NOT NULL,

    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    attempts INT NOT NULL DEFAULT 0,

    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    processed_at TIMESTAMP NULL,

    INDEX idx_event_processing(status, created_at)
);

CREATE TABLE payment_exceptions (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    razorpay_payment_id VARCHAR(100) NOT NULL UNIQUE,
    razorpay_order_id VARCHAR(100) NOT NULL,

    amount DECIMAL(12,2) NOT NULL,
    reason VARCHAR(255) NOT NULL,

    status VARCHAR(30) NOT NULL DEFAULT 'REVIEW_REQUIRED',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);