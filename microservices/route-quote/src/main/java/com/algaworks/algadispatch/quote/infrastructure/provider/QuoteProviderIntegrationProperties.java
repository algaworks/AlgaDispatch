package com.algaworks.algadispatch.quote.infrastructure.provider;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("lab.quote.provider")
record QuoteProviderIntegrationProperties(
    @NotNull @DefaultValue("http://localhost:8083") URI url,
    @NotNull @DefaultValue("600ms") Duration timeout) {

  @AssertTrue(message = "quote provider URL must be an absolute HTTP or HTTPS URL")
  public boolean isHttpUrl() {
    return url != null
        && url.getHost() != null
        && ("http".equalsIgnoreCase(url.getScheme()) || "https".equalsIgnoreCase(url.getScheme()));
  }

  @AssertTrue(message = "quote provider timeout must be positive")
  public boolean isPositiveTimeout() {
    return timeout != null && !timeout.isZero() && !timeout.isNegative();
  }
}
