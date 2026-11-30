package com.algaworks.algadispatch.delivery.application.delivery.management;

import com.algaworks.algadispatch.delivery.domain.model.delivery.Delivery;
import com.algaworks.algadispatch.delivery.domain.model.delivery.DeliveryRepository;
import com.algaworks.algadispatch.delivery.domain.model.delivery.QuoteGateway;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

@Service
@Validated
public class DeliveryManagementApplicationService {
  private final QuoteGateway gateway;
  private final DeliveryWriter writer;
  private final DeliveryRepository repository;

  public DeliveryManagementApplicationService(
      QuoteGateway gateway, DeliveryWriter writer, DeliveryRepository repository) {
    this.gateway = gateway;
    this.writer = writer;
    this.repository = repository;
  }

  public boolean correctDestination(UUID id, @Valid CreateDeliveryInput.Address destination) {
    Delivery delivery =
        repository.findById(id).orElseThrow(() -> new DeliveryNotFoundException(id));
    QuoteGateway.Quote quote = null;
    if (!delivery.hasDestination(destination.postalCode(), destination.addressLine())) {
      quote =
          gateway.quote(
              delivery.getOriginPostalCode(),
              delivery.getOriginAddressLine(),
              destination.postalCode(),
              destination.addressLine());
    }
    return writer.correctDestination(id, delivery.getVersion(), destination, quote);
  }

  public boolean publish(UUID id) {
    return writer.publish(id);
  }

  public UUID create(@Valid CreateDeliveryInput input) {
    var o = input.origin();
    var d = input.destination();
    var quote = gateway.quote(o.postalCode(), o.addressLine(), d.postalCode(), d.addressLine());
    return writer.save(
        Delivery.draft(
            o.postalCode(),
            o.addressLine(),
            d.postalCode(),
            d.addressLine(),
            quote.priceCents(),
            quote.estimatedMinutes()));
  }
}
