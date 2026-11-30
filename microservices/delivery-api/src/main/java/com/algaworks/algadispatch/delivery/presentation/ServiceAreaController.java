package com.algaworks.algadispatch.delivery.presentation;

import com.algaworks.algadispatch.delivery.application.delivery.query.ServiceAreaQueryService;
import jakarta.validation.constraints.Pattern;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ServiceAreaController {
  private final ServiceAreaQueryService areas;

  public ServiceAreaController(ServiceAreaQueryService areas) {
    this.areas = areas;
  }

  @GetMapping("/service-areas/{prefix}")
  public Map<String, String> area(@PathVariable @Pattern(regexp = "[0-9]{2}") String prefix) {
    return Map.of("postalPrefix", prefix, "name", areas.findName(prefix));
  }
}
