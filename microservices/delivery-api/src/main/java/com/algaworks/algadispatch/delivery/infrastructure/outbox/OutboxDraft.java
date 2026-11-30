package com.algaworks.algadispatch.delivery.infrastructure.outbox;

import java.util.UUID;
import lombok.Builder;

/**
 * Entrada do recorder: destino, chave, chave de idempotência e tipo esperado e o objeto ainda não
 * serializado.
 */
@Builder
public record OutboxDraft(
    String channelName,
    String aggregateId,
    UUID idempotencyKey,
    String expectedMessageType,
    Object payload) {}
