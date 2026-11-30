package com.algaworks.algadispatch.delivery.infrastructure.outbox;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(
    properties = {
      "app.messaging.outbox.dispatcher.enabled=true",
      "app.messaging.outbox.poll-interval=PT1H",
      "app.messaging.outbox.max-attempts=2",
      "app.messaging.outbox.backoff=PT0S",
      "app.messaging.outbox.batch-size=3",
      "spring.kafka.admin.auto-create=false"
    })
@Testcontainers
class OutboxDispatcherIntegrationTest {

  @Container @ServiceConnection
  static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

  @Autowired OutboxDispatcher dispatcher;
  @Autowired OutboxMessageRepository repository;
  @Autowired TransactionTemplate transactionTemplate;
  @MockitoBean OutboxKafkaSender sender;

  @BeforeEach
  void cleanUp() {
    repository.deleteAllInBatch();
  }

  @Test
  void givenPendingMessage_whenDispatch_shouldSendAndDelete() {
    save("agg-1");
    doAnswer(
            invocation -> {
              assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
              return null;
            })
        .when(sender)
        .send(any());

    dispatcher.dispatch();

    verify(sender).send(any(OutboxMessage.class));
    assertThat(repository.count()).isZero();
  }

  @Test
  void givenBurstOfSameAggregate_whenDispatch_shouldSendInCreationOrder() {
    List<UUID> created =
        transactionTemplate.execute(
            status -> {
              List<UUID> ids = new ArrayList<>();
              for (int i = 0; i < 3; i++) {
                ids.add(repository.save(newMessage("agg-1")).getId());
              }
              return ids;
            });

    dispatcher.dispatch();

    ArgumentCaptor<OutboxMessage> sent = ArgumentCaptor.forClass(OutboxMessage.class);
    verify(sender, times(3)).send(sent.capture());
    assertThat(sent.getAllValues())
        .extracting(OutboxMessage::getId)
        .containsExactlyElementsOf(created);
  }

  @Test
  void givenSendFailure_whenDispatch_shouldRegisterAttemptAndKeepMessage() {
    save("agg-1");
    doThrow(new OutboxSendException("broker down")).when(sender).send(any());

    dispatcher.dispatch();

    assertThat(repository.findAll())
        .singleElement()
        .satisfies(
            message -> {
              assertThat(message.getAttempts()).isEqualTo(1);
              assertThat(message.getLastError()).contains("broker down");
              assertThat(message.getFailedAt()).isNull();
            });
  }

  @Test
  void givenMaxAttemptsReached_whenDispatch_shouldMarkFailedAndStopRetrying() {
    save("agg-1");
    doThrow(new OutboxSendException("broker down")).when(sender).send(any());

    dispatcher.dispatch();
    dispatcher.dispatch();
    dispatcher.dispatch();

    verify(sender, times(2)).send(any());
    assertThat(repository.findAll())
        .singleElement()
        .satisfies(message -> assertThat(message.getFailedAt()).isNotNull());
  }

  @Test
  void givenFailureOnAggregate_whenDispatch_shouldHoldItsNextMessagesOnly() {
    save("agg-1");
    save("agg-1");
    save("agg-2");
    doThrow(new OutboxSendException("x"))
        .when(sender)
        .send(argThat(message -> message != null && message.getAggregateId().equals("agg-1")));

    dispatcher.dispatch();

    verify(sender, times(1)).send(argThat(message -> message.getAggregateId().equals("agg-1")));
    verify(sender, times(1)).send(argThat(message -> message.getAggregateId().equals("agg-2")));
  }

  @Test
  void givenDeadMessagesFillingTheBatch_whenDispatch_shouldStillSendHealthyOnes() {
    for (int i = 0; i < 3; i++) {
      markAsFailed(save("dead-" + i));
    }
    save("dead-0");
    save("healthy");

    dispatcher.dispatch();

    verify(sender, times(1)).send(argThat(message -> message.getAggregateId().equals("healthy")));
    verify(sender, never()).send(argThat(message -> message.getAggregateId().startsWith("dead")));
  }

  @Test
  void givenMessageInBackoff_shouldSkipItsAggregateAndSendOtherAggregates() {
    var pending = save("agg-1");
    save("agg-1");
    save("agg-2");
    transactionTemplate.executeWithoutResult(
        status ->
            repository.registerFailure(
                pending.getId(), 1, OffsetDateTime.now().plusHours(1), "broker down", null));

    dispatcher.dispatch();

    ArgumentCaptor<OutboxMessage> sent = ArgumentCaptor.forClass(OutboxMessage.class);
    verify(sender).send(sent.capture());
    assertThat(sent.getValue().getAggregateId()).isEqualTo("agg-2");
    assertThat(repository.count()).isEqualTo(2);
  }

  private OutboxMessage save(String aggregateId) {
    return transactionTemplate.execute(status -> repository.save(newMessage(aggregateId)));
  }

  private void markAsFailed(OutboxMessage message) {
    transactionTemplate.executeWithoutResult(
        status ->
            repository.registerFailure(
                message.getId(), 2, message.getCreatedAt(), "dead", message.getCreatedAt()));
  }

  private OutboxMessage newMessage(String aggregateId) {
    return OutboxMessage.builder()
        .channelName("sample.events")
        .aggregateId(aggregateId)
        .messageType("Test.SamplePayload")
        .idempotencyKey(UUID.randomUUID())
        .payload("{}")
        .build();
  }
}
