package com.algaworks.algadispatch.delivery.infrastructure.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.algaworks.algadispatch.delivery.application.delivery.integration.DeliveryDraftedIntegrationEvent;
import com.algaworks.algadispatch.delivery.application.delivery.management.DeliveryWriter;
import com.algaworks.algadispatch.delivery.domain.model.delivery.Delivery;
import com.algaworks.algadispatch.delivery.domain.model.delivery.DeliveryRepository;
import jakarta.validation.ConstraintViolationException;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(
    properties = {
      "app.messaging.outbox.dispatcher.enabled=false",
      "spring.kafka.admin.auto-create=false"
    })
@Testcontainers
class OutboxRecorderIntegrationTest {

  @Container @ServiceConnection
  static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

  @Autowired OutboxRecorder recorder;
  @Autowired DeliveryWriter writer;
  @Autowired DeliveryRepository deliveries;
  @Autowired OutboxMessageRepository repository;
  @Autowired TransactionTemplate transactionTemplate;

  private static final UUID AGGREGATE_ID = UUID.randomUUID();

  @BeforeEach
  void cleanUp() {
    repository.deleteAllInBatch();
  }

  @Test
  void givenNoTransaction_whenRecord_shouldFail() {
    assertThatThrownBy(() -> recorder.record(draft(AGGREGATE_ID)))
        .isInstanceOf(IllegalTransactionStateException.class);
    assertThat(repository.count()).isZero();
  }

  @Test
  void givenTransaction_whenRecord_shouldPersistRoutingTypeIdAndPayload() {
    transactionTemplate.executeWithoutResult(status -> recorder.record(draft(AGGREGATE_ID)));

    assertThat(repository.findAll())
        .singleElement()
        .satisfies(
            message -> {
              assertThat(message.getChannelName()).isEqualTo("sample.events");
              assertThat(message.getAggregateId()).isEqualTo(AGGREGATE_ID.toString());
              assertThat(message.getMessageType())
                  .isEqualTo("Delivery.DeliveryDraftedIntegrationEvent");
              assertThat(message.getPayload()).contains(AGGREGATE_ID.toString());
              assertThat(message.getFailedAt()).isNull();
            });
  }

  @Test
  void givenRollback_whenRecord_shouldNotLeaveMessage() {
    transactionTemplate.executeWithoutResult(
        status -> {
          recorder.record(draft(AGGREGATE_ID));
          status.setRollbackOnly();
        });

    assertThat(repository.count()).isZero();
  }

  @Test
  void givenInvalidPayload_whenRecord_shouldRejectAndRollback() {
    assertThatThrownBy(
            () -> transactionTemplate.executeWithoutResult(status -> recorder.record(draft(null))))
        .isInstanceOf(ConstraintViolationException.class);

    assertThat(repository.count()).isZero();
  }

  @Test
  void commitsDeliveryAndOutboxTogether() {
    UUID deliveryId = writer.save(delivery());

    assertThat(deliveries.findById(deliveryId)).isPresent();
    assertThat(repository.findAll())
        .singleElement()
        .satisfies(
            message -> {
              assertThat(message.getAggregateId()).isEqualTo(deliveryId.toString());
              assertThat(message.getMessageType())
                  .isEqualTo("Delivery.DeliveryDraftedIntegrationEvent");
            });
  }

  @Test
  void rollsBackDeliveryAndOutboxTogether() {
    Delivery draft = delivery();
    assertThatThrownBy(
            () ->
                transactionTemplate.executeWithoutResult(
                    status -> {
                      writer.save(draft);
                      throw new IllegalStateException("failed after save");
                    }))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("failed after save");

    assertThat(deliveries.findById(draft.getId())).isEmpty();
    assertThat(repository.count()).isZero();
  }

  private Delivery delivery() {
    return Delivery.draft("01002000", "Origem", "02002000", "Destino", 1500, 25);
  }

  private OutboxDraft draft(UUID deliveryId) {
    return OutboxDraft.builder()
        .channelName("sample.events")
        .aggregateId(AGGREGATE_ID.toString())
        .idempotencyKey(UUID.randomUUID())
        .expectedMessageType("Delivery.DeliveryDraftedIntegrationEvent")
        .payload(new DeliveryDraftedIntegrationEvent(UUID.randomUUID(), deliveryId, Instant.now()))
        .build();
  }
}
