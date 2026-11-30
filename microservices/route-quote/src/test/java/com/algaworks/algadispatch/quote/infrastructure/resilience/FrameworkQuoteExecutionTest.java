package com.algaworks.algadispatch.quote.infrastructure.resilience;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.algaworks.algadispatch.quote.application.quote.BadGatewayException;
import com.algaworks.algadispatch.quote.application.quote.GatewayTimeoutException;
import com.algaworks.algadispatch.quote.application.quote.QuoteOutput;
import com.algaworks.algadispatch.quote.application.quote.QuoteProviderException;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.circuitbreaker.retry.CircuitBreakerRetryPolicy.State;
import org.springframework.cloud.circuitbreaker.retry.FrameworkRetryCircuitBreaker;
import org.springframework.cloud.circuitbreaker.retry.FrameworkRetryCircuitBreakerFactory;

class FrameworkQuoteExecutionTest {
  @Test
  void exhaustsRetriesAndRejectsNextCallWithoutReachingProvider() {
    var fixture = execution(Duration.ofHours(1), true);
    var execution = fixture.execution();
    var calls = new AtomicInteger();
    assertThatThrownBy(
            () ->
                execution.execute(
                    () -> {
                      calls.incrementAndGet();
                      throw new BadGatewayException.ServerErrorException("simulated", null);
                    }))
        .isInstanceOf(BadGatewayException.ServerErrorException.class);
    assertThatThrownBy(() -> execution.execute(() -> new QuoteOutput(1620, 25)))
        .isInstanceOf(QuoteProviderException.class);
    assertThat(calls).hasValue(3);
    assertThat(fixture.state()).isEqualTo(State.OPEN);
  }

  @Test
  void transitionsThroughHalfOpenAndClosesAfterSuccessfulProbe() {
    var fixture = execution(Duration.ZERO, true);
    var execution = fixture.execution();
    assertThatThrownBy(
            () ->
                execution.execute(
                    () -> {
                      throw new BadGatewayException("simulated");
                    }))
        .isInstanceOf(BadGatewayException.class);
    var output =
        execution.execute(
            () -> {
              assertThat(fixture.state()).isEqualTo(State.HALF_OPEN);
              return new QuoteOutput(1620, 25);
            });
    assertThat(output.priceCents()).isEqualTo(1620);
    assertThat(fixture.state()).isEqualTo(State.CLOSED);
  }

  @Test
  void disabledCircuitKeepsRetryingEachRequest() {
    var fixture = execution(Duration.ofHours(1), false);
    var execution = fixture.execution();
    var calls = new AtomicInteger();

    for (int request = 0; request < 2; request++) {
      assertThatThrownBy(
              () ->
                  execution.execute(
                      () -> {
                        calls.incrementAndGet();
                        throw new BadGatewayException.ServerErrorException("simulated", null);
                      }))
          .isInstanceOf(BadGatewayException.ServerErrorException.class);
    }
    assertThat(calls).hasValue(6);
    assertThat(fixture.state()).isEqualTo(State.CLOSED);
  }

  @Test
  void doesNotRetryConnectionFailureWithoutTimeout() {
    var fixture = execution(Duration.ofHours(1), true);
    var execution = fixture.execution();
    var calls = new AtomicInteger();

    assertThatThrownBy(
            () ->
                execution.execute(
                    () -> {
                      calls.incrementAndGet();
                      throw new GatewayTimeoutException.NoResponseException("unreachable", null);
                    }))
        .isInstanceOf(GatewayTimeoutException.NoResponseException.class);
    assertThat(calls).hasValue(1);
  }

  private Fixture execution(Duration openTimeout, boolean enabled) {
    var properties =
        new QuoteResilienceProperties(
            2,
            Duration.ZERO,
            Duration.ZERO,
            1,
            Duration.ofMillis(1),
            openTimeout,
            Duration.ofHours(2),
            enabled);
    var config = new QuoteProviderCircuitBreakerConfig();
    var policy = config.quoteProviderRetryPolicy(properties);
    var factory = new FrameworkRetryCircuitBreakerFactory();
    config.quoteProviderCircuitBreakerCustomizer(properties, policy).customize(factory);
    var breaker = config.quoteProviderCircuitBreaker(factory);
    return new Fixture(new FrameworkQuoteExecution(breaker, policy, properties), breaker);
  }

  private record Fixture(FrameworkQuoteExecution execution, FrameworkRetryCircuitBreaker breaker) {
    State state() {
      return breaker.getCircuitBreakerPolicy().getState();
    }
  }
}
