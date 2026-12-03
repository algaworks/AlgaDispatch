package com.algaworks.algadispatch.delivery.infrastructure.outbox;

import com.algaworks.algadispatch.delivery.application.delivery.integration.DeliveryIntegrationEventPublisher;
import com.algaworks.algadispatch.delivery.application.delivery.integration.OutboundIntegrationMessage;
import com.algaworks.algadispatch.delivery.infrastructure.kafka.MessagingKafkaProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxDeliveryIntegrationEventPublisher implements DeliveryIntegrationEventPublisher {

  private final OutboxRecorder recorder;
  private final MessagingKafkaProperties properties;

  @Override
  public void send(OutboundIntegrationMessage event) {
    String messageType = "Delivery." + event.getClass().getSimpleName();
    recorder.record(
        OutboxDraft.builder()
            .channelName(properties.getDeliveryEventsTopicName())
            .aggregateId(event.messageKey())
            .idempotencyKey(event.eventId())
            .expectedMessageType(messageType)
            .payload(event)
            .build());

    log.atInfo()
        .addKeyValue("delivery_id", event.messageKey())
        .addKeyValue("event_id", event.eventId())
        .addKeyValue("event_type", messageType)
        .addKeyValue("revision", event.revision())
        .addKeyValue("result", "outbox_recorded")
        .log("Delivery event recorded");
  }
}
