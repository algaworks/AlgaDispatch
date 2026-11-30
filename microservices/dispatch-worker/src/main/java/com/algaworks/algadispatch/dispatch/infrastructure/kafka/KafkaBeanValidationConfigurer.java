package com.algaworks.algadispatch.dispatch.infrastructure.kafka;

import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.KafkaListenerConfigurer;
import org.springframework.kafka.config.KafkaListenerEndpointRegistrar;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

@Configuration
public class KafkaBeanValidationConfigurer implements KafkaListenerConfigurer {
  private final LocalValidatorFactoryBean validator;

  public KafkaBeanValidationConfigurer(LocalValidatorFactoryBean validator) {
    this.validator = validator;
  }

  @Override
  public void configureKafkaListeners(KafkaListenerEndpointRegistrar registrar) {
    registrar.setValidator(validator);
  }
}
