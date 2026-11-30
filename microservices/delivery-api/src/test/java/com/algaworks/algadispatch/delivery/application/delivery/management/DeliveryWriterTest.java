package com.algaworks.algadispatch.delivery.application.delivery.management;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.algaworks.algadispatch.delivery.domain.model.delivery.Delivery;
import com.algaworks.algadispatch.delivery.domain.model.delivery.DeliveryRepository;
import com.algaworks.algadispatch.delivery.domain.model.delivery.QuoteGateway;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class DeliveryWriterTest {
  @Test
  void publishedCorrectionSavesRevisionAndNoopDoesNot() {
    var repository = mock(DeliveryRepository.class);
    var delivery = Delivery.draft("01001000", "Origem", "02002000", "Destino", 2200, 40);
    delivery.publish();
    ReflectionTestUtils.setField(delivery, "version", 1L);
    when(repository.findById(delivery.getId())).thenReturn(Optional.of(delivery));
    var writer = new DeliveryWriter(repository, mock(EntityManager.class));
    var destination = new CreateDeliveryInput.Address("01002000", "Novo");
    assertThat(
            writer.correctDestination(
                delivery.getId(), 1L, destination, new QuoteGateway.Quote(1620, 25)))
        .isTrue();
    assertThat(delivery.getRevision()).isEqualTo(2);
    assertThat(writer.correctDestination(delivery.getId(), 1L, destination, null)).isFalse();
    verify(repository).saveAndFlush(delivery);
  }

  @Test
  void rejectsVersionChangedWhileQuoting() {
    var repository = mock(DeliveryRepository.class);
    var entityManager = mock(EntityManager.class);
    var delivery = Delivery.draft("01001000", "Origem", "02002000", "Destino", 2200, 40);
    ReflectionTestUtils.setField(delivery, "version", 2L);
    when(repository.findById(delivery.getId())).thenReturn(Optional.of(delivery));
    var writer = new DeliveryWriter(repository, entityManager);
    assertThatThrownBy(
            () ->
                writer.correctDestination(
                    delivery.getId(),
                    1L,
                    new CreateDeliveryInput.Address("01002000", "Novo"),
                    null))
        .isInstanceOf(DeliveryConflictException.class);
    verifyNoInteractions(entityManager);
  }
}
