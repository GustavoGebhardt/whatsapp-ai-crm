CREATE TABLE users (
    id              UUID PRIMARY KEY,
    email           VARCHAR(255) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    display_name    VARCHAR(120) NOT NULL,
    role            VARCHAR(20)  NOT NULL,
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL
);

CREATE TABLE agent_settings (
    id                         SMALLINT PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    business_name              VARCHAR(120) NOT NULL,
    greeting                   TEXT         NOT NULL,
    qualification_threshold    INTEGER      NOT NULL,
    max_ai_turns               INTEGER      NOT NULL,
    ai_timeout_ms              INTEGER      NOT NULL,
    ai_max_retries             INTEGER      NOT NULL,
    handoff_on_ai_failure      BOOLEAN      NOT NULL,
    updated_at                 TIMESTAMPTZ  NOT NULL
);

CREATE TABLE conversations (
    id                     UUID PRIMARY KEY,
    customer_phone         VARCHAR(32)  NOT NULL,
    customer_name          VARCHAR(120),
    channel                VARCHAR(32)  NOT NULL,
    status                 VARCHAR(32)  NOT NULL,
    ai_paused              BOOLEAN      NOT NULL DEFAULT FALSE,
    assigned_agent_id      UUID REFERENCES users (id),
    last_message_at        TIMESTAMPTZ,
    last_message_preview   VARCHAR(280),
    unread_count           INTEGER      NOT NULL DEFAULT 0,
    ai_turn_count          INTEGER      NOT NULL DEFAULT 0,
    created_at             TIMESTAMPTZ  NOT NULL,
    updated_at             TIMESTAMPTZ  NOT NULL
);

CREATE UNIQUE INDEX conversations_open_phone
    ON conversations (customer_phone)
    WHERE status <> 'RESOLVED';

CREATE INDEX conversations_last_message_at_idx ON conversations (last_message_at DESC);
CREATE INDEX conversations_status_idx ON conversations (status);

CREATE TABLE messages (
    id                    UUID PRIMARY KEY,
    conversation_id       UUID         NOT NULL REFERENCES conversations (id),
    direction             VARCHAR(8)   NOT NULL,
    sender_type           VARCHAR(16)  NOT NULL,
    sender_user_id        UUID REFERENCES users (id),
    body                  TEXT         NOT NULL,
    provider_message_id   VARCHAR(160),
    created_at            TIMESTAMPTZ  NOT NULL
);

CREATE UNIQUE INDEX messages_provider_id_uidx
    ON messages (provider_message_id)
    WHERE provider_message_id IS NOT NULL;

CREATE INDEX messages_conversation_created_idx ON messages (conversation_id, created_at);

CREATE TABLE leads (
    id                      UUID PRIMARY KEY,
    conversation_id         UUID         NOT NULL UNIQUE REFERENCES conversations (id),
    name                    VARCHAR(120),
    phone                   VARCHAR(32)  NOT NULL,
    intent                  VARCHAR(80),
    budget                  VARCHAR(80),
    timeline                VARCHAR(80),
    score                   INTEGER,
    summary                 TEXT,
    stage                   VARCHAR(32)  NOT NULL,
    qualified               BOOLEAN      NOT NULL DEFAULT FALSE,
    qualification_source    VARCHAR(32),
    created_at              TIMESTAMPTZ  NOT NULL,
    updated_at              TIMESTAMPTZ  NOT NULL
);

CREATE INDEX leads_stage_idx ON leads (stage);

CREATE TABLE webhook_receipts (
    id             UUID PRIMARY KEY,
    provider       VARCHAR(32)  NOT NULL,
    external_id    VARCHAR(160) NOT NULL,
    payload_hash   VARCHAR(64)  NOT NULL,
    received_at    TIMESTAMPTZ  NOT NULL,
    UNIQUE (provider, external_id)
);

CREATE TABLE handoff_records (
    id                UUID PRIMARY KEY,
    conversation_id   UUID         NOT NULL REFERENCES conversations (id),
    reason            VARCHAR(80)  NOT NULL,
    adapter           VARCHAR(32)  NOT NULL,
    external_ref      VARCHAR(160),
    created_at        TIMESTAMPTZ  NOT NULL
);

CREATE TABLE qualification_attempts (
    id                UUID PRIMARY KEY,
    conversation_id   UUID         NOT NULL REFERENCES conversations (id),
    provider          VARCHAR(32)  NOT NULL,
    success           BOOLEAN      NOT NULL,
    latency_ms        INTEGER,
    error_message     TEXT,
    created_at        TIMESTAMPTZ  NOT NULL
);

CREATE TABLE response_timings (
    id                   UUID PRIMARY KEY,
    conversation_id      UUID        NOT NULL REFERENCES conversations (id),
    inbound_message_id   UUID        NOT NULL REFERENCES messages (id),
    outbound_message_id  UUID        NOT NULL REFERENCES messages (id),
    response_ms          INTEGER     NOT NULL,
    created_at           TIMESTAMPTZ NOT NULL
);
