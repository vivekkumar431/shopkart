
CREATE TABLE store_settings (
    id BIGINT NOT NULL AUTO_INCREMENT,

    setting_key VARCHAR(100) NOT NULL,

    setting_value VARCHAR(500) NOT NULL,

    created_at TIMESTAMP NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMP NOT NULL
        DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (id),

    CONSTRAINT uk_store_setting_key
        UNIQUE (setting_key)
);

INSERT INTO store_settings
    (setting_key, setting_value)
VALUES
    ('store_name', 'ShopKart'),
    ('currency', 'INR'),
    ('country', 'India'),
    ('store_status', 'ACTIVE');
