package com.algaworks.algadispatch.delivery.infrastructure.outbox;

import com.algaworks.algadispatch.delivery.infrastructure.kafka.KafkaConfig;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import io.opentelemetry.api.trace.propagation.W3CTraceContextPropagator;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.propagation.TextMapGetter;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.messaging.outbox.dispatcher.enabled", havingValue = "true")
@Slf4j
public class OutboxKafkaSender {

  private final KafkaTemplate<String, byte[]> kafkaTemplate;
  private final OutboxProperties outboxProperties;

  private static final TextMapGetter<OutboxMessage> TRACE_GETTER = new TextMapGetter<OutboxMessage>() {
    @Override
    public Iterable<String> keys(OutboxMessage carrier) {
      return List.of("traceparent", "tracestate");
    }

    @Override
    public String get(OutboxMessage carrier, String key) {
      return switch (key) {
        case "traceparent" -> carrier.getTraceparent();
        case "tracestate" -> carrier.getTracestate();
        default -> null;
      };
    }
  };

  public OutboxKafkaSender(
      @Qualifier("outboxKafkaTemplate") KafkaTemplate<String, byte[]> kafkaTemplate,
      OutboxProperties outboxProperties) {
    this.kafkaTemplate = kafkaTemplate;
    this.outboxProperties = outboxProperties;
  }

  /** Só retorna depois do ack do broker; qualquer falha vira OutboxSendException. */
  public void send(OutboxMessage message) {
    ProducerRecord<String, byte[]> record =
        new ProducerRecord<>(
            message.getChannelName(),
            message.getAggregateId(),
            message.getPayload().getBytes(StandardCharsets.UTF_8));

    Context parentContext = W3CTraceContextPropagator.getInstance()
      .extract(Context.root(), message, TRACE_GETTER);

    addHeader(record, KafkaConfig.TYPE_ID_HEADER, message.getMessageType());
    addHeader(record, KafkaConfig.IDEMPOTENCY_KEY_HEADER, message.getIdempotencyKey().toString());

    RecordMetadata metadata;
    try (var scope = parentContext.makeCurrent()) {
      metadata = doSend(record).getRecordMetadata();
    }

    log.info(
        "Published {} from outbox to {}-{} at offset {} | messageId={} aggregateId={}",
        message.getMessageType(),
        metadata.topic(),
        metadata.partition(),
        metadata.offset(),
        message.getId(),
        message.getAggregateId());
  }

  private void addHeader(ProducerRecord<String, byte[]> record, String name, String value) {
    if (value != null) {
      record.headers().add(name, value.getBytes(StandardCharsets.UTF_8));
    }
  }

  private SendResult<String, byte[]> doSend(ProducerRecord<String, byte[]> record) {
    try {
      return kafkaTemplate
          .send(record)
          .get(outboxProperties.getSendTimeout().toMillis(), TimeUnit.MILLISECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new OutboxSendException("Interrupted while publishing", e);
    } catch (ExecutionException | TimeoutException | RuntimeException e) {
      throw new OutboxSendException("Failed to publish", e);
    }
  }
}
