package com.algaworks.algadispatch.delivery.domain.model.delivery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Collection;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class DeliveryTest {
  @Test
  void publishesOnceAndRegistersOnlyOnePublicationEvent() {
    var delivery = Delivery.draft("01001000", "Origin", "02002000", "Destination", 2200, 40);
    assertThat(delivery.publish()).isTrue();
    assertThat(delivery.getStatus()).isEqualTo(Delivery.Status.PUBLISHED);
    assertThat(delivery.getRevision()).isEqualTo(1);
    assertThat(delivery.publish()).isFalse();
    var events = (Collection<?>) ReflectionTestUtils.invokeMethod(delivery, "domainEvents");
    assertThat(events.stream().filter(DeliveryPublishedEvent.class::isInstance)).hasSize(1);
  }

  @Test
  void createsValidDraftWithTimeBasedIdAndDomainEvent() {
    var delivery = Delivery.draft("01001000", "Origin", "02002000", "Destination", 2200, 40);
    assertThat(delivery.getId().version()).isEqualTo(7);
    assertThat(delivery.getStatus()).isEqualTo(Delivery.Status.DRAFT);
    assertThat(delivery.getRevision()).isZero();
    assertThat(delivery.getPriceCents()).isEqualTo(2200);
    var events = (Collection<?>) ReflectionTestUtils.invokeMethod(delivery, "domainEvents");
    assertThat(events)
        .singleElement()
        .isInstanceOfSatisfying(
            DeliveryDraftedEvent.class,
            event -> {
              assertThat(event.deliveryId()).isEqualTo(delivery.getId());
              assertThat(event.draftedAt()).isNotNull();
            });
  }

  @Test
  void correctsDraftWithoutAddingAnEvent() {
    var delivery = Delivery.draft("01001000", "Origin", "02002000", "Destination", 2200, 40);
    ReflectionTestUtils.invokeMethod(delivery, "clearDomainEvents");
    delivery.correctDestination("01002000", "New destination", 1620, 25);
    assertThat(delivery.hasDestination("01002000", "New destination")).isTrue();
    assertThat(delivery.getPriceCents()).isEqualTo(1620);
    assertThat(delivery.getEstimatedMinutes()).isEqualTo(25);
    assertThat(delivery.getRevision()).isZero();
    Collection<?> events = ReflectionTestUtils.invokeMethod(delivery, "domainEvents");
    assertThat(events).isEmpty();
  }

  @Test
  void publishedCorrectionIncrementsRevisionOnlyWhenChanged() {
    var delivery = Delivery.draft("01001000", "Origin", "02002000", "Destination", 2200, 40);
    delivery.publish();
    ReflectionTestUtils.invokeMethod(delivery, "clearDomainEvents");
    delivery.correctDestination("01002000", "New destination", 1620, 25);
    assertThat(delivery.getRevision()).isEqualTo(2);
    assertThat(delivery.getPriceCents()).isEqualTo(1620);
    assertThat(delivery.getEstimatedMinutes()).isEqualTo(25);
    delivery.correctDestination("01002000", "New destination", 1620, 25);
    assertThat(delivery.getRevision()).isEqualTo(2);
    Collection<?> events = ReflectionTestUtils.invokeMethod(delivery, "domainEvents");
    assertThat(events).singleElement().isInstanceOf(DeliveryDestinationUpdatedEvent.class);
  }

  @Test
  void rejectsInvalidFieldsWithSpecificMessages() {
    assertInvalid(null, "Origin", "02002000", "Destination", 2200, 40, "Origin postal code");
    assertInvalid("01001000", " ", "02002000", "Destination", 2200, 40, "Origin address line");
    assertInvalid("01001000", "Origin", "abc", "Destination", 2200, 40, "Destination postal code");
    assertInvalid(
        "01001000", "Origin", "02002000", "x".repeat(201), 2200, 40, "Destination address line");
    assertInvalid("01001000", "Origin", "02002000", "Destination", 0, 40, "Price");
    assertInvalid("01001000", "Origin", "02002000", "Destination", 2200, 0, "Estimated minutes");
  }

  private void assertInvalid(
      String originCode,
      String origin,
      String destinationCode,
      String destination,
      int price,
      int minutes,
      String message) {
    assertThatThrownBy(
            () -> Delivery.draft(originCode, origin, destinationCode, destination, price, minutes))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining(message);
  }
}
