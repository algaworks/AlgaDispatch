package com.algaworks.algadispatch.delivery.infrastructure.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.algaworks.algadispatch.delivery.application.delivery.integration.DeliveryAddress;
import com.algaworks.algadispatch.delivery.application.delivery.integration.DeliveryPublishedIntegrationEvent;
import com.algaworks.algadispatch.delivery.domain.model.delivery.DeliveryDestinationUpdatedEvent;
import com.algaworks.algadispatch.delivery.domain.model.delivery.DeliveryDraftedEvent;
import com.algaworks.algadispatch.delivery.domain.model.delivery.DeliveryPublishedEvent;
import com.algaworks.algadispatch.delivery.infrastructure.kafka.MessagingKafkaProperties;
import com.algaworks.algadispatch.delivery.infrastructure.listener.DeliveryDomainEventListener;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.databind.json.JsonMapper;

class OutboxDeliveryIntegrationEventPublisherTest {
  private static final Instant OCCURRED_AT = Instant.parse("2026-11-13T14:30:00Z");

  @Test
  void recordsEachDomainEventWithItsOwnTypeIdAndPayload() throws Exception {
    var repository = mock(OutboxMessageRepository.class);
    var deliveryId = UUID.randomUUID();
    try (var factory = Validation.buildDefaultValidatorFactory()) {
      var listener = new DeliveryDomainEventListener(publisher(repository, factory.getValidator()));
      listener.onDrafted(new DeliveryDraftedEvent(deliveryId, OCCURRED_AT));
      listener.onPublished(
          new DeliveryPublishedEvent(deliveryId, 1, OCCURRED_AT, "02002000", "Destino"));
      listener.onDestinationUpdated(
          new DeliveryDestinationUpdatedEvent(deliveryId, 2, OCCURRED_AT, "01002000", "Novo"));
    }

    var arguments = ArgumentCaptor.forClass(OutboxMessage.class);
    verify(repository, times(3)).save(arguments.capture());
    var rows = arguments.getAllValues();
    assertThat(rows)
        .extracting(OutboxMessage::getMessageType)
        .containsExactly(
            "Delivery.DeliveryDraftedIntegrationEvent",
            "Delivery.DeliveryPublishedIntegrationEvent",
            "Delivery.DeliveryDestinationUpdatedIntegrationEvent");
    assertThat(rows).extracting(OutboxMessage::getIdempotencyKey).doesNotHaveDuplicates();
    var json = new JsonMapper();
    assertThat(rows)
        .allSatisfy(
            row -> {
              var payload = json.readTree(row.getPayload());
              assertThat(row.getAggregateId()).isEqualTo(deliveryId.toString());
              assertThat(row.getChannelName()).isEqualTo("dispatch.deliveries.v1");
              assertThat(payload.path("deliveryId").asText()).isEqualTo(deliveryId.toString());
              assertThat(payload.path("eventId").asText())
                  .isEqualTo(row.getIdempotencyKey().toString());
              assertThat(payload.path("occurredAt").asText()).isEqualTo(OCCURRED_AT.toString());
              assertThat(payload.has("type")).isFalse();
            });
    assertThat(json.readTree(rows.getFirst().getPayload()).size()).isEqualTo(3);
    assertThat(json.readTree(rows.get(1).getPayload()).path("revision").asInt()).isEqualTo(1);
    var update = json.readTree(rows.get(2).getPayload());
    assertThat(update.path("revision").asInt()).isEqualTo(2);
    assertThat(update.path("destination").path("postalCode").asText()).isEqualTo("01002000");
  }

  @Test
  void rejectsInvalidMessagesBeforeWritingOutbox() throws Exception {
    var repository = mock(OutboxMessageRepository.class);
    try (var factory = Validation.buildDefaultValidatorFactory()) {
      var publisher = publisher(repository, factory.getValidator());
      var event =
          new DeliveryPublishedIntegrationEvent(
              UUID.randomUUID(),
              UUID.randomUUID(),
              1,
              OCCURRED_AT,
              new DeliveryAddress("bad", "Destino"));
      assertThatThrownBy(() -> publisher.send(event))
          .isInstanceOf(ConstraintViolationException.class);
      verifyNoInteractions(repository);
    }
  }

  private OutboxDeliveryIntegrationEventPublisher publisher(
      OutboxMessageRepository repository, jakarta.validation.Validator validator)
      throws java.io.IOException {
    var properties = new MessagingKafkaProperties();
    properties.setDeliveryEventsTopicName("dispatch.deliveries.v1");
    var recorder =
        new OutboxRecorder(
            repository, new OutboxConfig().outboxJsonSerializer(mappings()), validator);
    return new OutboxDeliveryIntegrationEventPublisher(recorder, properties);
  }

  private String mappings() throws java.io.IOException {
    return (String)
        new YamlPropertySourceLoader()
            .load("kafka-test", new ClassPathResource("application.yml"))
            .getFirst()
            .getProperty("spring.kafka.properties.spring.json.type.mapping");
  }
}
