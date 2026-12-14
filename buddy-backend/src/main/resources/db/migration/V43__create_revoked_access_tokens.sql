CREATE TABLE revoked_access_tokens (
    token_id VARCHAR(36) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    CONSTRAINT pk_revoked_access_tokens PRIMARY KEY (token_id),
    INDEX idx_revoked_access_tokens_expires_at (expires_at)
);
