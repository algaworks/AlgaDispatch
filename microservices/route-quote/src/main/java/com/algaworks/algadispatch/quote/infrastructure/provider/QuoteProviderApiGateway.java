package com.algaworks.algadispatch.quote.infrastructure.provider;

import com.algaworks.algadispatch.quote.infrastructure.web.config.HttpClientFailures;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

@Component
@ConditionalOnProperty(
    name = "lab.quote.provider.mode",
    havingValue = "http",
    matchIfMissing = true)
class QuoteProviderApiGateway {
  private final QuoteProviderApiClient client;

  QuoteProviderApiGateway(QuoteProviderApiClient client) {
    this.client = client;
  }

  QuoteProviderResponse calculate(QuoteProviderRequest request) {
    try {
      return client.calculate(request);
    } catch (RestClientException failure) {
      throw HttpClientFailures.translate("Quote provider", failure);
    }
  }
}
