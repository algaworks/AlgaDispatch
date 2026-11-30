package com.algaworks.algadispatch.delivery.application.delivery.management;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.algaworks.algadispatch.delivery.domain.model.delivery.Delivery;
import com.algaworks.algadispatch.delivery.domain.model.delivery.DeliveryRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class DeliveryPublicationTest {
  @Test
  void savesOnlyTheFirstPublication() {
    var repository = mock(DeliveryRepository.class);
    var delivery = Delivery.draft("01001000", "Origin", "02002000", "Destination", 2200, 40);
    when(repository.findById(delivery.getId())).thenReturn(Optional.of(delivery));
    var writer = new DeliveryWriter(repository, mock(jakarta.persistence.EntityManager.class));

    assertThat(writer.publish(delivery.getId())).isTrue();
    assertThat(writer.publish(delivery.getId())).isFalse();
    verify(repository, times(1)).saveAndFlush(delivery);
  }
}
