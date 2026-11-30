package com.algaworks.algadispatch.delivery.domain.model.delivery;

import java.time.Instant;
import java.util.UUID;

public record DeliveryDestinationUpdatedEvent(
    UUID deliveryId,
    int revision,
    Instant updatedAt,
    String destinationPostalCode,
    String destinationAddressLine) {}
