package com.algaworks.algadispatch.dispatch.application.dispatch.management;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DispatchManagementServiceTest {
  @Test
  void routesPublishedCorrectionToDestinationUpdate() {
    var writer = mock(DispatchWriter.class);
    var event = event(DeliveryEvent.Type.DESTINATION_UPDATED, 2);
    when(writer.recordEvent(event)).thenReturn(true);
    new DispatchManagementService(writer).process(event);
    verify(writer).updateDestination(event);
  }

  @Test
  void duplicateEventDoesNotApplyItsEffectAgain() {
    var writer = mock(DispatchWriter.class);
    var event = event(DeliveryEvent.Type.PUBLISHED, 1);
    new DispatchManagementService(writer).process(event);
    verify(writer).recordEvent(event);
    org.mockito.Mockito.verifyNoMoreInteractions(writer);
  }

  @Test
  void rejectsUpdateWithPublicationRevision() {
    var writer = mock(DispatchWriter.class);
    var service = new DispatchManagementService(writer);
    var event = event(DeliveryEvent.Type.DESTINATION_UPDATED, 1);
    assertThatThrownBy(() -> service.process(event)).isInstanceOf(IllegalArgumentException.class);
    verifyNoInteractions(writer);
  }

  private DeliveryEvent event(DeliveryEvent.Type type, int revision) {
    return new DeliveryEvent(
        UUID.randomUUID(),
        type,
        UUID.randomUUID(),
        revision,
        Instant.now(),
        new DeliveryEvent.Address("01002000", "Destino"));
  }
}
