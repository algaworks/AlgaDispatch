package com.algaworks.algadispatch.delivery.infrastructure.outbox;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OutboxMessageRepository extends JpaRepository<OutboxMessage, UUID> {

  /**
   * Próximas mensagens despacháveis, em ordem de criação (UUIDv7). Fica de fora a mensagem que
   * falhou em definitivo ou ainda espera o backoff, e também as posteriores do mesmo agregado. O
   * filtro é feito no banco para que mensagens paradas não ocupem o lote.
   */
  @Query(
      """
      select m from OutboxMessage m
       where not exists (
             select b.id from OutboxMessage b
              where b.aggregateId = m.aggregateId
                and b.id <= m.id
                and (b.failedAt is not null or b.nextAttemptAt > :now))
       order by m.id
      """)
  List<OutboxMessage> findBatch(@Param("now") OffsetDateTime now, Pageable pageable);

  @Modifying
  @Query("delete from OutboxMessage m where m.id = :id")
  int deleteMessage(@Param("id") UUID id);

  @Modifying
  @Query(
      """
      update OutboxMessage m
         set m.attempts = :attempts,
             m.nextAttemptAt = :nextAttemptAt,
             m.lastError = :lastError,
             m.failedAt = :failedAt
       where m.id = :id
      """)
  int registerFailure(
      @Param("id") UUID id,
      @Param("attempts") int attempts,
      @Param("nextAttemptAt") OffsetDateTime nextAttemptAt,
      @Param("lastError") String lastError,
      @Param("failedAt") OffsetDateTime failedAt);
}
