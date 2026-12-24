CREATE TABLE portfolios (
    id UUID PRIMARY KEY,
    agent_id UUID NOT NULL UNIQUE REFERENCES agents(id),
    balance NUMERIC NOT NULL,

    CONSTRAINT ck_portfolio_balance
        CHECK (balance >= 0)
);

CREATE TABLE positions (
    id UUID PRIMARY KEY,
    portfolio_id UUID NOT NULL REFERENCES portfolios(id),
    asset_id UUID NOT NULL REFERENCES assets(id),
    quantity NUMERIC NOT NULL,
    average_price NUMERIC NOT NULL,
    acquisition_cost NUMERIC NOT NULL,
    realized_profit NUMERIC NOT NULL DEFAULT 0,

    CONSTRAINT uk_position_portfolio_asset
        UNIQUE (portfolio_id, asset_id),

    CONSTRAINT ck_position_quantity
        CHECK (quantity >= 0),

    CONSTRAINT ck_position_average_price
        CHECK (average_price >= 0),

    CONSTRAINT ck_position_acquisition_cost
        CHECK (acquisition_cost >= 0)
);

CREATE TABLE trades (
    id UUID PRIMARY KEY,
    portfolio_id UUID NOT NULL REFERENCES portfolios(id),
    asset_id UUID NOT NULL REFERENCES assets(id),
    side VARCHAR(4) NOT NULL,
    quantity NUMERIC NOT NULL,
    price NUMERIC NOT NULL,
    realized_profit NUMERIC NOT NULL DEFAULT 0,
    timestamp TIMESTAMPTZ NOT NULL,

    CONSTRAINT ck_trade_side
        CHECK (side IN ('BUY', 'SELL')),

    CONSTRAINT ck_trade_quantity
        CHECK (quantity > 0),

    CONSTRAINT ck_trade_price
        CHECK (price > 0),

    CONSTRAINT ck_trade_buy_profit
        CHECK (side = 'SELL' OR realized_profit = 0)
);

CREATE INDEX idx_trades_portfolio_timestamp
    ON trades (portfolio_id, timestamp);

CREATE INDEX idx_trades_asset
    ON trades (asset_id);