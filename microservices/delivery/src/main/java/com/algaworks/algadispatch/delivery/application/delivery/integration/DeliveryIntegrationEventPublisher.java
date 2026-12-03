package com.algaworks.algadispatch.delivery.application.delivery.integration;

public interface DeliveryIntegrationEventPublisher {
  void send(OutboundIntegrationMessage event);
}
