package com.algaworks.algadispatch.dispatch.infrastructure.kafka;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.apache.kafka.common.errors.SerializationException;
import org.apache.kafka.common.header.Headers;
import org.apache.kafka.common.serialization.Deserializer;
import org.springframework.kafka.support.serializer.JacksonJsonDeserializer;
import org.springframework.util.ClassUtils;
import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.cfg.CoercionAction;
import tools.jackson.databind.cfg.CoercionInputShape;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.type.LogicalType;

public class DeliveryIntegrationEventDeserializer implements Deserializer<Object> {
  private Map<String, Class<?>> eventTypes = Map.of();
  private final JsonMapper mapper =
      JsonMapper.builder()
          .enable(
              DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES,
              DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
          .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
          .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
          .disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
          .withCoercionConfig(
              LogicalType.DateTime,
              coercion ->
                  coercion
                      .setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                      .setCoercion(CoercionInputShape.Float, CoercionAction.Fail))
          .withCoercionConfig(
              LogicalType.Textual,
              coercion ->
                  coercion
                      .setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                      .setCoercion(CoercionInputShape.Float, CoercionAction.Fail)
                      .setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail))
          .build();

  @Override
  public void configure(Map<String, ?> configs, boolean isKey) {
    String mapping = (String) configs.get(JacksonJsonDeserializer.TYPE_MAPPINGS);
    if (mapping == null || mapping.isBlank()) {
      throw new IllegalArgumentException("Missing delivery event type mappings");
    }
    var configuredTypes = new HashMap<String, Class<?>>();
    for (String entry : mapping.split(",")) {
      String[] parts = entry.split(":", 2);
      if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) {
        throw new IllegalArgumentException("Invalid delivery event type mapping: " + entry);
      }
      configuredTypes.put(
          parts[0].trim(),
          ClassUtils.resolveClassName(parts[1].trim(), ClassUtils.getDefaultClassLoader()));
    }
    eventTypes = Map.copyOf(configuredTypes);
  }

  @Override
  public Object deserialize(String topic, Headers headers, byte[] data) {
    var type = headers == null ? null : headers.lastHeader(KafkaConfig.TYPE_ID_HEADER);
    if (type == null || type.value() == null || type.value().length == 0) {
      throw new SerializationException("Missing " + KafkaConfig.TYPE_ID_HEADER + " header");
    }
    String typeId = new String(type.value(), StandardCharsets.UTF_8);
    Class<?> eventType = eventTypes.get(typeId);
    try {
      if (data == null) {
        throw new SerializationException("Missing delivery event payload");
      }
      if (eventType == null) {
        return mapper.readTree(data);
      }
      Object event = mapper.readValue(data, eventType);
      if (event == null) {
        throw new SerializationException("Missing delivery event payload");
      }
      return event;
    } catch (JacksonException ex) {
      throw new SerializationException("Invalid delivery event: " + typeId, ex);
    }
  }

  @Override
  public Object deserialize(String topic, byte[] data) {
    return deserialize(topic, null, data);
  }
}
