package com.algaworks.algadispatch.delivery.application.delivery.integration;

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
    @NotNull @Valid DeliveryAddress destination)
    implements OutboundIntegrationMessage {}
