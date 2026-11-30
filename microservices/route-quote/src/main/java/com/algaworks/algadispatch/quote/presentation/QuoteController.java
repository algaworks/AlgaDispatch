package com.algaworks.algadispatch.quote.presentation;

import com.algaworks.algadispatch.quote.application.quote.QuoteApplicationService;
import com.algaworks.algadispatch.quote.application.quote.QuoteOutput;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class QuoteController {
  private final QuoteApplicationService service;

  public QuoteController(QuoteApplicationService service) {
    this.service = service;
  }

  @PostMapping("/quotes")
  public QuoteOutput quote(@Valid @RequestBody Route route) {
    return service.calculate(route.destination().postalCode());
  }

  public record Route(@NotNull @Valid Address origin, @NotNull @Valid Address destination) {}

  public record Address(
      @NotBlank @Pattern(regexp = "[0-9]{8}") String postalCode,
      @NotBlank @Size(max = 200) String addressLine) {}
}
