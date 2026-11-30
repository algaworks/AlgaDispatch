package com.algaworks.algadispatch.quote.application.quote;

import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class QuoteApplicationService {
  private static final Logger log = LoggerFactory.getLogger(QuoteApplicationService.class);
  private final QuoteProvider provider;
  private final QuoteExecution execution;

  public QuoteApplicationService(QuoteProvider provider, QuoteExecution execution) {
    this.provider = provider;
    this.execution = execution;
  }

  public QuoteOutput calculate(String destinationPostalCode) {
    var attempt = new AtomicInteger();
    return execution.execute(
        () -> {
          attempt.incrementAndGet();
          try {
            final QuoteOutput result = provider.quote(destinationPostalCode, attempt.get());
            log.atInfo()
                .addKeyValue("attempt", attempt.get())
                .addKeyValue("result", "success")
                .log("Quote provider attempt completed");
            return result;
          } catch (TimeoutException | GatewayTimeoutException ex) {
            log.atWarn()
                .addKeyValue("attempt", attempt.get())
                .addKeyValue("result", "timeout")
                .log("Quote provider attempt timed out");
            if (ex instanceof GatewayTimeoutException gatewayTimeout) {
              throw gatewayTimeout;
            }
            throw new GatewayTimeoutException("Quote provider timeout", ex);
          } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Quote attempt interrupted", ex);
          } catch (RuntimeException ex) {
            log.atWarn()
                .addKeyValue("attempt", attempt.get())
                .addKeyValue("result", "error")
                .log("Quote provider attempt failed");
            throw ex;
          }
        });
  }
}
