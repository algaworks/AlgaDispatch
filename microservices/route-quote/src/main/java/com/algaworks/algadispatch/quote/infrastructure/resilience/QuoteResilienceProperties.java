package com.algaworks.algadispatch.quote.infrastructure.resilience;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("lab.quote.resilience")
public record QuoteResilienceProperties(
    @DefaultValue("2") int maxRetries,
    @DefaultValue("100ms") Duration delay,
    @DefaultValue("50ms") Duration jitter,
    @DefaultValue("2") double multiplier,
    @DefaultValue("500ms") Duration maxDelay,
    @DefaultValue("10s") Duration openTimeout,
    @DefaultValue("1h") Duration resetTimeout,
    @DefaultValue("false") boolean breakerEnabled) {}
