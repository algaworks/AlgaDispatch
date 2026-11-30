package com.algaworks.algadispatch.quote.application.quote;

import java.util.concurrent.TimeoutException;

public interface QuoteProvider {
  QuoteOutput quote(String destinationPostalCode, int attempt)
      throws TimeoutException, InterruptedException;
}
