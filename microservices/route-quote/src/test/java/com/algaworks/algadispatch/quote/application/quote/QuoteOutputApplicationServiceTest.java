package com.algaworks.algadispatch.quote.application.quote;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.algaworks.algadispatch.quote.infrastructure.provider.HealthyQuoteProvider;
import com.algaworks.algadispatch.quote.infrastructure.resilience.FrameworkQuoteExecution;
import com.algaworks.algadispatch.quote.infrastructure.resilience.QuoteProviderCircuitBreakerConfig;
import com.algaworks.algadispatch.quote.infrastructure.resilience.QuoteResilienceProperties;
import java.time.Duration;
import java.util.concurrent.TimeoutException;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.circuitbreaker.retry.FrameworkRetryCircuitBreakerFactory;

class QuoteOutputApplicationServiceTest {
  @Test
  void calculatesBothRoutes() {
    var service = service(new HealthyQuoteProvider());
    assertThat(service.calculate("01002000")).isEqualTo(new QuoteOutput(1620, 25));
    assertThat(service.calculate("02002000")).isEqualTo(new QuoteOutput(2200, 40));
  }

  @Test
  void retriesTwiceForAffectedDestinationsAndPreservesQuotes() {
    var healthy = new HealthyQuoteProvider();
    var service =
        service(
            (postalCode, attempt) -> {
              if (postalCode.startsWith("01") && attempt <= 2) {
                throw new TimeoutException("simulated provider timeout");
              }
              return healthy.quote(postalCode, attempt);
            });
    assertThat(service.calculate("01002000")).isEqualTo(new QuoteOutput(1620, 25));
    assertThat(service.calculate("02002000")).isEqualTo(new QuoteOutput(2200, 40));
  }

  @Test
  void stopsAfterThreeTimeouts() {
    var service =
        service(
            (postalCode, attempt) -> {
              throw new TimeoutException("unavailable");
            });
    assertThatThrownBy(() -> service.calculate("01002000"))
        .isInstanceOf(GatewayTimeoutException.class);
  }

  private QuoteApplicationService service(QuoteProvider provider) {
    var properties =
        new QuoteResilienceProperties(
            2,
            Duration.ZERO,
            Duration.ZERO,
            1,
            Duration.ofMillis(1),
            Duration.ofSeconds(10),
            Duration.ofHours(1),
            true);
    var config = new QuoteProviderCircuitBreakerConfig();
    var policy = config.quoteProviderRetryPolicy(properties);
    var factory = new FrameworkRetryCircuitBreakerFactory();
    config.quoteProviderCircuitBreakerCustomizer(properties, policy).customize(factory);
    return new QuoteApplicationService(
        provider,
        new FrameworkQuoteExecution(
            config.quoteProviderCircuitBreaker(factory), policy, properties));
  }
}
