package com.algaworks.algadispatch.quote.application.quote;

/** Um serviço externo não respondeu a tempo ou não aceitou a conexão (HTTP 504). */
public class GatewayTimeoutException extends RuntimeException {

  public GatewayTimeoutException(String message, Throwable cause) {
    super(message, cause);
  }

  public static class NoResponseException extends GatewayTimeoutException {
    public NoResponseException(String message, Throwable cause) {
      super(message, cause);
    }
  }
}
