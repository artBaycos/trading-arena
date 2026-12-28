CREATE TABLE trading_rounds (
    id UUID PRIMARY KEY,
    scheduled_at TIMESTAMP WITH TIME ZONE NOT NULL,
    next_attempt_at TIMESTAMP WITH TIME ZONE NOT NULL,
    started_at TIMESTAMP WITH TIME ZONE,
    finished_at TIMESTAMP WITH TIME ZONE,
    status VARCHAR(32) NOT NULL,
    active_slot SMALLINT DEFAULT 1,
    CONSTRAINT uk_trading_round_active UNIQUE (active_slot),
    attempt_count INTEGER NOT NULL DEFAULT 0,
    snapshot_payload TEXT,
    last_error VARCHAR(1000),
    CONSTRAINT ck_trading_round_status CHECK (status IN (
        'SCHEDULED', 'RUNNING', 'RETRY_WAIT', 'BLOCKED',
        'COMPLETED', 'COMPLETED_WITH_ERRORS', 'PARTIAL', 'EXPIRED'
    )),
    CONSTRAINT ck_trading_round_finished CHECK (
        (finished_at IS NULL AND active_slot IS NOT NULL AND active_slot = 1 AND status IN ('SCHEDULED', 'RUNNING', 'RETRY_WAIT', 'BLOCKED'))
        OR
        (finished_at IS NOT NULL AND active_slot IS NULL AND status IN ('COMPLETED', 'COMPLETED_WITH_ERRORS', 'PARTIAL', 'EXPIRED'))
    ),
    CONSTRAINT ck_trading_round_attempt_count CHECK (attempt_count >= 0)
);

CREATE INDEX idx_trading_round_scheduled ON trading_rounds (scheduled_at);
