package com.algaworks.algadispatch.dispatch.infrastructure.kafka;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.Serializer;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;
import org.springframework.util.backoff.ExponentialBackOff;

@Configuration
public class KafkaConfig {
  static final String TYPE_ID_HEADER = "__TypeId__";
  static final String DLT_PREFIX = "dispatch-worker.dlt.";

  @Bean
  NewTopic deliveryEventsDlt(MessagingKafkaProperties properties) {
    return TopicBuilder.name(DLT_PREFIX + properties.getDeliveryEventsTopicName())
        .partitions(properties.getDltPartitions())
        .replicas(properties.getDltReplicas())
        .configs(
            Map.of(
                "retention.ms",
                Long.toString(Duration.ofDays(30).toMillis()),
                "min.insync.replicas",
                Integer.toString(properties.getDltMinIsr())))
        .build();
  }

  @Bean
  DefaultKafkaProducerFactory<Object, Object> kafkaProducerFactory(KafkaProperties properties) {
    Map<Class<?>, Serializer<?>> delegates = new LinkedHashMap<>();
    delegates.put(byte[].class, new ByteArraySerializer());
    delegates.put(Object.class, new JacksonJsonSerializer<>());
    return new DefaultKafkaProducerFactory<>(
        properties.buildProducerProperties(),
        null,
        new DelegatingByTypeSerializer(delegates, true));
  }

  @Bean
  DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<Object, Object> template) {
    var recoverer =
        new DeadLetterPublishingRecoverer(
            template,
            (record, exception) ->
                new TopicPartition(DLT_PREFIX + record.topic(), record.partition()));
    recoverer.setFailIfSendResultIsError(true);
    var backOff = new ExponentialBackOff(1000L, 2.0);
    backOff.setMaxInterval(8000L);
    backOff.setMaxAttempts(4);
    var handler = new DefaultErrorHandler(recoverer, backOff);
    handler.setCommitRecovered(true);
    handler.addNotRetryableExceptions(
        IllegalArgumentException.class,
        jakarta.validation.ConstraintViolationException.class,
        DataIntegrityViolationException.class);
    return handler;
  }
}
