CREATE TABLE delivery (
  id UUID PRIMARY KEY,
  status VARCHAR(20) NOT NULL,
  revision INTEGER NOT NULL,
  version BIGINT NOT NULL,
  origin_postal_code VARCHAR(8) NOT NULL,
  origin_address_line VARCHAR(200) NOT NULL,
  destination_postal_code VARCHAR(8) NOT NULL,
  destination_address_line VARCHAR(200) NOT NULL,
  price_cents INTEGER NOT NULL,
  estimated_minutes INTEGER NOT NULL
);

CREATE INDEX delivery_destination_report_idx ON delivery (destination_postal_code, id);
