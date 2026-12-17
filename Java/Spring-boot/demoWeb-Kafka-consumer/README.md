# Demo Web Kafka Consumer

A Java 25 service built with Spring Boot 4.2.0 consumes simple-record change
events from Kafka and exposes the latest received events through a REST API,
Swagger UI, and a small browser page. It pairs with
[demoWeb-Kafka-Producer](../demoWeb-Kafka-Producer/README.md), which persists
the records in PostgreSQL and publishes create, update, and delete events.

## Event contract

The producer and consumer exchange JSON messages on the `simple-record-events`
topic. A message contains a UUID, operation (`UPSERT` or `DELETE`), the simple
record, and the event timestamp:

```json
{
  "eventId": "c37511a2-c8df-4e84-811c-c46f8cd19376",
  "operation": "UPSERT",
  "record": { "id": 1, "name": "apple" },
  "occurredAt": "2026-12-11T12:00:00Z"
}
```

Events are shown newest first. The consumer keeps up to 100 events in memory;
the browser view is cleared when the consumer process restarts. Kafka retains
its own messages and offsets.

## Run the two-service demo

Requirements: Java 25, Docker with Docker Compose, and PowerShell. Start the
PostgreSQL database and Kafka broker with the producer project's Compose file,
then start the producer:

```powershell
Set-Location ..\demoWeb-Kafka-Producer
$env:DB_USERNAME = '<database username>'
$env:DB_PASSWORD = '<database password>'
$env:JASYPT_ENCRYPTOR_PASSWORD = '<separate encryption key>'
.\scripts\run-with-docker-db.ps1
```

In another terminal, start this consumer:

```powershell
Set-Location ..\demoWeb-Kafka-consumer
$env:KAFKA_BOOTSTRAP_SERVERS = 'localhost:9092'
.\mvnw.cmd spring-boot:run
```

The Kafka producer listens on port `8081`; this consumer listens on port
`8082`.
Create, update, or delete a record through the producer API or its Swagger UI,
then view the consumed events at:

- Browser page: [http://localhost:8082/](http://localhost:8082/)
- REST events: [http://localhost:8082/api/events](http://localhost:8082/api/events)
- Swagger UI: [http://localhost:8082/swagger-ui/index.html](http://localhost:8082/swagger-ui/index.html)
- Producer Swagger UI: [http://localhost:8081/swagger-ui/index.html](http://localhost:8081/swagger-ui/index.html)

The broker is configured for local, unauthenticated development. The JPA
service persists a change before publishing it; Kafka publish failures are
logged and do not roll back PostgreSQL. This is a learning demo, not an
outbox-based production event-delivery guarantee. For transactional outbox
writes, retry state, dead-letter handling, and idempotent duplicate
suppression, use [demoWeb-Kafka-Outbox](../demoWeb-Kafka-Outbox/README.md).

## Boot-managed cross-service tracing

Run this consumer with the Spring Boot OpenTelemetry starter:

```powershell
.\mvnw.cmd -Pboot-native spring-boot:run
```

Together with the producer's `-Pboot-native` profile, this demonstrates
Spring-managed HTTP and Kafka trace propagation. A trace can begin at the
producer's MVC request, continue through the Kafka producer, and end in this
consumer's `@KafkaListener`. The OTLP base endpoint defaults to
`http://localhost:4318`, and the 100% sampling setting is intended for local
demonstrations rather than production.

## Test

Run the unit tests without a broker:

```powershell
.\mvnw.cmd test
```

Run all tests, including the Kafka integration test:

```powershell
.\mvnw.cmd verify
```

The integration test starts Kafka 4.1.1 with Testcontainers, sends producer-
compatible `UPSERT` and `DELETE` JSON messages, and verifies they appear in the
events API. It requires a working Docker daemon. JaCoCo writes its report to
`target/site/jacoco/index.html` and enforces at least 96% line coverage.
