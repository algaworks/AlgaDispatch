package com.algaworks.algadispatch.delivery.domain.model.delivery;

public interface QuoteGateway {
  Quote quote(
      String originPostalCode,
      String originAddressLine,
      String destinationPostalCode,
      String destinationAddressLine);

  record Quote(int priceCents, int estimatedMinutes) {}
}
