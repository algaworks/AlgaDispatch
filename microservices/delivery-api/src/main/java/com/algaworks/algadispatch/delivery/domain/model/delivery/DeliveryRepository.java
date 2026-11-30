package com.algaworks.algadispatch.delivery.domain.model.delivery;

import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeliveryRepository extends JpaRepository<Delivery, UUID> {
  List<Delivery> findAllByOrderByIdDesc(Pageable pageable);

  List<Delivery> findByIdLessThanOrderByIdDesc(UUID cursor, Pageable pageable);

  List<Delivery> findByDestinationPostalCodeStartingWithOrderByIdDesc(
      String postalCode, Pageable pageable);

  List<Delivery> findByDestinationPostalCodeStartingWithAndIdLessThanOrderByIdDesc(
      String postalCode, UUID cursor, Pageable pageable);
}
