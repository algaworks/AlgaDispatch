package com.algaworks.algadispatch.delivery.domain.model.delivery;

import java.time.Instant;
import java.util.UUID;

public record DeliveryPublishedEvent(
    UUID deliveryId,
    int revision,
    Instant publishedAt,
    String destinationPostalCode,
    String destinationAddressLine) {}
