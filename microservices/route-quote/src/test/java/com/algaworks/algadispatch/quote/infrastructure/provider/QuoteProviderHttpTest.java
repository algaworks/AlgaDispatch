package com.algaworks.algadispatch.quote.infrastructure.provider;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalToJson;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.cloud.circuitbreaker.retry.CircuitBreakerRetryPolicy.State;
import org.springframework.cloud.circuitbreaker.retry.FrameworkRetryCircuitBreaker;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClient;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
      "lab.quote.resilience.breaker-enabled=true",
      "lab.quote.resilience.delay=0ms",
      "lab.quote.resilience.jitter=0ms",
      "lab.quote.resilience.open-timeout=30s",
      "lab.quote.provider.timeout=600ms"
    })
class QuoteProviderHttpTest {
  private static final String QUOTES = "/quotes";
  private static final String ROUTE =
      """
      {
        "origin":{"postalCode":"01001000","addressLine":"Origem"},
        "destination":{"postalCode":"01002000","addressLine":"Destino"}
      }
      """;

  @RegisterExtension
  static final WireMockExtension PROVIDER =
      WireMockExtension.newInstance()
          .options(
              wireMockConfig().dynamicPort().usingFilesUnderClasspath("wiremock/quote-provider"))
          .build();

  @DynamicPropertySource
  static void providerProperties(DynamicPropertyRegistry registry) {
    registry.add("lab.quote.provider.url", PROVIDER::baseUrl);
  }

  @Autowired private FrameworkRetryCircuitBreaker breaker;
  @LocalServerPort private int port;

  @BeforeEach
  void resetCircuit() {
    breaker.getCircuitBreakerPolicy().reset();
  }

  @Test
  void mapsTheRequestAndProviderResponse() {
    var response = requestQuote();

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).contains("\"priceCents\":1620", "\"estimatedMinutes\":25");
    PROVIDER.verify(
        1,
        postRequestedFor(urlEqualTo(QUOTES))
            .withRequestBody(equalToJson("{\"postalCode\":\"01002000\",\"attempt\":1}")));
  }

  @ParameterizedTest
  @ValueSource(ints = {400, 404})
  void permanentRefusalMakesOneAttemptAndLeavesCircuitClosed(int status) {
    final var refusal = PROVIDER.stubFor(post(QUOTES).willReturn(aResponse().withStatus(status)));

    assertThat(requestQuote().getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY);
    PROVIDER.verify(1, postRequestedFor(urlEqualTo(QUOTES)));
    assertThat(breaker.getCircuitBreakerPolicy().getState()).isEqualTo(State.CLOSED);
    PROVIDER.removeStub(refusal);

    assertThat(requestQuote().getStatusCode()).isEqualTo(HttpStatus.OK);
  }

  @ParameterizedTest
  @ValueSource(ints = {408, 429, 503})
  void transientResponseRetriesAndOpensCircuit(int status) {
    PROVIDER.stubFor(post(QUOTES).willReturn(aResponse().withStatus(status)));

    assertThat(requestQuote().getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY);
    assertThat(requestQuote().getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    PROVIDER.verify(3, postRequestedFor(urlEqualTo(QUOTES)));
    assertThat(breaker.getCircuitBreakerPolicy().getState()).isEqualTo(State.OPEN);
  }

  @Test
  void readTimeoutRetriesAndReturnsGatewayTimeout() {
    PROVIDER.stubFor(post(QUOTES).willReturn(okJson("{}").withFixedDelay(1600)));

    assertThat(requestQuote().getStatusCode()).isEqualTo(HttpStatus.GATEWAY_TIMEOUT);
    PROVIDER.verify(3, postRequestedFor(urlEqualTo(QUOTES)));
  }

  @Test
  void invalidResponseOpensCircuitAfterOneAttempt() {
    PROVIDER.stubFor(post(QUOTES).willReturn(okJson("{}")));

    assertThat(requestQuote().getStatusCode()).isEqualTo(HttpStatus.BAD_GATEWAY);
    assertThat(requestQuote().getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    PROVIDER.verify(1, postRequestedFor(urlEqualTo(QUOTES)));
  }

  private ResponseEntity<String> requestQuote() {
    return client()
        .post()
        .uri(QUOTES)
        .contentType(MediaType.APPLICATION_JSON)
        .body(ROUTE)
        .retrieve()
        .onStatus(status -> status.isError(), (request, response) -> {})
        .toEntity(String.class);
  }

  private RestClient client() {
    return RestClient.create("http://localhost:" + port);
  }
}
