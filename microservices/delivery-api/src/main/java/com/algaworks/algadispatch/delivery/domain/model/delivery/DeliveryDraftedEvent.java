package com.algaworks.algadispatch.delivery.domain.model.delivery;

import java.time.Instant;
import java.util.UUID;

public record DeliveryDraftedEvent(UUID deliveryId, Instant draftedAt) {}
