package com.algaworks.algadispatch.quote.infrastructure.web.config;

import com.algaworks.algadispatch.quote.application.quote.BadGatewayException;
import com.algaworks.algadispatch.quote.application.quote.GatewayTimeoutException;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;

/** Tradução única das falhas de clientes HTTP: sem resposta vira 504; o resto, 502. */
public final class HttpClientFailures {

  private HttpClientFailures() {}

  public static RuntimeException translate(String api, Exception failure) {
    if (causedByTimeout(failure)) {
      return new GatewayTimeoutException(api + " Timeout", failure);
    }
    if (failure instanceof ResourceAccessException) {
      return new GatewayTimeoutException.NoResponseException(api + " Unreachable", failure);
    }
    if (failure instanceof HttpClientErrorException clientError && !isTransient(clientError)) {
      return new BadGatewayException.ClientErrorException(api + " Bad Gateway", failure);
    }
    if (failure instanceof HttpStatusCodeException) {
      return new BadGatewayException.ServerErrorException(api + " Bad Gateway", failure);
    }
    // Sem instância no registro, token negado, corpo ilegível...
    return new BadGatewayException(api + " Bad Gateway", failure);
  }

  /** Recupera a exceção do serviço embrulhada pelo circuit breaker e pelo retry. */
  public static RuntimeException unwrap(String api, Throwable wrapper) {
    for (Throwable cause = wrapper; cause != null; cause = cause.getCause()) {
      if (cause instanceof BadGatewayException badGateway) {
        return badGateway;
      }
      if (cause instanceof GatewayTimeoutException timeout) {
        return timeout;
      }
    }
    return new BadGatewayException(api + " Unavailable", wrapper);
  }

  private static boolean isTransient(HttpClientErrorException error) {
    int status = error.getStatusCode().value();
    return status == HttpStatus.REQUEST_TIMEOUT.value()
        || status == HttpStatus.TOO_MANY_REQUESTS.value();
  }

  private static boolean causedByTimeout(Throwable failure) {
    for (Throwable cause = failure.getCause(); cause != null; cause = cause.getCause()) {
      if (cause instanceof SocketTimeoutException || cause instanceof HttpTimeoutException) {
        return true;
      }
    }
    return false;
  }
}
