package com.algaworks.algadispatch.delivery.infrastructure.outbox;

import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.algaworks.algadispatch.delivery.infrastructure.telemetry.IgnoreMethodObservation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.core.LockAssert;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/** Relay por polling. Sem @Transactional no ciclo: o envio ao broker não segura transação. */
@Component
@ConditionalOnProperty(name = "app.messaging.outbox.dispatcher.enabled", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class OutboxDispatcher {

  private final OutboxMessageRepository repository;
  private final OutboxKafkaSender sender;
  private final OutboxProperties properties;
  private final TransactionTemplate transactionTemplate;

  @Scheduled(
      initialDelayString = "${app.messaging.outbox.poll-interval:PT5S}",
      fixedDelayString = "${app.messaging.outbox.poll-interval:PT5S}")
  @SchedulerLock(name = "outboxDispatcher", lockAtMostFor = OutboxProperties.LOCK_AT_MOST_FOR)
  @IgnoreMethodObservation
  public void dispatch() {
    LockAssert.assertLocked();
    OffsetDateTime deadline = OffsetDateTime.now().plus(properties.getBatchDeadline());
    Set<String> blockedAggregates = new HashSet<>();

    List<OutboxMessage> batch =
        repository.findBatch(OffsetDateTime.now(), PageRequest.of(0, properties.getBatchSize()));

    for (OutboxMessage message : batch) {
      if (OffsetDateTime.now().isAfter(deadline)) {
        log.warn("Outbox batch deadline reached");
        break;
      }

      // Uma falha neste ciclo segura as mensagens seguintes do mesmo agregado.
      if (blockedAggregates.contains(message.getAggregateId())) {
        continue;
      }

      try {
        sender.send(message);
      } catch (OutboxSendException e) {
        if (Thread.currentThread().isInterrupted()) {
          return;
        }
        transactionTemplate.executeWithoutResult(status -> registerFailure(message, e));
        blockedAggregates.add(message.getAggregateId());
        continue;
      }
      transactionTemplate.executeWithoutResult(status -> repository.deleteMessage(message.getId()));
    }
  }

  private void registerFailure(OutboxMessage message, Exception e) {
    int attempts = message.getAttempts() + 1;
    OffsetDateTime now = OffsetDateTime.now();
    OffsetDateTime failedAt = attempts >= properties.getMaxAttempts() ? now : null;

    repository.registerFailure(
        message.getId(), attempts, now.plus(properties.getBackoff()), extractError(e), failedAt);

    if (failedAt != null) {
      log.error(
          "Outbox message {} permanently failed, requires manual intervention", message.getId(), e);
    } else {
      log.warn("Outbox message {} failed, attempt {}", message.getId(), attempts, e);
    }
  }

  private String extractError(Exception e) {
    if (e.getCause() != null) {
      return "Error: %s%nCause: %s".formatted(e.getMessage(), e.getCause().getMessage());
    }
    return "Error: %s".formatted(e.getMessage());
  }
}
