package com.algaworks.algadispatch.delivery.application.delivery.management;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateDeliveryInput(
    @NotNull @Valid Address origin, @NotNull @Valid Address destination) {
  public record Address(
      @NotBlank @Pattern(regexp = "[0-9]{8}") String postalCode,
      @NotBlank @Size(max = 200) String addressLine) {}
}
