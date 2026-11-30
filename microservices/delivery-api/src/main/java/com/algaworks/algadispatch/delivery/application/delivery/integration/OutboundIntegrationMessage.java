package com.algaworks.algadispatch.delivery.application.delivery.integration;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.UUID;

public interface OutboundIntegrationMessage {
  UUID eventId();

  UUID deliveryId();

  default int revision() {
    return 0;
  }

  @JsonIgnore
  default String messageKey() {
    return deliveryId().toString();
  }
}
