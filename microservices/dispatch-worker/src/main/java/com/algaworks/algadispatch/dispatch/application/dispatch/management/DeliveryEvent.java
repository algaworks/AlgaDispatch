package com.algaworks.algadispatch.dispatch.application.dispatch.management;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public record DeliveryEvent(
    @NotNull UUID eventId,
    @NotNull Type type,
    @NotNull UUID deliveryId,
    @Min(1) int revision,
    @NotNull Instant occurredAt,
    @NotNull @Valid Address destination) {
  public enum Type {
    PUBLISHED("DeliveryPublished"),
    DESTINATION_UPDATED("DeliveryDestinationUpdated");

    private final String label;

    Type(String label) {
      this.label = label;
    }

    public String label() {
      return label;
    }
  }

  public record Address(
      @NotBlank @Pattern(regexp = "[0-9]{8}") String postalCode,
      @NotBlank @Size(max = 200) String addressLine) {}
}
