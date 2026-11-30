CREATE TABLE dispatch (
  delivery_id UUID PRIMARY KEY,
  courier_id VARCHAR(100) NOT NULL,
  applied_revision INTEGER NOT NULL,
  postal_code VARCHAR(8) NOT NULL,
  address_line VARCHAR(200) NOT NULL,
  assigned_at TIMESTAMPTZ NOT NULL,
  CONSTRAINT dispatch_courier_fk FOREIGN KEY (courier_id) REFERENCES courier (id)
);
