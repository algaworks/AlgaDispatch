package com.algaworks.algadispatch.delivery.application.delivery.management;

import com.algaworks.algadispatch.delivery.domain.model.delivery.Delivery;
import com.algaworks.algadispatch.delivery.domain.model.delivery.DeliveryRepository;
import com.algaworks.algadispatch.delivery.domain.model.delivery.QuoteGateway;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DeliveryWriter {
  private final DeliveryRepository repository;
  private final EntityManager entityManager;

  public DeliveryWriter(DeliveryRepository repository, EntityManager entityManager) {
    this.repository = repository;
    this.entityManager = entityManager;
  }

  @Transactional
  public boolean correctDestination(
      UUID id,
      Long expectedVersion,
      CreateDeliveryInput.Address destination,
      QuoteGateway.Quote quote) {
    Delivery delivery =
        repository.findById(id).orElseThrow(() -> new DeliveryNotFoundException(id));
    if (!Objects.equals(expectedVersion, delivery.getVersion())) {
      throw new DeliveryConflictException();
    }
    entityManager.lock(delivery, LockModeType.OPTIMISTIC);
    if (quote != null) {
      delivery.correctDestination(
          destination.postalCode(),
          destination.addressLine(),
          quote.priceCents(),
          quote.estimatedMinutes());
      repository.saveAndFlush(delivery);
      return delivery.getStatus() == Delivery.Status.PUBLISHED;
    }
    return false;
  }

  @Transactional
  public UUID save(Delivery delivery) {
    return repository.saveAndFlush(delivery).getId();
  }

  @Transactional
  public boolean publish(UUID id) {
    Delivery delivery =
        repository
            .findById(id)
            .orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Delivery not found"));
    if (!delivery.publish()) {
      return false;
    }
    repository.saveAndFlush(delivery);
    return true;
  }
}
