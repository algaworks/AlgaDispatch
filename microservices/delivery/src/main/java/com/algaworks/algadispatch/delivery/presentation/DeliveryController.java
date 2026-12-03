package com.algaworks.algadispatch.delivery.presentation;

import com.algaworks.algadispatch.delivery.application.delivery.management.CreateDeliveryInput;
import com.algaworks.algadispatch.delivery.application.delivery.management.DeliveryManagementApplicationService;
import com.algaworks.algadispatch.delivery.application.delivery.query.DeliveryOutput;
import com.algaworks.algadispatch.delivery.application.delivery.query.DeliveryQueryService;
import com.algaworks.algadispatch.delivery.application.delivery.query.DeliveryQueryService.DeliveryPage;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/deliveries")
public class DeliveryController {
  private final DeliveryManagementApplicationService management;
  private final DeliveryQueryService query;

  public DeliveryController(
      DeliveryManagementApplicationService management, DeliveryQueryService query) {
    this.management = management;
    this.query = query;
  }

  @PostMapping
  public ResponseEntity<DeliveryOutput> create(@Valid @RequestBody CreateDeliveryInput input) {
    UUID id = management.create(input);
    return ResponseEntity.created(URI.create("/deliveries/" + id))
        .body(query.find(id).orElseThrow());
  }

  @PutMapping("/{id}/destination")
  public ResponseEntity<DeliveryOutput> correctDestination(
      @PathVariable UUID id, @Valid @RequestBody CreateDeliveryInput.Address destination) {
    boolean updated = management.correctDestination(id, destination);
    return ResponseEntity.status(updated ? HttpStatus.ACCEPTED : HttpStatus.OK)
        .body(
            query
                .find(id)
                .orElseThrow(
                    () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Delivery not found")));
  }

  @PostMapping("/{id}/publication")
  public ResponseEntity<DeliveryOutput> publish(@PathVariable UUID id) {
    boolean published = management.publish(id);
    return ResponseEntity.status(published ? HttpStatus.ACCEPTED : HttpStatus.OK)
        .body(query.find(id).orElseThrow());
  }

  @GetMapping
  public DeliveryPage list(
      @RequestParam(name = "limit", required = false) String limit,
      @RequestParam(name = "cursor", required = false) String cursor,
      @RequestParam(name = "postalCode", required = false) String postalCode) {
    if (postalCode != null && !postalCode.matches("[0-9]{1,8}")) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "postalCode must have one to eight digits");
    }
    return query.findPage(parseLimit(limit), parseCursor(cursor), postalCode);
  }

  private int parseLimit(String value) {
    if (value == null) {
      return 20;
    }
    int limit;
    try {
      limit = Integer.parseInt(value);
    } catch (NumberFormatException e) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be between 1 and 20");
    }
    if (limit < 1 || limit > 20) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be between 1 and 20");
    }
    return limit;
  }

  private UUID parseCursor(String value) {
    if (value == null) {
      return null;
    }
    try {
      UUID cursor = UUID.fromString(value);
      if (cursor.toString().equalsIgnoreCase(value)) {
        return cursor;
      }
    } catch (IllegalArgumentException e) {
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "cursor must be a UUID", e);
    }
    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "cursor must be a UUID");
  }

  @GetMapping("/{id}")
  public DeliveryOutput get(@PathVariable UUID id) {
    return query
        .find(id)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Delivery not found"));
  }
}
