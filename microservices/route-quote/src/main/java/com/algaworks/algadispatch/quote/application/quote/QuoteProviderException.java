package com.algaworks.algadispatch.quote.application.quote;

public class QuoteProviderException extends IllegalStateException {
  public QuoteProviderException(Throwable cause) {
    super("Quote provider unavailable", cause);
  }
}
