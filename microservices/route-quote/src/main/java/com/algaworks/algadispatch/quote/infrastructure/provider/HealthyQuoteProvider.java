package com.algaworks.algadispatch.quote.infrastructure.provider;

import com.algaworks.algadispatch.quote.application.quote.QuoteOutput;
import com.algaworks.algadispatch.quote.application.quote.QuoteProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "lab.quote.provider.mode", havingValue = "fake")
public class HealthyQuoteProvider implements QuoteProvider {
  public QuoteOutput quote(String postalCode, int attempt) {
    return calculate(postalCode);
  }

  static QuoteOutput calculate(String postalCode) {
    return postalCode.startsWith("01") ? new QuoteOutput(1620, 25) : new QuoteOutput(2200, 40);
  }
}
