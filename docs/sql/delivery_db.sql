-- Consultas no banco da API: delivery_db (serviço delivery-postgres, porta 5433).
-- Variável: :delivery_id (psql -v delivery_id=<uuid>).

-- 1. Visão da API: status e revisão da entrega.
--    Rascunho: DRAFT, revisão 0. Depois de publicar: PUBLISHED, revisão 1.
--    Cada correção de destino sobe a revisão (2, 3, ...).
SELECT id, status, revision,
       destination_postal_code, destination_address_line
FROM delivery
WHERE id = :'delivery_id';

-- 2. Eventos pendentes para a entrega em ordem de despacho.
--    Depois do ack do Kafka, a linha sai desta tabela. Consulte a Kafka UI para
--    conferir os eventos já enviados.
SELECT id, idempotency_key AS event_id, message_type,
       (payload ->> 'revision')::int AS revision,
       attempts, next_attempt_at, failed_at, last_error, payload
FROM outbox
WHERE aggregate_id = :'delivery_id'
ORDER BY id;

-- 3. Outbox pendente (global), incluindo falhas definitivas.
--    Inclui mensagens que precisam de intervenção manual.
SELECT count(*) AS pending,
       count(*) FILTER (WHERE failed_at IS NOT NULL) AS failed
FROM outbox;
