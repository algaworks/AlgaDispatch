package com.algaworks.algadispatch.delivery.infrastructure.persistence;

import com.algaworks.algadispatch.delivery.application.delivery.query.DeliveryOutput;
import com.algaworks.algadispatch.delivery.application.delivery.query.DeliveryQueryService;
import com.algaworks.algadispatch.delivery.domain.model.delivery.Delivery;
import com.algaworks.algadispatch.delivery.domain.model.delivery.DeliveryRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeliveryQueryServiceImpl implements DeliveryQueryService {
  private final DeliveryRepository repository;

  public DeliveryQueryServiceImpl(DeliveryRepository repository) {
    this.repository = repository;
  }

  @Transactional(readOnly = true)
  public Optional<DeliveryOutput> find(UUID id) {
    return repository.findById(id).map(this::toOutput);
  }

  @Transactional(readOnly = true)
  public DeliveryPage findPage(int limit, UUID cursor, String postalCode) {
    var window = PageRequest.ofSize(limit + 1);
    var deliveries = findWindow(cursor, postalCode, window);
    UUID nextCursor = deliveries.size() > limit ? deliveries.get(limit - 1).getId() : null;
    return new DeliveryPage(
        deliveries.stream().limit(limit).map(this::toOutput).toList(), nextCursor);
  }

  private List<Delivery> findWindow(UUID cursor, String postalCode, PageRequest window) {
    if (postalCode == null) {
      return cursor == null
          ? repository.findAllByOrderByIdDesc(window)
          : repository.findByIdLessThanOrderByIdDesc(cursor, window);
    }
    return cursor == null
        ? repository.findByDestinationPostalCodeStartingWithOrderByIdDesc(postalCode, window)
        : repository.findByDestinationPostalCodeStartingWithAndIdLessThanOrderByIdDesc(
            postalCode, cursor, window);
  }

  private DeliveryOutput toOutput(Delivery delivery) {
    return new DeliveryOutput(
        delivery.getId(),
        delivery.getStatus().name(),
        delivery.getRevision(),
        new DeliveryOutput.Address(delivery.getOriginPostalCode(), delivery.getOriginAddressLine()),
        new DeliveryOutput.Address(
            delivery.getDestinationPostalCode(), delivery.getDestinationAddressLine()),
        new DeliveryOutput.Quote(delivery.getPriceCents(), delivery.getEstimatedMinutes()));
  }
}
