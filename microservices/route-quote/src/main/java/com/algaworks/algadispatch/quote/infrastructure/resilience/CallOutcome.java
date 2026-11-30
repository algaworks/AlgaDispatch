package com.algaworks.algadispatch.quote.infrastructure.resilience;

import com.algaworks.algadispatch.quote.application.quote.BadGatewayException;
import java.util.function.Supplier;

/**
 * Resultado de uma chamada protegida por circuit breaker. A recusa do provedor (4xx) volta como
 * valor, para não abrir o circuito para todo mundo, e é relançada do lado de fora.
 */
public record CallOutcome<T>(T value, BadGatewayException.ClientErrorException rejection) {

  public static <T> CallOutcome<T> of(Supplier<T> call) {
    try {
      return success(call.get());
    } catch (BadGatewayException.ClientErrorException e) {
      return new CallOutcome<>(null, e);
    }
  }

  public static <T> CallOutcome<T> success(T value) {
    return new CallOutcome<>(value, null);
  }

  public T getOrThrow() {
    if (rejection != null) {
      throw rejection;
    }
    return value;
  }
}
