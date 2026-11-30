package com.algaworks.algadispatch.quote.infrastructure.resilience;

import com.algaworks.algadispatch.quote.application.quote.BadGatewayException;
import com.algaworks.algadispatch.quote.application.quote.GatewayTimeoutException;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.circuitbreaker.retry.FrameworkRetryCircuitBreaker;
import org.springframework.cloud.circuitbreaker.retry.FrameworkRetryCircuitBreakerFactory;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.retry.RetryPolicy;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(QuoteResilienceProperties.class)
public class QuoteProviderCircuitBreakerConfig {
  static final String CIRCUIT_ID = "quote-provider";

  @Bean
  public RetryPolicy quoteProviderRetryPolicy(QuoteResilienceProperties properties) {
    return RetryPolicy.builder()
        .maxRetries(properties.maxRetries())
        .delay(properties.delay())
        .jitter(properties.jitter())
        .multiplier(properties.multiplier())
        .maxDelay(properties.maxDelay())
        .includes(GatewayTimeoutException.class, BadGatewayException.ServerErrorException.class)
        .excludes(GatewayTimeoutException.NoResponseException.class)
        .build();
  }

  @Bean
  public Customizer<FrameworkRetryCircuitBreakerFactory> quoteProviderCircuitBreakerCustomizer(
      QuoteResilienceProperties properties, RetryPolicy quoteProviderRetryPolicy) {
    return factory ->
        factory.configure(
            builder ->
                builder
                    .retryPolicy(quoteProviderRetryPolicy)
                    .openTimeout(properties.openTimeout())
                    .resetTimeout(properties.resetTimeout())
                    .build(),
            CIRCUIT_ID);
  }

  @Bean
  public FrameworkRetryCircuitBreaker quoteProviderCircuitBreaker(
      CircuitBreakerFactory<?, ?> factory) {
    return (FrameworkRetryCircuitBreaker) factory.create(CIRCUIT_ID);
  }
}
