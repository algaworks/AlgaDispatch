package com.algaworks.algadispatch.delivery.infrastructure.outbox;

import java.time.Duration;
import java.util.Map;

import io.micrometer.observation.ObservationRegistry;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;

@Configuration
public class OutboxConfig {

  /** Usa os mesmos aliases de tipo definidos no contrato Kafka da aplicação. */
  @Bean
  public JacksonJsonSerializer<Object> outboxJsonSerializer(
      @Value("${spring.kafka.properties.spring.json.type.mapping:}") String typeMappings) {
    JacksonJsonSerializer<Object> serializer = new JacksonJsonSerializer<>();
    serializer.configure(Map.of(JacksonJsonSerializer.TYPE_MAPPINGS, typeMappings), false);
    return serializer;
  }

  /**
   * Reenvia o JSON gravado, sem reserializar. defaultCandidate=false impede que este template
   * substitua ou dispute o KafkaTemplate que o resto da aplicação injeta.
   */
  @Bean(defaultCandidate = false)
  @ConditionalOnProperty(name = "app.messaging.outbox.dispatcher.enabled", havingValue = "true")
  public KafkaTemplate<String, byte[]> outboxKafkaTemplate(
      ProducerFactory<String, byte[]> producerFactory, OutboxProperties properties,
      ObservationRegistry observationRegistry,
      @Value("${spring.kafka.tempalte.observation-enabled:false}") boolean observationEnabled) {
    var producer = producerFactory.getConfigurationProperties();
    var deliveryTimeout = timeout(producer, ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG, 120_000);
    var maxBlock = timeout(producer, ProducerConfig.MAX_BLOCK_MS_CONFIG, 60_000);
    if (properties.getSendTimeout().compareTo(deliveryTimeout) < 0) {
      throw new IllegalStateException("Outbox send-timeout must cover Kafka delivery.timeout.ms");
    }
    if (properties
            .getBatchDeadline()
            .plus(maxBlock)
            .plus(properties.getSendTimeout())
            .compareTo(Duration.parse(OutboxProperties.LOCK_AT_MOST_FOR))
        >= 0) {
      throw new IllegalStateException(
          "Outbox batch-deadline + max.block.ms + send-timeout must fit the lock");
    }

    KafkaTemplate<String, byte[]> kafkaTemplate = new KafkaTemplate<>(producerFactory);
    kafkaTemplate.setObservationEnabled(observationEnabled);
    kafkaTemplate.setObservationRegistry(observationRegistry);
    return kafkaTemplate;
  }

  private Duration timeout(Map<String, Object> producer, String key, long defaultMillis) {
    return Duration.ofMillis(Long.parseLong(producer.getOrDefault(key, defaultMillis).toString()));
  }
}
