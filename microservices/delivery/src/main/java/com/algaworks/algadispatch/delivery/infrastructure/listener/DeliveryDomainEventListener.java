package com.algaworks.algadispatch.delivery.infrastructure.listener;

import com.algaworks.algadispatch.delivery.application.delivery.integration.DeliveryAddress;
import com.algaworks.algadispatch.delivery.application.delivery.integration.DeliveryDestinationUpdatedIntegrationEvent;
import com.algaworks.algadispatch.delivery.application.delivery.integration.DeliveryDraftedIntegrationEvent;
import com.algaworks.algadispatch.delivery.application.delivery.integration.DeliveryIntegrationEventPublisher;
import com.algaworks.algadispatch.delivery.application.delivery.integration.DeliveryPublishedIntegrationEvent;
import com.algaworks.algadispatch.delivery.domain.model.delivery.DeliveryDestinationUpdatedEvent;
import com.algaworks.algadispatch.delivery.domain.model.delivery.DeliveryDraftedEvent;
import com.algaworks.algadispatch.delivery.domain.model.delivery.DeliveryPublishedEvent;
import java.util.UUID;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class DeliveryDomainEventListener {
  private final DeliveryIntegrationEventPublisher publisher;

  public DeliveryDomainEventListener(DeliveryIntegrationEventPublisher publisher) {
    this.publisher = publisher;
  }

  @EventListener
  public void onDrafted(DeliveryDraftedEvent event) {
    publisher.send(
        new DeliveryDraftedIntegrationEvent(
            UUID.randomUUID(), event.deliveryId(), event.draftedAt()));
  }

  @EventListener
  public void onPublished(DeliveryPublishedEvent event) {
    publisher.send(
        new DeliveryPublishedIntegrationEvent(
            UUID.randomUUID(),
            event.deliveryId(),
            event.revision(),
            event.publishedAt(),
            new DeliveryAddress(event.destinationPostalCode(), event.destinationAddressLine())));
  }

  @EventListener
  public void onDestinationUpdated(DeliveryDestinationUpdatedEvent event) {
    publisher.send(
        new DeliveryDestinationUpdatedIntegrationEvent(
            UUID.randomUUID(),
            event.deliveryId(),
            event.revision(),
            event.updatedAt(),
            new DeliveryAddress(event.destinationPostalCode(), event.destinationAddressLine())));
  }
}
