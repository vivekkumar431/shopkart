ALTER TABLE users
ADD COLUMN token_version BIGINT NOT NULL DEFAULT 0;

CREATE TABLE account_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    user_id BIGINT NOT NULL,

    token_hash VARCHAR(64) NOT NULL UNIQUE,

    token_type VARCHAR(30) NOT NULL,

    expires_at TIMESTAMP NOT NULL,

    used BOOLEAN NOT NULL DEFAULT FALSE,

    created_at TIMESTAMP NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_account_token_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE,

    INDEX idx_account_token_user_type
        (user_id, token_type),

    INDEX idx_account_token_expiry
        (expires_at)
);

ALTER TABLE refresh_tokens
ADD COLUMN family_id VARCHAR(36);

UPDATE refresh_tokens
SET family_id = UUID(),
    revoked = TRUE;

ALTER TABLE refresh_tokens
MODIFY COLUMN family_id VARCHAR(36) NOT NULL;

CREATE INDEX idx_refresh_family
ON refresh_tokens(family_id);