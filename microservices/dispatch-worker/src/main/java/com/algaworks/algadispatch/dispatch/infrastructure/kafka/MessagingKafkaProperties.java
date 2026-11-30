package com.algaworks.algadispatch.dispatch.infrastructure.kafka;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component("messagingKafkaProperties")
@Validated
@ConfigurationProperties(prefix = "app.messaging.kafka")
public class MessagingKafkaProperties {
  @NotBlank private String deliveryEventsTopicName;
  @NotBlank private String deliveryEventsConsumerGroup;

  @Min(1)
  private int dltPartitions = 3;

  @Min(1)
  private short dltReplicas = 1;

  @Min(1)
  private int dltMinIsr = 1;

  public int getDltMinIsr() {
    return dltMinIsr;
  }

  public void setDltMinIsr(int value) {
    dltMinIsr = value;
  }

  public String getDeliveryEventsTopicName() {
    return deliveryEventsTopicName;
  }

  public void setDeliveryEventsTopicName(String value) {
    deliveryEventsTopicName = value;
  }

  public String getDeliveryEventsConsumerGroup() {
    return deliveryEventsConsumerGroup;
  }

  public void setDeliveryEventsConsumerGroup(String value) {
    deliveryEventsConsumerGroup = value;
  }

  public int getDltPartitions() {
    return dltPartitions;
  }

  public void setDltPartitions(int value) {
    dltPartitions = value;
  }

  public short getDltReplicas() {
    return dltReplicas;
  }

  public void setDltReplicas(short value) {
    dltReplicas = value;
  }
}
