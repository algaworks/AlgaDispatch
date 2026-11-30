package com.algaworks.algadispatch.delivery.application.delivery.integration;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

public record DeliveryDraftedIntegrationEvent(
    @NotNull UUID eventId, @NotNull UUID deliveryId, @NotNull Instant occurredAt)
    implements OutboundIntegrationMessage {}
