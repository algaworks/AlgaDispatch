package com.algaworks.algadispatch.dispatch.infrastructure.kafka;

import com.algaworks.algadispatch.dispatch.application.dispatch.integration.DeliveryDestinationUpdatedIntegrationEvent;
import com.algaworks.algadispatch.dispatch.application.dispatch.integration.DeliveryDraftedIntegrationEvent;
import com.algaworks.algadispatch.dispatch.application.dispatch.integration.DeliveryPublishedIntegrationEvent;
import com.algaworks.algadispatch.dispatch.application.dispatch.management.DispatchEventProcessor;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
@KafkaListener(
    topics = "#{messagingKafkaProperties.deliveryEventsTopicName}",
    groupId = "#{messagingKafkaProperties.deliveryEventsConsumerGroup}",
    autoStartup = "${dispatch.listener.auto-startup:true}")
public class DeliveryEventListener {
  private static final Logger log = LoggerFactory.getLogger(DeliveryEventListener.class);
  private final DispatchEventProcessor processor;

  public DeliveryEventListener(DispatchEventProcessor processor) {
    this.processor = processor;
  }

  @KafkaHandler
  public void receive(
      @Payload @Valid DeliveryPublishedIntegrationEvent event, Acknowledgment acknowledgment) {
    processor.process(event.toInput());
    acknowledgment.acknowledge();
  }

  @KafkaHandler
  public void receive(
      @Payload @Valid DeliveryDestinationUpdatedIntegrationEvent event,
      Acknowledgment acknowledgment) {
    processor.process(event.toInput());
    acknowledgment.acknowledge();
  }

  @KafkaHandler
  public void receive(
      @Payload @Valid DeliveryDraftedIntegrationEvent event, Acknowledgment acknowledgment) {
    acknowledgment.acknowledge();
  }

  @KafkaHandler(isDefault = true)
  public void ignoreUnknown(
      @Header(value = KafkaConfig.TYPE_ID_HEADER) byte[] typeId, Acknowledgment acknowledgment) {
    log.warn(
        "Ignoring unsupported delivery integration event type: {}",
        new String(typeId, StandardCharsets.UTF_8));
    acknowledgment.acknowledge();
  }
}
