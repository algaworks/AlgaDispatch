package com.algaworks.algadispatch.dispatch.infrastructure.persistence;

import com.algaworks.algadispatch.dispatch.application.dispatch.management.DeliveryEvent;
import com.algaworks.algadispatch.dispatch.application.dispatch.management.DispatchWriter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcDispatchWriter implements DispatchWriter {
  private final JdbcTemplate jdbc;

  public JdbcDispatchWriter(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public boolean recordEvent(DeliveryEvent event) {
    return jdbc.update(
            """
            INSERT INTO processed_delivery_event (event_id, delivery_id) VALUES (?, ?)
            ON CONFLICT (event_id) DO NOTHING
            """,
            event.eventId(),
            event.deliveryId())
        == 1;
  }

  public boolean assign(DeliveryEvent event) {
    int inserted =
        jdbc.update(
            """
            INSERT INTO dispatch (delivery_id, courier_id, applied_revision, postal_code, address_line, assigned_at)
            VALUES (?, (SELECT id FROM courier ORDER BY random() LIMIT 1), 1, ?, ?, now())
            ON CONFLICT (delivery_id) DO NOTHING
            """,
            event.deliveryId(),
            event.destination().postalCode(),
            event.destination().addressLine());
    return inserted == 1;
  }

  public boolean updateDestination(DeliveryEvent event) {
    int updated =
        jdbc.update(
            """
            UPDATE dispatch SET applied_revision = ?, postal_code = ?, address_line = ?
            WHERE delivery_id = ? AND applied_revision < ?
            """,
            event.revision(),
            event.destination().postalCode(),
            event.destination().addressLine(),
            event.deliveryId(),
            event.revision());
    if (updated == 0
        && Boolean.FALSE.equals(
            jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM dispatch WHERE delivery_id = ?)",
                Boolean.class,
                event.deliveryId()))) {
      throw new IllegalStateException("Destination update received before publication");
    }
    return updated == 1;
  }
}
