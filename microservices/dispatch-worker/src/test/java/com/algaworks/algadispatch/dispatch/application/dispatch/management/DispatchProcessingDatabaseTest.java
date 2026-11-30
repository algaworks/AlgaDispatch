package com.algaworks.algadispatch.dispatch.application.dispatch.management;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(properties = "dispatch.listener.auto-startup=false")
@EnabledIfEnvironmentVariable(named = "DISPATCH_TEST_DATABASE_URL", matches = ".+")
class DispatchProcessingDatabaseTest {
  @Autowired private DispatchManagementService service;
  @Autowired private JdbcTemplate jdbc;

  @DynamicPropertySource
  static void database(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", () -> System.getenv("DISPATCH_TEST_DATABASE_URL"));
    registry.add("spring.datasource.username", () -> "dispatch");
    registry.add("spring.datasource.password", () -> "dispatch");
  }

  @BeforeEach
  void cleanDatabase() {
    jdbc.update("DELETE FROM processed_delivery_event");
    jdbc.update("DELETE FROM dispatch");
  }

  @Test
  void appliesNewRevisionOnceAndIgnoresOldEvents() {
    UUID deliveryId = UUID.randomUUID();
    var published = event(deliveryId, DeliveryEvent.Type.PUBLISHED, 1, "01002000");
    var update = event(deliveryId, DeliveryEvent.Type.DESTINATION_UPDATED, 2, "02002000");
    service.process(published);
    final String assignedCourier =
        jdbc.queryForObject(
            "SELECT courier_id FROM dispatch WHERE delivery_id = ?", String.class, deliveryId);
    service.process(published);
    service.process(update);
    service.process(update);
    service.process(event(deliveryId, DeliveryEvent.Type.DESTINATION_UPDATED, 3, "03003000"));
    service.process(event(deliveryId, DeliveryEvent.Type.DESTINATION_UPDATED, 2, "04004000"));
    service.process(event(deliveryId, DeliveryEvent.Type.PUBLISHED, 1, "01002000"));

    var row = jdbc.queryForMap("SELECT * FROM dispatch WHERE delivery_id = ?", deliveryId);
    assertThat(row.get("applied_revision")).isEqualTo(3);
    assertThat(row.get("postal_code")).isEqualTo("03003000");
    assertThat(row.get("courier_id")).isEqualTo(assignedCourier);
    assertThat(jdbc.queryForList("SELECT id FROM courier", String.class)).contains(assignedCourier);
    assertThat(jdbc.queryForObject("SELECT count(*) FROM processed_delivery_event", Integer.class))
        .isEqualTo(5);
  }

  @Test
  void rollsBackEventRecordWhenUpdateArrivesBeforePublication() {
    var update = event(UUID.randomUUID(), DeliveryEvent.Type.DESTINATION_UPDATED, 2, "02002000");
    assertThatThrownBy(() -> service.process(update)).isInstanceOf(IllegalStateException.class);
    assertThat(jdbc.queryForObject("SELECT count(*) FROM processed_delivery_event", Integer.class))
        .isZero();
    assertThat(jdbc.queryForObject("SELECT count(*) FROM dispatch", Integer.class)).isZero();
  }

  private DeliveryEvent event(
      UUID deliveryId, DeliveryEvent.Type type, int revision, String postalCode) {
    return new DeliveryEvent(
        UUID.randomUUID(),
        type,
        deliveryId,
        revision,
        Instant.now(),
        new DeliveryEvent.Address(postalCode, "Destino de teste"));
  }
}
