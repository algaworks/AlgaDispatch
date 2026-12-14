package com.algaworks.algadispatch.delivery.infrastructure.outbox;

import com.fasterxml.uuid.Generators;
import com.fasterxml.uuid.impl.TimeBasedEpochGenerator;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcType;
import org.hibernate.dialect.type.PostgreSQLJsonPGObjectJsonType;
import org.springframework.data.domain.Persistable;

/** Linha da outbox: a mensagem já serializada, esperando o dispatcher. */
@Entity
@Table(name = "outbox")
@Getter
@NoArgsConstructor(access = AccessLevel.PACKAGE)
public class OutboxMessage implements Persistable<UUID> {

  // Monotônico: o dispatcher publica na ordem do id, inclusive entre ids do mesmo milissegundo.
  private static final TimeBasedEpochGenerator ID_GENERATOR = Generators.timeBasedEpochGenerator();

  @Id private UUID id;

  @Column(name = "channel_name")
  private String channelName;

  @Column(name = "idempotency_key")
  private UUID idempotencyKey;

  @Column(name = "aggregate_id")
  private String aggregateId;

  @Column(name = "message_type")
  private String messageType;

  @JdbcType(PostgreSQLJsonPGObjectJsonType.class)
  private String payload;

  @Column(name = "created_at")
  private OffsetDateTime createdAt;

  private int attempts;

  @Column(name = "next_attempt_at")
  private OffsetDateTime nextAttemptAt;

  @Column(name = "last_error")
  private String lastError;

  @Column(name = "failed_at")
  private OffsetDateTime failedAt;

  @Column(name = "traceparent")
  private String traceparent;

  @Column(name = "tracestate")
  private String tracestate;

  @Builder
  public OutboxMessage(
      String channelName,
      String aggregateId,
      String messageType,
      String payload,
      UUID idempotencyKey,
      String traceparent,
      String tracestate) {
    this.id = ID_GENERATOR.generate();
    this.createdAt = OffsetDateTime.now();
    this.nextAttemptAt = this.createdAt;
    this.channelName = channelName;
    this.aggregateId = aggregateId;
    this.messageType = messageType;
    this.payload = payload;
    this.idempotencyKey = idempotencyKey;
    this.traceparent = traceparent;
    this.tracestate = tracestate;
  }

  // O id nasce no construtor; sem isto o Spring Data faria merge (um SELECT antes do INSERT).
  // Efeito colateral: repository.delete(entidade) e deleteAll() não apagam nada.
  @Override
  public boolean isNew() {
    return true;
  }
}
