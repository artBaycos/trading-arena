CREATE TABLE agent_decisions (
    id UUID PRIMARY KEY,
    agent_id UUID NOT NULL REFERENCES agents(id),
    round_id UUID NOT NULL,
    asset_id UUID REFERENCES assets(id),
    action VARCHAR(4) NOT NULL,
    quantity NUMERIC NOT NULL,
    confidence NUMERIC NOT NULL,
    reasoning TEXT NOT NULL,
    timestamp TIMESTAMPTZ NOT NULL,

    status VARCHAR(20) NOT NULL,
    execution_error TEXT,
    trade_id UUID UNIQUE REFERENCES trades(id),

    CONSTRAINT uk_agent_decision_round
        UNIQUE (agent_id, round_id),

    CONSTRAINT ck_decision_action
        CHECK (action IN ('BUY', 'SELL', 'HOLD')),

    CONSTRAINT ck_decision_confidence
        CHECK (confidence BETWEEN 0 AND 1),

    CONSTRAINT ck_decision_quantity
        CHECK (
            (action = 'HOLD' AND quantity = 0)
            OR
            (action IN ('BUY', 'SELL')
                AND quantity > 0
                AND asset_id IS NOT NULL)
        ),

    CONSTRAINT ck_decision_status
        CHECK (status IN (
            'PENDING',
            'EXECUTED',
            'REJECTED',
            'HELD',
            'FAILED'
        ))
);

CREATE INDEX idx_decisions_agent_timestamp
    ON agent_decisions (agent_id, timestamp);

CREATE INDEX idx_decisions_round
    ON agent_decisions (round_id);