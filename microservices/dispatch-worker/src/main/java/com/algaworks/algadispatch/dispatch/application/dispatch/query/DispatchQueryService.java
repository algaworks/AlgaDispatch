package com.algaworks.algadispatch.dispatch.application.dispatch.query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DispatchQueryService {
  Optional<DispatchOutput> find(UUID id);

  List<DispatchOutput> findAll(List<UUID> deliveryIds);
}
