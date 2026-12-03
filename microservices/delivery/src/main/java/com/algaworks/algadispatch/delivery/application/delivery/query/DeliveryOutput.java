package com.algaworks.algadispatch.delivery.application.delivery.query;

import java.util.UUID;

public record DeliveryOutput(
    UUID deliveryId,
    String status,
    int revision,
    Address origin,
    Address destination,
    Quote quote) {
  public record Address(String postalCode, String addressLine) {}

  public record Quote(int priceCents, int estimatedMinutes) {}
}
