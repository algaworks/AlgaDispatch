package com.algaworks.algadispatch.dispatch.infrastructure.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.algaworks.algadispatch.dispatch.application.dispatch.integration.DeliveryDestinationUpdatedIntegrationEvent;
import com.algaworks.algadispatch.dispatch.application.dispatch.integration.DeliveryDraftedIntegrationEvent;
import com.algaworks.algadispatch.dispatch.application.dispatch.integration.DeliveryPublishedIntegrationEvent;
import jakarta.validation.Validation;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.apache.kafka.common.errors.SerializationException;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.core.io.ClassPathResource;
import org.springframework.kafka.support.serializer.JacksonJsonDeserializer;
import tools.jackson.databind.JsonNode;

class DeliveryEventContractTest {
  private static final String DRAFT_ID = "Delivery.DeliveryDraftedIntegrationEvent";
  private static final String PUBLISHED_ID = "Delivery.DeliveryPublishedIntegrationEvent";
  private static final String UPDATED_ID = "Delivery.DeliveryDestinationUpdatedIntegrationEvent";
  private static final String DRAFT =
      """
      {"eventId":"b6987cbc-b462-4899-b4ac-d51361ca4e61",
       "deliveryId":"5f24016a-4de7-468e-ad63-cdc3150f9cb4",
       "occurredAt":"2026-11-13T14:30:00Z"}
      """;
  private static final String PUBLICATION =
      """
      {"eventId":"b6987cbc-b462-4899-b4ac-d51361ca4e61",
       "deliveryId":"5f24016a-4de7-468e-ad63-cdc3150f9cb4", "revision":1,
       "occurredAt":"2026-11-13T14:30:00Z",
       "destination":{"postalCode":"02002000", "addressLine":"Destino"}}
      """;

  @Test
  void resolvesAllContractsFromTheHeader() throws IOException {
    var deserializer = deserializer();
    assertThat(deserialize(deserializer, DRAFT_ID, DRAFT))
        .isInstanceOf(DeliveryDraftedIntegrationEvent.class);
    var publication =
        (DeliveryPublishedIntegrationEvent) deserialize(deserializer, PUBLISHED_ID, PUBLICATION);
    assertThat(publication.toInput().destination().postalCode()).isEqualTo("02002000");
    assertThat(
            deserialize(
                deserializer, UPDATED_ID, PUBLICATION.replace("revision\":1", "revision\":2")))
        .isInstanceOf(DeliveryDestinationUpdatedIntegrationEvent.class);
  }

  @Test
  void validatesEachContract() throws IOException {
    var deserializer = deserializer();
    try (var factory = Validation.buildDefaultValidatorFactory()) {
      var validator = factory.getValidator();
      assertThat(validator.validate(deserialize(deserializer, DRAFT_ID, DRAFT))).isEmpty();
      assertThat(validator.validate(deserialize(deserializer, PUBLISHED_ID, PUBLICATION)))
          .isEmpty();
      assertThat(validator.validate(deserialize(deserializer, UPDATED_ID, PUBLICATION)))
          .extracting(violation -> violation.getPropertyPath().toString())
          .containsExactly("revision");
      assertThat(
              validator.validate(
                  deserialize(deserializer, PUBLISHED_ID, PUBLICATION.replace("02002000", "bad"))))
          .extracting(violation -> violation.getPropertyPath().toString())
          .containsExactly("destination.postalCode");
    }
  }

  @Test
  void rejectsMalformedDuplicateAndUnknownFields() throws IOException {
    var deserializer = deserializer();
    assertThatThrownBy(
            () ->
                deserialize(
                    deserializer,
                    PUBLISHED_ID,
                    PUBLICATION.replace("\"revision\":1", "\"revision\":1.5")))
        .isInstanceOf(SerializationException.class);
    assertThatThrownBy(
            () ->
                deserialize(
                    deserializer,
                    PUBLISHED_ID,
                    PUBLICATION.replace("\"revision\":1", "\"revision\":1,\"revision\":2")))
        .isInstanceOf(SerializationException.class);
    assertThatThrownBy(() -> deserialize(deserializer, DRAFT_ID, PUBLICATION))
        .isInstanceOf(SerializationException.class);
  }

  @Test
  void requiresTypeIdAndAllowsTheListenerToIgnoreUnknownTypes() throws IOException {
    var deserializer = deserializer();
    assertThatThrownBy(() -> deserializer.deserialize("test", new RecordHeaders(), bytes(DRAFT)))
        .isInstanceOf(SerializationException.class);
    assertThat(deserialize(deserializer, "Delivery.FutureEvent", DRAFT))
        .isInstanceOf(JsonNode.class);
  }

  @Test
  void deadLettersPreserveRawBytesAndTypeIdOfRecognizedDtos() throws IOException {
    var properties = new KafkaProperties();
    properties.getProperties().put(JacksonJsonDeserializer.TYPE_MAPPINGS, mappings());
    var serializer = new KafkaConfig().kafkaProducerFactory(properties).getValueSerializer();
    serializer.configure(properties.buildProducerProperties(), false);
    byte[] malformed = bytes("not-json");
    assertThat(serializer.serialize("dlt", malformed)).isEqualTo(malformed);
    var invalid = new DeliveryPublishedIntegrationEvent(null, null, 0, null, null);
    assertThat(new String(serializer.serialize("dlt", invalid), StandardCharsets.UTF_8))
        .contains("\"eventId\":null", "\"destination\":null");

    var deserializer = deserializer();
    var event = deserialize(deserializer, PUBLISHED_ID, PUBLICATION);
    var headers = new RecordHeaders();
    byte[] json = serializer.serialize("dlt", headers, event);
    assertThat(
            new String(
                headers.lastHeader(KafkaConfig.TYPE_ID_HEADER).value(), StandardCharsets.UTF_8))
        .isEqualTo(PUBLISHED_ID);
    assertThat(deserializer.deserialize("dlt", headers, json)).isEqualTo(event);
  }

  private static DeliveryIntegrationEventDeserializer deserializer() throws IOException {
    var deserializer = new DeliveryIntegrationEventDeserializer();
    deserializer.configure(Map.of(JacksonJsonDeserializer.TYPE_MAPPINGS, mappings()), false);
    return deserializer;
  }

  private static String mappings() throws IOException {
    return (String)
        new YamlPropertySourceLoader()
            .load("kafka-test", new ClassPathResource("application.yml"))
            .getFirst()
            .getProperty("spring.kafka.properties.spring.json.type.mapping");
  }

  private static Object deserialize(
      DeliveryIntegrationEventDeserializer deserializer, String typeId, String json) {
    var headers = new RecordHeaders();
    headers.add(KafkaConfig.TYPE_ID_HEADER, bytes(typeId));
    return deserializer.deserialize("test", headers, bytes(json));
  }

  private static byte[] bytes(String value) {
    return value.getBytes(StandardCharsets.UTF_8);
  }
}
