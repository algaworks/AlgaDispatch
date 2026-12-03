package com.algaworks.algadispatch.delivery.infrastructure.outbox;

import static org.assertj.core.api.Assertions.assertThat;

import com.algaworks.algadispatch.delivery.application.delivery.management.DeliveryWriter;
import com.algaworks.algadispatch.delivery.domain.model.delivery.Delivery;
import com.algaworks.algadispatch.delivery.infrastructure.kafka.KafkaConfig;
import com.algaworks.algadispatch.delivery.infrastructure.kafka.MessagingKafkaProperties;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(properties = {"app.messaging.outbox.poll-interval=1h"})
@Testcontainers
class OutboxKafkaIntegrationTest {
  @Container @ServiceConnection
  static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

  @Container @ServiceConnection
  static final KafkaContainer kafka = new KafkaContainer("apache/kafka:3.9.1");

  @Autowired DeliveryWriter writer;
  @Autowired OutboxDispatcher dispatcher;
  @Autowired OutboxMessageRepository repository;
  @Autowired MessagingKafkaProperties topics;

  @Test
  void dispatchesDeliveryEventsInOrderWithTheirOriginalContract() {
    var draft = Delivery.draft("01002000", "Origem", "02002000", "Destino", 1500, 25);
    var id = writer.save(draft);
    assertThat(writer.publish(id)).isTrue();
    final String deliveryId = id.toString();
    assertThat(repository.count()).isEqualTo(2);

    dispatcher.dispatch();

    assertThat(repository.count()).isZero();
    var events = readEvents();
    assertThat(events)
        .extracting(event -> header(event, KafkaConfig.TYPE_ID_HEADER))
        .containsExactly(
            "Delivery.DeliveryDraftedIntegrationEvent",
            "Delivery.DeliveryPublishedIntegrationEvent");
    var json = new JsonMapper();
    assertThat(events)
        .allSatisfy(
            event -> {
              var payload = json.readTree(event.value());
              assertThat(event.key()).isEqualTo(deliveryId);
              assertThat(payload.path("deliveryId").asText()).isEqualTo(deliveryId);
              assertThat(header(event, KafkaConfig.IDEMPOTENCY_KEY_HEADER))
                  .isEqualTo(payload.path("eventId").asText());
              assertThat(header(event, "traceparent")).isNull();
              assertThat(header(event, "tracestate")).isNull();
            });
  }

  private List<ConsumerRecord<String, String>> readEvents() {
    Map<String, Object> config =
        Map.of(
            "bootstrap.servers", kafka.getBootstrapServers(),
            "group.id", "outbox-contract",
            "auto.offset.reset", "earliest");
    try (var consumer =
        new KafkaConsumer<>(config, new StringDeserializer(), new StringDeserializer())) {
      consumer.subscribe(List.of(topics.getDeliveryEventsTopicName()));
      List<ConsumerRecord<String, String>> events = new ArrayList<>();
      Instant deadline = Instant.now().plusSeconds(15);
      while (events.size() < 2 && Instant.now().isBefore(deadline)) {
        consumer.poll(Duration.ofMillis(500)).forEach(events::add);
      }
      return events;
    }
  }

  private String header(ConsumerRecord<String, String> event, String name) {
    var header = event.headers().lastHeader(name);
    return header == null ? null : new String(header.value(), StandardCharsets.UTF_8);
  }
}
