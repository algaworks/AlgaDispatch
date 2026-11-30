package com.algaworks.algadispatch.dispatch.application.dispatch.management;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DispatchManagementService {
  private static final Logger log = LoggerFactory.getLogger(DispatchManagementService.class);
  private final DispatchWriter writer;

  public DispatchManagementService(DispatchWriter writer) {
    this.writer = writer;
  }

  @Transactional
  public Result process(DeliveryEvent event) {
    boolean publication = event.type() == DeliveryEvent.Type.PUBLISHED;
    if (publication ? event.revision() != 1 : event.revision() < 2) {
      throw new IllegalArgumentException("Unsupported delivery event or revision");
    }
    if (!writer.recordEvent(event)) {
      logDuplicate(event);
      return Result.DUPLICATE;
    }
    boolean applied = publication ? writer.assign(event) : writer.updateDestination(event);
    return applied ? Result.APPLIED : Result.STALE;
  }

  private void logDuplicate(DeliveryEvent event) {
    log.atInfo()
        .addKeyValue("delivery_id", event.deliveryId())
        .addKeyValue("event_id", event.eventId())
        .addKeyValue("event_type", event.type().label())
        .addKeyValue("revision", event.revision())
        .addKeyValue("result", "duplicate")
        .addKeyValue("deduplication_key", "eventId")
        .log("Delivery event discarded as duplicate");
  }

  public enum Result {
    APPLIED,
    DUPLICATE,
    STALE
  }
}
