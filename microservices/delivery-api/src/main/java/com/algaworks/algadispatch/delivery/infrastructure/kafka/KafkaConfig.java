package com.algaworks.algadispatch.delivery.infrastructure.kafka;

import java.util.Map;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {
  public static final String TYPE_ID_HEADER = "__TypeId__";
  public static final String IDEMPOTENCY_KEY_HEADER = "idempotency-key";

  @Bean
  NewTopic deliveryEventsTopic(MessagingKafkaProperties properties) {
    return TopicBuilder.name(properties.getDeliveryEventsTopicName())
        .partitions(properties.getPartitions())
        .replicas(properties.getReplicas())
        .configs(Map.of("min.insync.replicas", Integer.toString(properties.getMinIsr())))
        .build();
  }
}
