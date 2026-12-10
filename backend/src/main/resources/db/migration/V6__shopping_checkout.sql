ALTER TABLE products
ADD COLUMN gst_rate DECIMAL(5,2) NULL,
ADD CONSTRAINT chk_product_gst
CHECK (gst_rate BETWEEN 0 AND 100);

CREATE TABLE carts (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL UNIQUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    FOREIGN KEY (user_id)
        REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE cart_items (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    cart_id BIGINT NOT NULL,
    variant_id BIGINT NOT NULL,
    quantity INT NOT NULL,

    UNIQUE (cart_id, variant_id),
    CHECK (quantity BETWEEN 1 AND 10),

    FOREIGN KEY (cart_id)
        REFERENCES carts(id) ON DELETE CASCADE,

    FOREIGN KEY (variant_id)
        REFERENCES product_variants(id)
);

CREATE TABLE cart_merges (
    user_id BIGINT NOT NULL,
    merge_id VARCHAR(36) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    PRIMARY KEY (user_id, merge_id),

    FOREIGN KEY (user_id)
        REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE wishlists (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL UNIQUE,

    FOREIGN KEY (user_id)
        REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE wishlist_items (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    wishlist_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    UNIQUE (wishlist_id, product_id),

    FOREIGN KEY (wishlist_id)
        REFERENCES wishlists(id) ON DELETE CASCADE,

    FOREIGN KEY (product_id)
        REFERENCES products(id)
);

CREATE TABLE addresses (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    phone VARCHAR(15) NOT NULL,
    address_line1 VARCHAR(255) NOT NULL,
    address_line2 VARCHAR(255),
    city VARCHAR(100) NOT NULL,
    state VARCHAR(100) NOT NULL,
    postal_code VARCHAR(6) NOT NULL,
    country VARCHAR(50) NOT NULL DEFAULT 'India',
    address_type VARCHAR(20) NOT NULL DEFAULT 'HOME',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (user_id)
        REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE coupons (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    code VARCHAR(50) NOT NULL UNIQUE,
    discount_type VARCHAR(20) NOT NULL,
    discount_value DECIMAL(12,2) NOT NULL,
    min_order_amount DECIMAL(12,2) DEFAULT 0,
    max_discount DECIMAL(12,2),
    starts_at TIMESTAMP NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    active BOOLEAN DEFAULT TRUE,

    CHECK (discount_type IN ('FIXED', 'PERCENTAGE')),
    CHECK (discount_value > 0),
    CHECK (
        discount_type <> 'PERCENTAGE'
        OR discount_value <= 100
    ),
    CHECK (min_order_amount >= 0),
    CHECK (max_discount IS NULL OR max_discount >= 0),
    CHECK (expires_at > starts_at)
);

CREATE TABLE checkout_sessions (
    id CHAR(36) PRIMARY KEY,
    user_id BIGINT NOT NULL,

    shipping_address_json JSON NOT NULL,
    billing_address_json JSON NOT NULL,

    coupon_code VARCHAR(50),

    subtotal DECIMAL(12,2) NOT NULL,
    discount DECIMAL(12,2) NOT NULL,
    gst_amount DECIMAL(12,2) NOT NULL,
    shipping_charge DECIMAL(12,2) NOT NULL,
    total_amount DECIMAL(12,2) NOT NULL,

    status VARCHAR(30) NOT NULL DEFAULT 'RESERVED',

    expires_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CHECK (
        status IN (
            'RESERVED',
            'EXPIRED',
            'CANCELLED',
            'COMPLETED'
        )
    ),

    FOREIGN KEY (user_id)
        REFERENCES users(id),

    INDEX idx_checkout_expiry(status, expires_at),
    INDEX idx_checkout_user(user_id, status)
);

CREATE TABLE checkout_items (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    checkout_id CHAR(36) NOT NULL,
    variant_id BIGINT NOT NULL,

    product_name VARCHAR(255) NOT NULL,
    sku VARCHAR(100) NOT NULL,

    quantity INT NOT NULL,
    unit_price DECIMAL(12,2) NOT NULL,
    discount_amount DECIMAL(12,2) NOT NULL,
    gst_rate DECIMAL(5,2) NOT NULL,
    gst_amount DECIMAL(12,2) NOT NULL,
    line_total DECIMAL(12,2) NOT NULL,

    UNIQUE (checkout_id, variant_id),
    CHECK (quantity BETWEEN 1 AND 10),

    FOREIGN KEY (checkout_id)
        REFERENCES checkout_sessions(id),

    FOREIGN KEY (variant_id)
        REFERENCES product_variants(id)
);

CREATE TABLE inventory_reservations (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    checkout_id CHAR(36) NOT NULL,
    variant_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    expires_at TIMESTAMP NOT NULL,

    UNIQUE (checkout_id, variant_id),

    CHECK (quantity > 0),
    CHECK (
        status IN ('ACTIVE', 'RELEASED', 'CONSUMED')
    ),

    FOREIGN KEY (checkout_id)
        REFERENCES checkout_sessions(id),

    FOREIGN KEY (variant_id)
        REFERENCES product_variants(id)
);