package com.algaworks.algadispatch.dispatch.application.dispatch.integration;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DeliveryAddress(
    @NotBlank @Pattern(regexp = "[0-9]{8}") String postalCode,
    @NotBlank @Size(max = 200) String addressLine) {}
