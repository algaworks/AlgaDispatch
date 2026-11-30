package com.algaworks.algadispatch.quote.infrastructure.provider;

import com.algaworks.algadispatch.quote.application.quote.BadGatewayException;
import com.algaworks.algadispatch.quote.application.quote.QuoteOutput;
import com.algaworks.algadispatch.quote.application.quote.QuoteProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
    name = "lab.quote.provider.mode",
    havingValue = "http",
    matchIfMissing = true)
public class HttpQuoteProvider implements QuoteProvider {
  private final QuoteProviderApiGateway gateway;

  HttpQuoteProvider(QuoteProviderApiGateway gateway) {
    this.gateway = gateway;
  }

  @Override
  public QuoteOutput quote(String destinationPostalCode, int attempt) {
    var response = gateway.calculate(new QuoteProviderRequest(destinationPostalCode, attempt));
    if (response == null || response.priceCents() <= 0 || response.estimatedMinutes() <= 0) {
      throw new BadGatewayException("Invalid quote provider response");
    }
    return new QuoteOutput(response.priceCents(), response.estimatedMinutes());
  }
}
