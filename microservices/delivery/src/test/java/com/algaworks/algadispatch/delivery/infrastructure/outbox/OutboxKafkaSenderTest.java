package com.algaworks.algadispatch.delivery.infrastructure.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.algaworks.algadispatch.delivery.infrastructure.kafka.KafkaConfig;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.header.Header;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

@ExtendWith(MockitoExtension.class)
class OutboxKafkaSenderTest {

  @Mock KafkaTemplate<String, byte[]> kafkaTemplate;
  @Captor ArgumentCaptor<ProducerRecord<String, byte[]>> recordCaptor;

  OutboxKafkaSender sender;

  @BeforeEach
  void setUp() {
    OutboxProperties properties = new OutboxProperties();
    properties.setSendTimeout(Duration.ofSeconds(1));
    sender = new OutboxKafkaSender(kafkaTemplate, properties);
  }

  @Test
  void givenMessage_whenSend_shouldUseContractHeaders() {
    brokerAcks();
    OutboxMessage message = message();

    sender.send(message);

    verify(kafkaTemplate).send(recordCaptor.capture());
    ProducerRecord<String, byte[]> record = recordCaptor.getValue();
    assertThat(record.topic()).isEqualTo("sample.commands");
    assertThat(record.key()).isEqualTo("agg-1");
    assertThat(header(record, KafkaConfig.TYPE_ID_HEADER)).isEqualTo("Test.Sample");
    assertThat(header(record, KafkaConfig.IDEMPOTENCY_KEY_HEADER))
        .isEqualTo(message.getIdempotencyKey().toString());
  }

  @Test
  void givenNoTrace_whenSend_shouldOmitTraceHeaders() {
    brokerAcks();

    sender.send(message());

    verify(kafkaTemplate).send(recordCaptor.capture());
    assertThat(recordCaptor.getValue().headers().lastHeader("traceparent")).isNull();
    assertThat(recordCaptor.getValue().headers().lastHeader("tracestate")).isNull();
  }

  @Test
  void givenBrokerFailure_whenSend_shouldThrowOutboxSendException() {
    when(kafkaTemplate.send(ArgumentMatchers.<ProducerRecord<String, byte[]>>any()))
        .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("broker down")));

    assertThatThrownBy(() -> sender.send(message())).isInstanceOf(OutboxSendException.class);
  }

  private void brokerAcks() {
    when(kafkaTemplate.send(ArgumentMatchers.<ProducerRecord<String, byte[]>>any()))
        .thenAnswer(
            invocation -> {
              ProducerRecord<String, byte[]> record = invocation.getArgument(0);
              RecordMetadata metadata =
                  new RecordMetadata(new TopicPartition(record.topic(), 0), 0L, 0, 0L, 0, 0);
              return CompletableFuture.completedFuture(new SendResult<>(record, metadata));
            });
  }

  private OutboxMessage message() {
    return OutboxMessage.builder()
        .channelName("sample.commands")
        .aggregateId("agg-1")
        .messageType("Test.Sample")
        .payload("{}")
        .idempotencyKey(UUID.randomUUID())
        .build();
  }

  private String header(ProducerRecord<String, byte[]> record, String name) {
    Header header = record.headers().lastHeader(name);
    return header == null ? null : new String(header.value(), StandardCharsets.UTF_8);
  }
}
