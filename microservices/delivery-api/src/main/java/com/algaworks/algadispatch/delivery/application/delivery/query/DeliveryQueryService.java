package com.algaworks.algadispatch.delivery.application.delivery.query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DeliveryQueryService {
  Optional<DeliveryOutput> find(UUID id);

  DeliveryPage findPage(int limit, UUID cursor, String postalCode);

  record DeliveryPage(List<DeliveryOutput> items, UUID nextCursor) {}
}
