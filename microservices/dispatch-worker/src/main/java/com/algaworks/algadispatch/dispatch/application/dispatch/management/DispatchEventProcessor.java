package com.algaworks.algadispatch.dispatch.application.dispatch.management;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class DispatchEventProcessor {
  private static final Logger log = LoggerFactory.getLogger(DispatchEventProcessor.class);
  private final DispatchManagementService service;

  public DispatchEventProcessor(DispatchManagementService service) {
    this.service = service;
  }

  public void process(DeliveryEvent event) {
    String type = event.type().label();
    try {
      var result = service.process(event);
      log.atInfo()
          .addKeyValue("delivery_id", event.deliveryId())
          .addKeyValue("event_id", event.eventId())
          .addKeyValue("event_type", type)
          .addKeyValue("revision", event.revision())
          .addKeyValue("result", result.name())
          .log("Dispatch event processed");
    } catch (RuntimeException ex) {
      log.atError()
          .addKeyValue("delivery_id", event.deliveryId())
          .addKeyValue("event_id", event.eventId())
          .addKeyValue("event_type", type)
          .addKeyValue("revision", event.revision())
          .addKeyValue("result", "failed")
          .setCause(ex)
          .log("Dispatch event failed");
      throw ex;
    }
  }
}
