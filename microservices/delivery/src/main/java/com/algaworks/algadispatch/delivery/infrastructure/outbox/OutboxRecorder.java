package com.algaworks.algadispatch.delivery.infrastructure.outbox;

import com.algaworks.algadispatch.delivery.application.delivery.integration.MessagePublishingException;
import com.algaworks.algadispatch.delivery.infrastructure.kafka.KafkaConfig;
import io.opentelemetry.api.trace.propagation.W3CTraceContextPropagator;
import io.opentelemetry.context.Context;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.common.errors.SerializationException;
import org.apache.kafka.common.header.Header;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class OutboxRecorder {

  private final OutboxMessageRepository repository;
  private final JacksonJsonSerializer<Object> outboxJsonSerializer;
  private final Validator validator;

  /** Grava na transação de quem chamou: a mensagem só existe se o agregado também for salvo. */
  @Transactional(propagation = Propagation.MANDATORY)
  public void record(OutboxDraft draft) {
    Object message = draft.payload();
    validate(message);

    Map<String, String> trace = new HashMap<>();

    W3CTraceContextPropagator.getInstance().inject(Context.current(), trace, Map::put);

    RecordHeaders headers = new RecordHeaders();
    byte[] payload;
    try {
      payload = outboxJsonSerializer.serialize(draft.channelName(), headers, message);
    } catch (SerializationException ex) {
      throw new MessagePublishingException("Failed to serialize outbox message", ex);
    }

    OutboxMessage outboxMessage =
        OutboxMessage.builder()
            .channelName(draft.channelName())
            .aggregateId(draft.aggregateId())
            .messageType(readMessageType(headers, draft.expectedMessageType()))
            .idempotencyKey(draft.idempotencyKey())
            .payload(new String(payload, StandardCharsets.UTF_8))
            .traceparent(trace.get("traceparent"))
            .tracestate(trace.get("tracestate"))
            .build();

    repository.save(outboxMessage);
  }

  // Contrato inválido falha aqui e desfaz o caso de uso; depois de gravado, só quebraria o
  // consumidor.
  private void validate(Object message) {
    Set<ConstraintViolation<Object>> violations = validator.validate(message);
    if (!violations.isEmpty()) {
      throw new ConstraintViolationException(violations);
    }
  }

  private String readMessageType(RecordHeaders headers, String expectedType) {
    Header typeId = headers.lastHeader(KafkaConfig.TYPE_ID_HEADER);
    if (typeId == null
        || !expectedType.equals(new String(typeId.value(), StandardCharsets.UTF_8))) {
      throw new MessagePublishingException("Missing or invalid type mapping for " + expectedType);
    }
    return expectedType;
  }
}
