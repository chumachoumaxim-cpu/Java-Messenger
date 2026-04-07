-- ============================================================
-- V1 — Initial schema
-- ============================================================

CREATE TABLE IF NOT EXISTS users (
    id            BIGSERIAL       PRIMARY KEY,
    uuid          UUID            NOT NULL UNIQUE,
    login         VARCHAR(50)     NOT NULL UNIQUE,
    user_email    VARCHAR(255)    UNIQUE,
    display_name  VARCHAR(255)    NOT NULL,
    password_hash VARCHAR(255)    NOT NULL,
    public_key    TEXT,
    created_at    TIMESTAMP       NOT NULL DEFAULT now(),
    updated_at    TIMESTAMP       NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_users_uuid ON users (uuid);


CREATE TABLE IF NOT EXISTS chats (
    id         BIGSERIAL    PRIMARY KEY,
    chat_type  VARCHAR(20)  NOT NULL,
    title      VARCHAR(255),
    created_at TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at TIMESTAMP    NOT NULL DEFAULT now()
);


CREATE TABLE IF NOT EXISTS chat_participants (
    id         BIGSERIAL   PRIMARY KEY,
    chat_id    BIGINT      NOT NULL REFERENCES chats (id) ON DELETE CASCADE,
    user_id    BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role       VARCHAR(20) NOT NULL,
    joined_at  TIMESTAMP   NOT NULL DEFAULT now(),
    created_at TIMESTAMP   NOT NULL DEFAULT now(),
    updated_at TIMESTAMP   NOT NULL DEFAULT now(),
    CONSTRAINT uk_chat_participants_chat_user UNIQUE (chat_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_participants_chat ON chat_participants (chat_id);
CREATE INDEX IF NOT EXISTS idx_participants_user ON chat_participants (user_id);


CREATE TABLE IF NOT EXISTS messages (
    id         BIGSERIAL     PRIMARY KEY,
    chat_id    BIGINT        NOT NULL REFERENCES chats (id) ON DELETE CASCADE,
    sender_id  BIGINT        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    content    VARCHAR(4096) NOT NULL,
    type       VARCHAR(20)   NOT NULL DEFAULT 'TEXT',
    created_at TIMESTAMP     NOT NULL DEFAULT now(),
    updated_at TIMESTAMP     NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_messages_chat_id   ON messages (chat_id);
CREATE INDEX IF NOT EXISTS idx_messages_sender_id ON messages (sender_id);


CREATE TABLE IF NOT EXISTS refresh_tokens (
    id         BIGSERIAL    PRIMARY KEY,
    token      VARCHAR(512) NOT NULL UNIQUE,
    user_id    BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    expires_at TIMESTAMP    NOT NULL,
    revoked    BOOLEAN      NOT NULL DEFAULT false,
    created_at TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at TIMESTAMP    NOT NULL DEFAULT now()
);
