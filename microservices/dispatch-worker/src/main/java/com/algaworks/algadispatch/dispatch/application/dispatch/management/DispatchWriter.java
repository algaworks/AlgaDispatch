package com.algaworks.algadispatch.dispatch.application.dispatch.management;

public interface DispatchWriter {

  boolean recordEvent(DeliveryEvent event);

  boolean assign(DeliveryEvent event);

  boolean updateDestination(DeliveryEvent event);
}
