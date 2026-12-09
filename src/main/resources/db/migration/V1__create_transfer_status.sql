-- Read model of transfer status, built from transfer events.
CREATE TABLE transfer_status (
    id         VARCHAR(64)    PRIMARY KEY,
    status     VARCHAR(16)    NOT NULL CHECK (status IN ('CREATED', 'COMPLETED', 'FAILED')),
    amount     NUMERIC(19, 4) NOT NULL,
    currency   CHAR(3)        NOT NULL,
    version    BIGINT         NOT NULL,
    updated_at TIMESTAMPTZ    NOT NULL
);

-- Supports GET /transfers?status=...: filter by status, newest first, id as tie-breaker.
CREATE INDEX idx_transfer_status_status_updated_at ON transfer_status (status, updated_at DESC, id);
