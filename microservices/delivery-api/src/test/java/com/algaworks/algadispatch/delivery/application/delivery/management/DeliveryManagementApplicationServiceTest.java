package com.algaworks.algadispatch.delivery.application.delivery.management;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.algaworks.algadispatch.delivery.domain.model.delivery.Delivery;
import com.algaworks.algadispatch.delivery.domain.model.delivery.DeliveryRepository;
import com.algaworks.algadispatch.delivery.domain.model.delivery.QuoteGateway;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class DeliveryManagementApplicationServiceTest {
  @Test
  void correctionQuotesOutsideWriterAndPassesOriginalVersion() {
    var gateway = mock(QuoteGateway.class);
    final var writer = mock(DeliveryWriter.class);
    var repository = mock(DeliveryRepository.class);
    var delivery = Delivery.draft("01001000", "Origem", "02002000", "Destino", 2200, 40);
    ReflectionTestUtils.setField(delivery, "version", 3L);
    var destination = new CreateDeliveryInput.Address("01002000", "Novo destino");
    var quote = new QuoteGateway.Quote(1620, 25);
    when(repository.findById(delivery.getId())).thenReturn(Optional.of(delivery));
    when(gateway.quote("01001000", "Origem", "01002000", "Novo destino")).thenReturn(quote);
    var service = new DeliveryManagementApplicationService(gateway, writer, repository);

    service.correctDestination(delivery.getId(), destination);

    verify(writer).correctDestination(delivery.getId(), 3L, destination, quote);
  }

  @Test
  void unchangedDestinationSkipsQuoteAndStillChecksVersion() {
    var gateway = mock(QuoteGateway.class);
    final var writer = mock(DeliveryWriter.class);
    var repository = mock(DeliveryRepository.class);
    var delivery = Delivery.draft("01001000", "Origem", "02002000", "Destino", 2200, 40);
    ReflectionTestUtils.setField(delivery, "version", 1L);
    var destination = new CreateDeliveryInput.Address("02002000", "Destino");
    when(repository.findById(delivery.getId())).thenReturn(Optional.of(delivery));

    new DeliveryManagementApplicationService(gateway, writer, repository)
        .correctDestination(delivery.getId(), destination);

    verifyNoInteractions(gateway);
    verify(writer).correctDestination(delivery.getId(), 1L, destination, null);
  }

  @Test
  void correctionQuoteFailureDoesNotWrite() {
    var gateway = mock(QuoteGateway.class);
    final var writer = mock(DeliveryWriter.class);
    var repository = mock(DeliveryRepository.class);
    var delivery = Delivery.draft("01001000", "Origem", "02002000", "Destino", 2200, 40);
    when(repository.findById(delivery.getId())).thenReturn(Optional.of(delivery));
    when(gateway.quote(anyString(), anyString(), anyString(), anyString()))
        .thenThrow(new QuoteTimeoutException(new RuntimeException()));
    var service = new DeliveryManagementApplicationService(gateway, writer, repository);

    assertThatThrownBy(
            () ->
                service.correctDestination(
                    delivery.getId(), new CreateDeliveryInput.Address("01002000", "Novo")))
        .isInstanceOf(QuoteTimeoutException.class);
    verifyNoInteractions(writer);
  }

  @Test
  void quoteFailureNeverWrites() {
    var gateway = mock(QuoteGateway.class);
    final var writer = mock(DeliveryWriter.class);
    when(gateway.quote(anyString(), anyString(), anyString(), anyString()))
        .thenThrow(new QuoteTimeoutException(new RuntimeException()));
    var service =
        new DeliveryManagementApplicationService(gateway, writer, mock(DeliveryRepository.class));
    var input =
        new CreateDeliveryInput(
            new CreateDeliveryInput.Address("01001000", "Origem"),
            new CreateDeliveryInput.Address("02002000", "Destino"));
    assertThatThrownBy(() -> service.create(input)).isInstanceOf(QuoteTimeoutException.class);
    verifyNoInteractions(writer);
  }
}
