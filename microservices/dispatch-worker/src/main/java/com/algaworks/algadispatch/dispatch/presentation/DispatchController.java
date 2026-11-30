package com.algaworks.algadispatch.dispatch.presentation;

import com.algaworks.algadispatch.dispatch.application.dispatch.query.DispatchOutput;
import com.algaworks.algadispatch.dispatch.application.dispatch.query.DispatchQueryService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/dispatches")
public class DispatchController {
  private final DispatchQueryService query;

  public DispatchController(DispatchQueryService query) {
    this.query = query;
  }

  @GetMapping
  public DispatchBatch list(@RequestParam MultiValueMap<String, String> parameters) {
    var ids = parameters.getOrDefault("deliveryIds", List.of());
    if (ids.isEmpty() || ids.size() > 20) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Provide 1 to 20 deliveryIds");
    }
    return new DispatchBatch(query.findAll(ids.stream().map(this::parseId).toList()));
  }

  @GetMapping("/{id}")
  public DispatchOutput get(@PathVariable UUID id) {
    return query
        .find(id)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dispatch not found"));
  }

  private UUID parseId(String value) {
    try {
      UUID id = UUID.fromString(value);
      if (id.toString().equalsIgnoreCase(value)) {
        return id;
      }
    } catch (IllegalArgumentException e) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "deliveryIds must be UUIDs", e);
    }
    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "deliveryIds must be UUIDs");
  }

  public record DispatchBatch(List<DispatchOutput> items) {}
}
