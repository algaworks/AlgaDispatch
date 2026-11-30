package com.algaworks.algadispatch.delivery.infrastructure.outbox;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Validated
@Component
@Data
@ConfigurationProperties("app.messaging.outbox")
public class OutboxProperties {

  /** Teto do lock do dispatcher. Um ciclo precisa terminar antes disso. */
  public static final String LOCK_AT_MOST_FOR = "PT5M";

  @NotNull @Valid private Dispatcher dispatcher = new Dispatcher();

  @NotNull private Duration sendTimeout = Duration.ofSeconds(35);

  @Min(1)
  private int batchSize = 100;

  @NotNull private Duration pollInterval = Duration.ofSeconds(5);

  @Min(1)
  private int maxAttempts = 10;

  @NotNull private Duration backoff = Duration.ofSeconds(5);

  @NotNull private Duration batchDeadline = Duration.ofMinutes(3);

  @AssertTrue(message = "Intervalos devem ser positivos. O backoff aceita zero.")
  public boolean isTimingValid() {
    return (pollInterval == null || pollInterval.isPositive())
        && (sendTimeout == null || sendTimeout.isPositive())
        && (batchDeadline == null || batchDeadline.isPositive())
        && (backoff == null || !backoff.isNegative());
  }

  @Data
  public static class Dispatcher {
    /** Este processo lê a tabela e envia. */
    private boolean enabled;
  }
}
