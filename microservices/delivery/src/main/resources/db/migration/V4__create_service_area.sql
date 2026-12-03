CREATE TABLE service_area (
  postal_prefix VARCHAR(2) PRIMARY KEY,
  name VARCHAR(80) NOT NULL
);

INSERT INTO service_area (postal_prefix, name) VALUES
  ('01', 'Centro'),
  ('02', 'Zona Norte');
