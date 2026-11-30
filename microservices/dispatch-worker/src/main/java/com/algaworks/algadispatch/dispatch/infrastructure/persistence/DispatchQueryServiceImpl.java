package com.algaworks.algadispatch.dispatch.infrastructure.persistence;

import com.algaworks.algadispatch.dispatch.application.dispatch.query.DispatchOutput;
import com.algaworks.algadispatch.dispatch.application.dispatch.query.DispatchQueryService;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class DispatchQueryServiceImpl implements DispatchQueryService {
  private final NamedParameterJdbcTemplate jdbc;

  public DispatchQueryServiceImpl(NamedParameterJdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  public Optional<DispatchOutput> find(UUID id) {
    return findAll(List.of(id)).stream().findFirst();
  }

  public List<DispatchOutput> findAll(List<UUID> deliveryIds) {
    return jdbc.query(
        """
        SELECT d.*, c.name AS courier_name
        FROM dispatch d
        JOIN courier c ON c.id = d.courier_id
        WHERE d.delivery_id IN (:ids)
        """,
        Map.of("ids", deliveryIds),
        this::toOutput);
  }

  private DispatchOutput toOutput(ResultSet row, int rowNumber) throws SQLException {
    return new DispatchOutput(
        row.getObject("delivery_id", UUID.class),
        row.getString("courier_id"),
        row.getString("courier_name"),
        row.getInt("applied_revision"),
        new DispatchOutput.Address(row.getString("postal_code"), row.getString("address_line")),
        row.getTimestamp("assigned_at").toInstant());
  }
}
