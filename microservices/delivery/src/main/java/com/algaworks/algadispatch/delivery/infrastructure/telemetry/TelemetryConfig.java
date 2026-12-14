package com.algaworks.algadispatch.delivery.infrastructure.telemetry;

import io.micrometer.observation.ObservationPredicate;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.instrumentation.logback.appender.v1_0.OpenTelemetryAppender;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.scheduling.support.ScheduledTaskObservationContext;

@Configuration
public class TelemetryConfig {
  @Bean
  InitializingBean installOpenTelemetryAppender(OpenTelemetry openTelemetry) {
    return () -> OpenTelemetryAppender.install(openTelemetry);
  }

  @Bean
  ObservationPredicate filterMarkedScheduledTasks() {
    return (s, context) -> {
      if (context instanceof ScheduledTaskObservationContext task) {
        return AnnotatedElementUtils.findMergedAnnotation(task.getMethod(), IgnoreMethodObservation.class) == null;
      }
      return true;
    };
  }
}
