package com.algaworks.algadispatch.dispatch.application.dispatch.integration;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

public record DeliveryDraftedIntegrationEvent(
    @NotNull UUID eventId, @NotNull UUID deliveryId, @NotNull Instant occurredAt) {}
