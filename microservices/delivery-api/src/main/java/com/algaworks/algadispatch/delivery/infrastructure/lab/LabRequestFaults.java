package com.algaworks.algadispatch.delivery.infrastructure.lab;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Experimentos opt-in do curso; a execução normal não injeta falhas. */
@Component
public class LabRequestFaults extends OncePerRequestFilter {
  private static final Logger log = LoggerFactory.getLogger(LabRequestFaults.class);
  private final int errorEvery;
  private final boolean errorFixed;
  private final AtomicLong requests = new AtomicLong();

  public LabRequestFaults(
      @Value("${lab.error.every:0}") int errorEvery,
      @Value("${lab.error.fixed:false}") boolean errorFixed) {
    this.errorEvery = errorEvery;
    this.errorFixed = errorFixed;
  }

  @Override
  protected boolean shouldNotFilter(HttpServletRequest request) {
    return !request.getMethod().equals("POST") || !request.getRequestURI().equals("/deliveries");
  }

  @Override
  protected void doFilterInternal(
      HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    long sequence = requests.incrementAndGet();
    if (errorEvery > 0 && !errorFixed && sequence % errorEvery == 0) {
      log.error("Intermittent delivery creation failure");
      fail(request, response, new ServletException("Intermittent delivery creation failure"));
      return;
    }
    chain.doFilter(request, response);
  }

  private void fail(HttpServletRequest request, HttpServletResponse response, Exception exception)
      throws IOException {
    response.setStatus(500);
    response.setContentType("application/problem+json");
    response
        .getWriter()
        .write(
            "{\"type\":\"about:blank\",\"title\":\"Internal Server Error\","
                + "\"status\":500,\"detail\":\"Delivery processing unavailable\"}");
  }
}
