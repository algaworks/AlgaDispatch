package com.algaworks.algadispatch.delivery.infrastructure.persistence;

import com.algaworks.algadispatch.delivery.application.delivery.query.ServiceAreaQueryService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class ServiceAreaQueryServiceImpl implements ServiceAreaQueryService {
  private final JdbcTemplate jdbc;
  private final boolean cacheEnabled;

  public ServiceAreaQueryServiceImpl(
      JdbcTemplate jdbc, @Value("${lab.cache.enabled:true}") boolean cacheEnabled) {
    this.jdbc = jdbc;
    this.cacheEnabled = cacheEnabled;
  }

  @Override
  @Cacheable(
      cacheNames = "service-areas",
      key = "#postalPrefix",
      condition = "#root.target.cacheEnabled")
  public String findName(String postalPrefix) {
    return jdbc
        .query(
            "SELECT name FROM service_area WHERE postal_prefix = ?",
            (rs, row) -> rs.getString(1),
            postalPrefix)
        .stream()
        .findFirst()
        .orElse("Fora da área");
  }

  public boolean isCacheEnabled() {
    return cacheEnabled;
  }
}
