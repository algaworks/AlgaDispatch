package com.algaworks.algadispatch.delivery.presentation;

import com.algaworks.algadispatch.delivery.application.delivery.management.DeliveryConflictException;
import com.algaworks.algadispatch.delivery.application.delivery.management.DeliveryNotFoundException;
import com.algaworks.algadispatch.delivery.application.delivery.management.QuoteTimeoutException;
import com.algaworks.algadispatch.delivery.application.delivery.management.QuoteUnavailableException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {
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
  ProblemDetail unavailable() {
    return ProblemDetail.forStatusAndDetail(
        HttpStatus.SERVICE_UNAVAILABLE, "Quote service unavailable");
  }

  @ExceptionHandler(QuoteTimeoutException.class)
  ProblemDetail timeout() {
    return ProblemDetail.forStatusAndDetail(HttpStatus.GATEWAY_TIMEOUT, "Quote service timed out");
  }
}
