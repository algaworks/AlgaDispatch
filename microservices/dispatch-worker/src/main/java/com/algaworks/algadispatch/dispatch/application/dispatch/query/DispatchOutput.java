package com.algaworks.algadispatch.dispatch.application.dispatch.query;

import java.time.Instant;
import java.util.UUID;

public record DispatchOutput(
    UUID deliveryId,
    String courierId,
    String courierName,
    int appliedRevision,
    Address destination,
    Instant assignedAt) {
  public record Address(String postalCode, String addressLine) {}
}
