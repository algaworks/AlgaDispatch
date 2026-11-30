package com.algaworks.algadispatch.delivery.domain.model.delivery;

import com.algaworks.algadispatch.delivery.domain.model.IdGenerator;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.domain.AbstractAggregateRoot;

@Entity
@Table(name = "delivery")
@Getter
@Setter(AccessLevel.PRIVATE)
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Delivery extends AbstractAggregateRoot<Delivery> {
  @Id @EqualsAndHashCode.Include private UUID id;

  @Enumerated(EnumType.STRING)
  private Status status;

  private int revision;
  @Version private Long version;

  @Column(name = "origin_postal_code", nullable = false, length = 8)
  private String originPostalCode;

  @Column(name = "origin_address_line", nullable = false, length = 200)
  private String originAddressLine;

  @Column(name = "destination_postal_code", nullable = false, length = 8)
  private String destinationPostalCode;

  @Column(name = "destination_address_line", nullable = false, length = 200)
  private String destinationAddressLine;

  @Column(name = "price_cents")
  private int priceCents;

  @Column(name = "estimated_minutes")
  private int estimatedMinutes;

  private Delivery(
      String originPostalCode,
      String originAddressLine,
      String destinationPostalCode,
      String destinationAddressLine,
      int priceCents,
      int estimatedMinutes) {
    setId(IdGenerator.generateTimeBasedUuid());
    setStatus(Status.DRAFT);
    setRevision(0);
    setOriginPostalCode(originPostalCode);
    setOriginAddressLine(originAddressLine);
    setDestinationPostalCode(destinationPostalCode);
    setDestinationAddressLine(destinationAddressLine);
    setPriceCents(priceCents);
    setEstimatedMinutes(estimatedMinutes);
    registerEvent(new DeliveryDraftedEvent(id, Instant.now()));
  }

  public static Delivery draft(
      String originPostalCode,
      String originAddressLine,
      String destinationPostalCode,
      String destinationAddressLine,
      int priceCents,
      int estimatedMinutes) {
    return new Delivery(
        originPostalCode,
        originAddressLine,
        destinationPostalCode,
        destinationAddressLine,
        priceCents,
        estimatedMinutes);
  }

  public boolean hasDestination(String postalCode, String addressLine) {
    return destinationPostalCode.equals(postalCode) && destinationAddressLine.equals(addressLine);
  }

  public void correctDestination(
      String postalCode, String addressLine, int priceCents, int estimatedMinutes) {
    validatePostalCode(postalCode, "Destination postal code");
    validateAddressLine(addressLine, "Destination address line");
    if (priceCents <= 0 || estimatedMinutes <= 0) {
      throw new IllegalArgumentException("Quote values must be positive");
    }
    if (hasDestination(postalCode, addressLine)) {
      return;
    }
    setDestinationPostalCode(postalCode);
    setDestinationAddressLine(addressLine);
    setPriceCents(priceCents);
    setEstimatedMinutes(estimatedMinutes);
    if (status == Status.PUBLISHED) {
      setRevision(revision + 1);
      registerEvent(
          new DeliveryDestinationUpdatedEvent(
              id, revision, Instant.now(), postalCode, addressLine));
    }
  }

  public boolean publish() {
    if (status == Status.PUBLISHED) {
      return false;
    }
    setStatus(Status.PUBLISHED);
    setRevision(1);
    registerEvent(
        new DeliveryPublishedEvent(
            id, revision, Instant.now(), destinationPostalCode, destinationAddressLine));
    return true;
  }

  private void setOriginPostalCode(String value) {
    validatePostalCode(value, "Origin postal code");
    this.originPostalCode = value;
  }

  private void setDestinationPostalCode(String value) {
    validatePostalCode(value, "Destination postal code");
    this.destinationPostalCode = value;
  }

  private void setOriginAddressLine(String value) {
    validateAddressLine(value, "Origin address line");
    this.originAddressLine = value;
  }

  private void setDestinationAddressLine(String value) {
    validateAddressLine(value, "Destination address line");
    this.destinationAddressLine = value;
  }

  private void setPriceCents(int value) {
    if (value <= 0) {
      throw new IllegalArgumentException("Price must be positive");
    }
    this.priceCents = value;
  }

  private void setEstimatedMinutes(int value) {
    if (value <= 0) {
      throw new IllegalArgumentException("Estimated minutes must be positive");
    }
    this.estimatedMinutes = value;
  }

  private static void validatePostalCode(String value, String field) {
    if (value == null || !value.matches("[0-9]{8}")) {
      throw new IllegalArgumentException(field + " must contain eight digits");
    }
  }

  private static void validateAddressLine(String value, String field) {
    if (value == null || value.isBlank() || value.length() > 200) {
      throw new IllegalArgumentException(field + " must contain between 1 and 200 characters");
    }
  }

  public enum Status {
    DRAFT,
    PUBLISHED
  }
}
