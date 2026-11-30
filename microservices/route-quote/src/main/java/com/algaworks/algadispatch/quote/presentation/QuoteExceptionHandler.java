package com.algaworks.algadispatch.quote.presentation;

import com.algaworks.algadispatch.quote.application.quote.BadGatewayException;
import com.algaworks.algadispatch.quote.application.quote.GatewayTimeoutException;
import com.algaworks.algadispatch.quote.application.quote.QuoteProviderException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class QuoteExceptionHandler {
  @ExceptionHandler(BadGatewayException.class)
  ProblemDetail badGateway(BadGatewayException exception) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, exception.getMessage());
  }

  @ExceptionHandler(GatewayTimeoutException.class)
  ProblemDetail gatewayTimeout(GatewayTimeoutException exception) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.GATEWAY_TIMEOUT, exception.getMessage());
  }

  @ExceptionHandler(QuoteProviderException.class)
  ProblemDetail unavailable() {
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.SERVICE_UNAVAILABLE, "Quote provider unavailable");
  }
}
