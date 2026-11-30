package com.algaworks.algadispatch.dispatch.application.dispatch.integration;

import com.algaworks.algadispatch.dispatch.application.dispatch.management.DeliveryEvent;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

public record DeliveryDestinationUpdatedIntegrationEvent(
    @NotNull UUID eventId,
    @NotNull UUID deliveryId,
    @Min(2) int revision,
    @NotNull Instant occurredAt,
    @NotNull @Valid DeliveryAddress destination) {
  public DeliveryEvent toInput() {
    return new DeliveryEvent(
        eventId,
        DeliveryEvent.Type.DESTINATION_UPDATED,
        deliveryId,
        revision,
        occurredAt,
        new DeliveryEvent.Address(destination.postalCode(), destination.addressLine()));
  }
}
