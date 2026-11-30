package com.algaworks.algadispatch.quote.infrastructure.resilience;

import com.algaworks.algadispatch.quote.application.quote.QuoteExecution;
import com.algaworks.algadispatch.quote.application.quote.QuoteOutput;
import com.algaworks.algadispatch.quote.application.quote.QuoteProviderException;
import com.algaworks.algadispatch.quote.infrastructure.web.config.HttpClientFailures;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.circuitbreaker.retry.CircuitBreakerRetryPolicy.State;
import org.springframework.cloud.circuitbreaker.retry.FrameworkRetryCircuitBreaker;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.stereotype.Component;

@Component
public class FrameworkQuoteExecution implements QuoteExecution {
  private static final Logger log = LoggerFactory.getLogger(FrameworkQuoteExecution.class);
  private final FrameworkRetryCircuitBreaker breaker;
  private final RetryTemplate retry;
  private final boolean breakerEnabled;

  public FrameworkQuoteExecution(
      FrameworkRetryCircuitBreaker breaker,
      RetryPolicy quoteProviderRetryPolicy,
      QuoteResilienceProperties properties) {
    this.breaker = breaker;
    this.retry = new RetryTemplate(quoteProviderRetryPolicy);
    this.breakerEnabled = properties.breakerEnabled();
  }

  @Override
  public QuoteOutput execute(Supplier<QuoteOutput> attempt) {
    var called = new AtomicBoolean();
    Supplier<CallOutcome<QuoteOutput>> measured =
        () -> {
          called.set(true);
          if (breakerEnabled && breaker.getCircuitBreakerPolicy().getState() == State.HALF_OPEN) {
            log.info("Quote provider circuit half-open probe");
          }
          return CallOutcome.of(attempt);
        };
    try {
      return (breakerEnabled ? breaker.run(measured) : retry.invoke(measured)).getOrThrow();
    } catch (RuntimeException exception) {
      log.atWarn()
          .addKeyValue("circuit_state", breaker.getCircuitBreakerPolicy().getState())
          .addKeyValue("result", called.get() ? "failed" : "rejected")
          .log("Quote execution unavailable");
      throw called.get()
          ? HttpClientFailures.unwrap("Quote provider", exception)
          : new QuoteProviderException(exception);
    }
  }
}
