-- Consultas no banco da expedição: dispatch_db (serviço dispatch-postgres, porta 5434).
-- Variável: :delivery_id (psql -v delivery_id=<uuid>). Veja docs/sql/README.md.

-- 1. Visão da expedição: entregador, revisão aplicada e destino.
--    Compare applied_revision com a revisão da API (delivery_db.sql, consulta 1).
--    Sem linha: a entrega ainda não foi atribuída.
SELECT d.delivery_id, d.courier_id, c.name AS courier_name, d.applied_revision,
       d.postal_code, d.address_line, d.assigned_at
FROM dispatch d
JOIN courier c ON c.id = d.courier_id
WHERE d.delivery_id = :'delivery_id';

-- 2. Eventos que o worker registrou como processados para a entrega.
--    Cada evento aplicado, antigo (STALE) ou reenviado com eventId novo aparece aqui.
--    Um evento descartado como duplicado pelo eventId não gera nova linha.
SELECT event_id, processed_at
FROM processed_delivery_event
WHERE delivery_id = :'delivery_id'
ORDER BY processed_at;

-- 3. Quantos eventos foram registrados para a entrega.
--    Publicação + correção de destino: esperado 2.
SELECT count(*) AS processed_events
FROM processed_delivery_event
WHERE delivery_id = :'delivery_id';
