package com.algaworks.algadispatch.dispatch.infrastructure.kafka;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.algaworks.algadispatch.dispatch.application.dispatch.integration.DeliveryAddress;
import com.algaworks.algadispatch.dispatch.application.dispatch.integration.DeliveryDestinationUpdatedIntegrationEvent;
import com.algaworks.algadispatch.dispatch.application.dispatch.integration.DeliveryDraftedIntegrationEvent;
import com.algaworks.algadispatch.dispatch.application.dispatch.integration.DeliveryPublishedIntegrationEvent;
import com.algaworks.algadispatch.dispatch.application.dispatch.management.DispatchEventProcessor;
import com.algaworks.algadispatch.dispatch.application.dispatch.management.DispatchManagementService;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.Acknowledgment;

class DeliveryEventListenerTest {
  private static final DeliveryPublishedIntegrationEvent PUBLICATION =
      new DeliveryPublishedIntegrationEvent(
          UUID.randomUUID(),
          UUID.randomUUID(),
          1,
          Instant.now(),
          new DeliveryAddress("02002000", "Destino"));

  @Test
  void acknowledgesOnlyAfterSuccessfulProcessing() {
    var service = mock(DispatchManagementService.class);
    org.mockito.Mockito.when(service.process(any()))
        .thenReturn(DispatchManagementService.Result.APPLIED);
    var acknowledgment = mock(Acknowledgment.class);
    listener(service).receive(PUBLICATION, acknowledgment);
    var order = org.mockito.Mockito.inOrder(service, acknowledgment);
    order.verify(service).process(any());
    order.verify(acknowledgment).acknowledge();
  }

  @Test
  void failedProcessingDoesNotAcknowledge() {
    var service = mock(DispatchManagementService.class);
    var acknowledgment = mock(Acknowledgment.class);
    doThrow(new IllegalStateException("failure")).when(service).process(any());
    assertThatThrownBy(() -> listener(service).receive(PUBLICATION, acknowledgment))
        .isInstanceOf(IllegalStateException.class);
    verifyNoInteractions(acknowledgment);
  }

  @Test
  void acknowledgesDraftWithoutProcessingDispatch() {
    var service = mock(DispatchManagementService.class);
    var acknowledgment = mock(Acknowledgment.class);
    var draft =
        new DeliveryDraftedIntegrationEvent(UUID.randomUUID(), UUID.randomUUID(), Instant.now());

    listener(service).receive(draft, acknowledgment);

    verify(acknowledgment).acknowledge();
    verifyNoInteractions(service);
  }

  @Test
  void routesDestinationUpdateAndAcknowledges() {
    var service = mock(DispatchManagementService.class);
    var acknowledgment = mock(Acknowledgment.class);
    var update =
        new DeliveryDestinationUpdatedIntegrationEvent(
            UUID.randomUUID(),
            UUID.randomUUID(),
            2,
            Instant.now(),
            new DeliveryAddress("01002000", "Novo destino"));
    org.mockito.Mockito.when(service.process(update.toInput()))
        .thenReturn(DispatchManagementService.Result.APPLIED);

    listener(service).receive(update, acknowledgment);

    var order = org.mockito.Mockito.inOrder(service, acknowledgment);
    order.verify(service).process(update.toInput());
    order.verify(acknowledgment).acknowledge();
  }

  private DeliveryEventListener listener(DispatchManagementService service) {
    return new DeliveryEventListener(new DispatchEventProcessor(service));
  }
}
