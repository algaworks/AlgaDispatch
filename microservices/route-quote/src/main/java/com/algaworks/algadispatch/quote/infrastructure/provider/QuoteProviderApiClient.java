package com.algaworks.algadispatch.quote.infrastructure.provider;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.PostExchange;

/** Cliente declarativo: só o contrato HTTP. Sem regra e sem tratamento de erro. */
public interface QuoteProviderApiClient {

  @PostExchange(
      url = "/quotes",
      contentType = MediaType.APPLICATION_JSON_VALUE,
      accept = MediaType.APPLICATION_JSON_VALUE)
  QuoteProviderResponse calculate(@RequestBody QuoteProviderRequest request);
}
