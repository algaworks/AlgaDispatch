package com.algaworks.algadispatch.delivery.infrastructure.kafka;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component("messagingKafkaProperties")
@Validated
@ConfigurationProperties("app.messaging.kafka")
public class MessagingKafkaProperties {
  @NotBlank private String deliveryEventsTopicName;

  @Min(1)
  private int partitions = 3;

  @Min(1)
  private short replicas = 1;

  @Min(1)
  private int minIsr = 1;

  public String getDeliveryEventsTopicName() {
    return deliveryEventsTopicName;
  }

  public void setDeliveryEventsTopicName(String value) {
    deliveryEventsTopicName = value;
  }

  public int getPartitions() {
    return partitions;
  }

  public void setPartitions(int value) {
    partitions = value;
  }

  public short getReplicas() {
    return replicas;
  }

  public void setReplicas(short value) {
    replicas = value;
  }

  public int getMinIsr() {
    return minIsr;
  }

  public void setMinIsr(int value) {
    minIsr = value;
  }
}
