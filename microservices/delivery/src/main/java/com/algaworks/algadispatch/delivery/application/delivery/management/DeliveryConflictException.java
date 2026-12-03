package com.algaworks.algadispatch.delivery.application.delivery.management;

public class DeliveryConflictException extends RuntimeException {
  public DeliveryConflictException() {
    super("Delivery was modified concurrently or is no longer a draft");
  }
}
