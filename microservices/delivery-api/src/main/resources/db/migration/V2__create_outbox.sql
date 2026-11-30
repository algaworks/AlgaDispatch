CREATE TABLE outbox (
  id UUID PRIMARY KEY,
  channel_name VARCHAR(255) NOT NULL,
  aggregate_id VARCHAR(255) NOT NULL,
  message_type VARCHAR(255) NOT NULL,
  payload JSON NOT NULL,
  idempotency_key UUID NOT NULL,
  created_at TIMESTAMPTZ NOT NULL,
  attempts INTEGER NOT NULL DEFAULT 0,
  next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  last_error TEXT,
  failed_at TIMESTAMPTZ
);

-- Usado pelo dispatcher para achar mensagens paradas do mesmo agregado.
CREATE INDEX ix_outbox_aggregate_id ON outbox (aggregate_id, id);
