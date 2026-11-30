CREATE TABLE courier (
  id VARCHAR(100) PRIMARY KEY,
  name VARCHAR(100) NOT NULL
);

-- A atribuição sorteia um entregador: é preciso existir ao menos um.
INSERT INTO courier (id, name) VALUES ('courier-lab-01', 'Mariana Costa');
