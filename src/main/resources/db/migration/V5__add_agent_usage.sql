ALTER TABLE agent_decisions
    ADD COLUMN model VARCHAR(255),
    ADD COLUMN input_tokens BIGINT,
    ADD COLUMN output_tokens BIGINT,
    ADD COLUMN total_tokens BIGINT,
    ADD COLUMN latency_ms BIGINT;

ALTER TABLE agent_decisions
    ADD CONSTRAINT chk_agent_usage_nonnegative
    CHECK (
        (input_tokens IS NULL OR input_tokens >= 0)
        AND
        (output_tokens IS NULL OR output_tokens >= 0)
        AND
        (total_tokens IS NULL OR total_tokens >= 0)
        AND
        (latency_ms IS NULL OR latency_ms >= 0)
    );