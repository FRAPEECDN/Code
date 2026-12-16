package com.fp.boot_demo_kafka_consumer.integrated;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.Instant;
import java.util.Properties;
import java.util.UUID;

import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import com.fp.boot_demo_kafka_consumer.messaging.ReceivedEventStore;
import com.fp.boot_demo_kafka_consumer.messaging.SimpleEvent;
import com.fp.boot_demo_kafka_consumer.model.SimpleDto;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class KafkaEventIT {

    @Container
    private static final KafkaContainer KAFKA = new KafkaContainer(
            DockerImageName.parse("apache/kafka:4.1.1"));

    @DynamicPropertySource
    static void configureKafka(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ReceivedEventStore eventStore;

    @Test
    void consumesProducerJsonAndExposesEventsThroughTheApi() throws Exception {
        UUID upsertId = UUID.randomUUID();
        UUID deleteId = UUID.randomUUID();
        Instant occurredAt = Instant.parse("2026-01-01T10:00:00Z");

        sendProducerEvent(upsertId, SimpleEvent.Operation.UPSERT, 12, "apple", occurredAt);
        awaitEvent(upsertId);
        sendProducerEvent(deleteId, SimpleEvent.Operation.DELETE, 12, "apple", occurredAt.plusSeconds(1));
        awaitEvent(deleteId);

        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].eventId").value(deleteId.toString()))
                .andExpect(jsonPath("$[0].operation").value("DELETE"))
                .andExpect(jsonPath("$[0].record.id").value(12))
                .andExpect(jsonPath("$[0].record.name").value("apple"))
                .andExpect(jsonPath("$[1].eventId").value(upsertId.toString()))
                .andExpect(jsonPath("$[1].operation").value("UPSERT"));
    }

    private void sendProducerEvent(
            UUID eventId,
            SimpleEvent.Operation operation,
            int id,
            String name,
            Instant occurredAt)
            throws Exception {
        SimpleEvent event = new SimpleEvent(eventId, operation, new SimpleDto(id, name), occurredAt);
        try (JacksonJsonSerializer<SimpleEvent> jsonSerializer = new JacksonJsonSerializer<>()) {
            jsonSerializer.setAddTypeInfo(false);
            byte[] payload = jsonSerializer.serialize(SimpleEvent.TOPIC, event);
            Properties properties = new Properties();
            properties.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
            properties.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName());
            properties.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class.getName());

            try (KafkaProducer<String, byte[]> producer = new KafkaProducer<>(properties)) {
                producer.send(new ProducerRecord<>(SimpleEvent.TOPIC, Integer.toString(id), payload))
                        .get(10, SECONDS);
            }
        }
    }

    private void awaitEvent(UUID eventId) throws InterruptedException {
        long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
        while (System.nanoTime() < deadline) {
            if (eventStore.getAll().stream().anyMatch(event -> event.eventId().equals(eventId))) {
                return;
            }
            Thread.sleep(50);
        }
        assertTrue(eventStore.getAll().stream().anyMatch(event -> event.eventId().equals(eventId)),
                "Timed out waiting for Kafka event " + eventId);
    }
}
