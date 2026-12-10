-- V1: initial schema for the TVTI Library Management System (17 tables).
-- Rules (CLAUDE.md section 7): BIGSERIAL ids, TIMESTAMPTZ in UTC, money NUMERIC(10,2) ETB,
-- enums as VARCHAR + CHECK. Never edit this file once applied; add a new migration instead.

-- Trigram search on book titles. pg_trgm is a "trusted" extension (PG 13+), so the
-- database owner can create it in prod without superuser rights.
CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- ---------------------------------------------------------------- people and access

CREATE TABLE users (
    id                    BIGSERIAL PRIMARY KEY,
    full_name             VARCHAR(120) NOT NULL,
    email                 VARCHAR(150) NOT NULL UNIQUE,
    password_hash         VARCHAR(255) NOT NULL,
    role                  VARCHAR(20)  NOT NULL CHECK (role IN ('ADMIN', 'LIBRARIAN')),
    is_active             BOOLEAN      NOT NULL DEFAULT TRUE,
    failed_login_attempts SMALLINT     NOT NULL DEFAULT 0 CHECK (failed_login_attempts >= 0),
    locked_until          TIMESTAMPTZ,
    last_login_at         TIMESTAMPTZ,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE members (
    id           BIGSERIAL PRIMARY KEY,
    member_code  VARCHAR(30)  NOT NULL UNIQUE,
    full_name    VARCHAR(120) NOT NULL,
    member_type  VARCHAR(20)  NOT NULL CHECK (member_type IN ('TRAINEE', 'TRAINER', 'STAFF')),
    department   VARCHAR(80),
    phone        VARCHAR(20),
    email        VARCHAR(150),
    status       VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'SUSPENDED')),
    max_loans    SMALLINT     NOT NULL CHECK (max_loans >= 0),
    valid_until  DATE         NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- ---------------------------------------------------------------- catalog

CREATE TABLE categories (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(80) NOT NULL UNIQUE,
    parent_id   BIGINT REFERENCES categories (id),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE authors (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(120) NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_authors_name ON authors (name);

CREATE TABLE books (
    id              BIGSERIAL PRIMARY KEY,
    isbn            VARCHAR(20) UNIQUE,              -- NULL allowed: some old books have none
    title           VARCHAR(255) NOT NULL,
    subtitle        VARCHAR(255),
    publisher       VARCHAR(120),
    publish_year    SMALLINT CHECK (publish_year BETWEEN 1400 AND 2200),
    edition         VARCHAR(30),
    language        VARCHAR(30),
    category_id     BIGINT REFERENCES categories (id),
    shelf_location  VARCHAR(30),
    description     TEXT,
    cover_url       VARCHAR(255),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_books_title_trgm ON books USING gin (title gin_trgm_ops);
CREATE INDEX idx_books_category ON books (category_id);

CREATE TABLE book_authors (
    book_id    BIGINT NOT NULL REFERENCES books (id) ON DELETE CASCADE,
    author_id  BIGINT NOT NULL REFERENCES authors (id),
    PRIMARY KEY (book_id, author_id)
);
CREATE INDEX idx_book_authors_author ON book_authors (author_id);

CREATE TABLE book_copies (
    id           BIGSERIAL PRIMARY KEY,
    book_id      BIGINT      NOT NULL REFERENCES books (id) ON DELETE CASCADE,
    barcode      VARCHAR(40) NOT NULL UNIQUE,        -- the UNIQUE constraint is the barcode index
    status       VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE'
                 CHECK (status IN ('AVAILABLE', 'BORROWED', 'RESERVED', 'LOST', 'DAMAGED', 'REMOVED')),
    condition    VARCHAR(20) NOT NULL DEFAULT 'GOOD' CHECK (condition IN ('NEW', 'GOOD', 'WORN')),
    acquired_on  DATE,
    price_etb    NUMERIC(10, 2) CHECK (price_etb >= 0),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_book_copies_book ON book_copies (book_id);

-- ---------------------------------------------------------------- circulation

CREATE TABLE loans (
    id           BIGSERIAL PRIMARY KEY,
    copy_id      BIGINT      NOT NULL REFERENCES book_copies (id),
    member_id    BIGINT      NOT NULL REFERENCES members (id),
    issued_by    BIGINT      NOT NULL REFERENCES users (id),
    issued_at    TIMESTAMPTZ NOT NULL,
    due_at       TIMESTAMPTZ NOT NULL,
    returned_at  TIMESTAMPTZ,                         -- NULL = still out
    received_by  BIGINT REFERENCES users (id),
    renew_count  SMALLINT    NOT NULL DEFAULT 0 CHECK (renew_count >= 0),
    status       VARCHAR(20) NOT NULL DEFAULT 'ACTIVE'
                 CHECK (status IN ('ACTIVE', 'OVERDUE', 'RETURNED', 'LOST')),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (due_at > issued_at)
);
-- At most one open loan per copy.
CREATE UNIQUE INDEX uq_loans_open_copy ON loans (copy_id) WHERE returned_at IS NULL;
CREATE INDEX idx_loans_member_status ON loans (member_id, status);
CREATE INDEX idx_loans_due_open ON loans (due_at) WHERE returned_at IS NULL;

-- v2 only (hold queue); created now so the schema matches the design.
CREATE TABLE reservations (
    id          BIGSERIAL PRIMARY KEY,
    book_id     BIGINT      NOT NULL REFERENCES books (id),
    member_id   BIGINT      NOT NULL REFERENCES members (id),
    status      VARCHAR(20) NOT NULL DEFAULT 'WAITING'
                CHECK (status IN ('WAITING', 'READY', 'COLLECTED', 'EXPIRED', 'CANCELLED')),
    expires_at  TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_reservations_book_status ON reservations (book_id, status);

CREATE TABLE fines (
    id          BIGSERIAL PRIMARY KEY,
    loan_id     BIGINT         NOT NULL REFERENCES loans (id),
    member_id   BIGINT         NOT NULL REFERENCES members (id),
    reason      VARCHAR(20)    NOT NULL CHECK (reason IN ('LATE', 'LOST', 'DAMAGED')),
    amount_etb  NUMERIC(10, 2) NOT NULL CHECK (amount_etb >= 0),
    status      VARCHAR(20)    NOT NULL DEFAULT 'UNPAID' CHECK (status IN ('UNPAID', 'PAID', 'WAIVED')),
    handled_by  BIGINT REFERENCES users (id),
    paid_at     TIMESTAMPTZ,
    created_at  TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ    NOT NULL DEFAULT now()
);
CREATE INDEX idx_fines_member_status ON fines (member_id, status);
CREATE INDEX idx_fines_loan ON fines (loan_id);

-- ---------------------------------------------------------------- occupancy and system

CREATE TABLE devices (
    id            BIGSERIAL PRIMARY KEY,
    name          VARCHAR(60)  NOT NULL,
    type          VARCHAR(20)  NOT NULL CHECK (type IN ('CAMERA', 'DOOR_SENSOR')),
    location      VARCHAR(80),
    api_key_hash  VARCHAR(255) NOT NULL UNIQUE,      -- SHA-256 of the device key, never the key
    stream_url    VARCHAR(255),                      -- camera only; stored encrypted by the app
    last_seen_at  TIMESTAMPTZ,
    is_active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE zones (
    id             BIGSERIAL PRIMARY KEY,
    name           VARCHAR(60) NOT NULL,
    seat_capacity  SMALLINT    NOT NULL CHECK (seat_capacity >= 0),
    camera_id      BIGINT REFERENCES devices (id),
    polygon        JSONB,                             -- [[x,y],...] on the camera image
    display_order  SMALLINT    NOT NULL DEFAULT 0,
    is_active      BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE door_events (
    id           BIGSERIAL PRIMARY KEY,
    device_id    BIGINT      NOT NULL REFERENCES devices (id),
    direction    VARCHAR(3)  NOT NULL CHECK (direction IN ('IN', 'OUT')),
    occurred_at  TIMESTAMPTZ NOT NULL,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_door_events_occurred ON door_events (occurred_at);

CREATE TABLE zone_snapshots (
    id            BIGSERIAL PRIMARY KEY,
    zone_id       BIGINT      NOT NULL REFERENCES zones (id),
    people_count  SMALLINT    NOT NULL CHECK (people_count >= 0),  -- a number only, never an image
    captured_at   TIMESTAMPTZ NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_zone_snapshots_zone_captured ON zone_snapshots (zone_id, captured_at);

CREATE TABLE occupancy_hourly (
    id          BIGSERIAL PRIMARY KEY,
    hour_start  TIMESTAMPTZ   NOT NULL,
    zone_id     BIGINT REFERENCES zones (id),         -- NULL = whole library
    avg_count   NUMERIC(6, 2) NOT NULL DEFAULT 0,
    peak_count  SMALLINT      NOT NULL DEFAULT 0,
    entries     INT           NOT NULL DEFAULT 0,
    exits       INT           NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    -- one row per hour per zone, and one per hour for the whole library (NULL zone)
    UNIQUE NULLS NOT DISTINCT (hour_start, zone_id)
);

CREATE TABLE settings (
    key         VARCHAR(60)  PRIMARY KEY,
    value       VARCHAR(255) NOT NULL,
    updated_by  BIGINT REFERENCES users (id),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Insert-only: the app has no update or delete path for this table.
CREATE TABLE audit_logs (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT REFERENCES users (id),        -- NULL = system job
    action      VARCHAR(40) NOT NULL,
    entity      VARCHAR(40),
    entity_id   BIGINT,
    details     JSONB,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_audit_logs_created ON audit_logs (created_at);
CREATE INDEX idx_audit_logs_entity ON audit_logs (entity, entity_id);
