package com.algaworks.algadispatch.delivery.infrastructure.quote;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.algaworks.algadispatch.delivery.application.delivery.management.QuoteTimeoutException;
import com.algaworks.algadispatch.delivery.application.delivery.management.QuoteUnavailableException;
import com.algaworks.algadispatch.delivery.domain.model.delivery.QuoteGateway.Quote;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class HttpQuoteGatewayTest {
  @Test
  void translatesSuccessAndInvalidResponse() throws Exception {
    var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/quotes",
        e -> {
          var body = "{\"priceCents\":1620,\"estimatedMinutes\":25}".getBytes();
          e.getResponseHeaders().set("Content-Type", "application/json");
          e.sendResponseHeaders(200, body.length);
          try (var out = e.getResponseBody()) {
            out.write(body);
          }
        });
    server.start();
    try {
      var gateway =
          new HttpQuoteGateway(
              "http://127.0.0.1:" + server.getAddress().getPort(),
              Duration.ofSeconds(2),
              RestClient.builder());
      assertThat(gateway.quote("01001000", "Origem", "01002000", "Destino"))
          .isEqualTo(new Quote(1620, 25));
    } finally {
      server.stop(0);
    }
  }

  @Test
  void deadlineExpiresAndConnectionFailureIsUnavailable() throws Exception {
    var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/quotes",
        e -> {
          try {
            Thread.sleep(1000);
          } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
          }
          e.close();
        });
    server.start();
    int port = server.getAddress().getPort();
    var gateway =
        new HttpQuoteGateway(
            "http://127.0.0.1:" + port, Duration.ofMillis(200), RestClient.builder());
    try {
      assertThatThrownBy(() -> gateway.quote("01001000", "Origem", "01002000", "Destino"))
          .isInstanceOf(QuoteTimeoutException.class);
    } finally {
      server.stop(0);
    }
    assertThatThrownBy(() -> gateway.quote("01001000", "Origem", "01002000", "Destino"))
        .isInstanceOf(QuoteUnavailableException.class);
  }
}
