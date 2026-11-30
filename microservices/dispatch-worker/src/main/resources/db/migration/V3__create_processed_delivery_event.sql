CREATE TABLE processed_delivery_event (
  event_id UUID PRIMARY KEY,
  delivery_id UUID NOT NULL,
  processed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
