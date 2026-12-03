package com.algaworks.algadispatch.delivery.domain.model;

import com.fasterxml.uuid.Generators;
import com.fasterxml.uuid.impl.TimeBasedEpochGenerator;
import java.util.UUID;

public final class IdGenerator {
  private static final TimeBasedEpochGenerator GENERATOR = Generators.timeBasedEpochGenerator();

  private IdGenerator() {}

  public static UUID generateTimeBasedUuid() {
    return GENERATOR.generate();
  }
}
