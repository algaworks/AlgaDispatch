package com.algaworks.algadispatch.delivery.application.delivery.integration;

public class MessagePublishingException extends RuntimeException {
  public MessagePublishingException(String message) {
    super(message);
  }

  public MessagePublishingException(String message, Throwable cause) {
    super(message, cause);
  }
}
