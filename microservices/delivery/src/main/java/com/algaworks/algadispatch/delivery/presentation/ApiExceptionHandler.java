package com.algaworks.algadispatch.delivery.presentation;

import com.algaworks.algadispatch.delivery.application.delivery.management.DeliveryConflictException;
import com.algaworks.algadispatch.delivery.application.delivery.management.DeliveryNotFoundException;
import com.algaworks.algadispatch.delivery.application.delivery.management.QuoteTimeoutException;
import com.algaworks.algadispatch.delivery.application.delivery.management.QuoteUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

  @ExceptionHandler(DeliveryNotFoundException.class)
  ProblemDetail notFound() {
    return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Delivery not found");
  }

  @ExceptionHandler({DeliveryConflictException.class, OptimisticLockingFailureException.class})
  ProblemDetail conflict() {
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.CONFLICT, "Delivery was modified concurrently");
  }

  @ExceptionHandler(QuoteUnavailableException.class)
  ProblemDetail unavailable(QuoteUnavailableException e) {
    log.error("Quote service unavailable", e);
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.SERVICE_UNAVAILABLE, "Quote service unavailable");
  }

  @ExceptionHandler(QuoteTimeoutException.class)
  ProblemDetail timeout(QuoteTimeoutException e) {
    log.error("Quote service timeout", e);
    return ProblemDetail.forStatusAndDetail(HttpStatus.GATEWAY_TIMEOUT, "Quote service timed out");
  }
}
