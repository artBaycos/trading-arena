CREATE TABLE equity_snapshots (
 portfolio_id UUID NOT NULL REFERENCES portfolios(id),
 agent_id UUID NOT NULL REFERENCES agents(id),
 captured_at TIMESTAMPTZ NOT NULL,
 slot_at TIMESTAMPTZ NOT NULL,
 cash NUMERIC NOT NULL CHECK (cash >= 0),
 market_value NUMERIC NOT NULL CHECK (market_value >= 0),
 equity NUMERIC NOT NULL CHECK (equity = cash + market_value),
 realized_profit NUMERIC NOT NULL,
 unrealized_profit NUMERIC NOT NULL,
 exposure_pct NUMERIC NOT NULL CHECK (exposure_pct BETWEEN 0 AND 100),
 PRIMARY KEY (portfolio_id, slot_at)
);
CREATE INDEX equity_snapshots_agent_time ON equity_snapshots(agent_id, captured_at);
CREATE INDEX equity_snapshots_time ON equity_snapshots(captured_at);
