package com.algaworks.algadispatch.quote.application.quote;

/** Um serviço externo respondeu de um jeito que impede concluir a operação (HTTP 502). */
public class BadGatewayException extends RuntimeException {

  public BadGatewayException(String message) {
    super(message);
  }

  public BadGatewayException(String message, Throwable cause) {
    super(message, cause);
  }

  /** Falha transitória do provedor (5xx, 408, 429): pode ser repetida. */
  public static class ServerErrorException extends BadGatewayException {

    public ServerErrorException(String message, Throwable cause) {
      super(message, cause);
    }
  }

  /** O provedor recusou a requisição (demais 4xx): repetir não adianta. */
  public static class ClientErrorException extends BadGatewayException {

    public ClientErrorException(String message, Throwable cause) {
      super(message, cause);
    }
  }
}
