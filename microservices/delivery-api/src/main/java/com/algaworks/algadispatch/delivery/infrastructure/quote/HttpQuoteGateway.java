package com.algaworks.algadispatch.delivery.infrastructure.quote;

import com.algaworks.algadispatch.delivery.application.delivery.management.QuoteTimeoutException;
import com.algaworks.algadispatch.delivery.application.delivery.management.QuoteUnavailableException;
import com.algaworks.algadispatch.delivery.domain.model.delivery.QuoteGateway;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class HttpQuoteGateway implements QuoteGateway {
  private final RestClient client;

  public HttpQuoteGateway(
      @Value("${quote.base-url}") String baseUrl,
      @Value("${quote.timeout}") Duration timeout,
      RestClient.Builder builder) {
    if (timeout.isNegative() || timeout.isZero()) {
      throw new IllegalArgumentException("quote.timeout must be positive");
    }
    var factory =
        new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(timeout).build());
    factory.setReadTimeout(timeout);
    this.client = builder.baseUrl(URI.create(baseUrl).toString()).requestFactory(factory).build();
  }

  public Quote quote(String op, String oa, String dp, String da) {
    try {
      var result =
          client
              .post()
              .uri("/quotes")
              .body(new Route(new Address(op, oa), new Address(dp, da)))
              .retrieve()
              .body(Quote.class);
      if (result == null || result.priceCents() <= 0 || result.estimatedMinutes() <= 0) {
        throw new QuoteUnavailableException(new IOException("Invalid quote response"));
      }
      return result;
    } catch (ResourceAccessException e) {
      for (Throwable cause = e; cause != null; cause = cause.getCause()) {
        if (cause instanceof HttpTimeoutException || cause instanceof SocketTimeoutException) {
          throw new QuoteTimeoutException(e);
        }
      }
      throw new QuoteUnavailableException(e);
    } catch (RestClientException e) {
      throw new QuoteUnavailableException(e);
    }
  }

  record Address(String postalCode, String addressLine) {}

  record Route(Address origin, Address destination) {}
}
