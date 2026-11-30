package com.algaworks.algadispatch.quote.application.quote;

import java.util.function.Supplier;

public interface QuoteExecution {
  QuoteOutput execute(Supplier<QuoteOutput> attempt);
}
