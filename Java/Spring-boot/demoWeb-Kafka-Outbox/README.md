# Demo Web Kafka Outbox

A focused Spring Boot 4.2 demonstration of reliable database-to-Kafka delivery.
It combines a transactional write model, an outbox publisher, and an idempotent
Kafka inbox in one application.

## What this demo provides

- A `CREATE`, `UPDATE`, and `DELETE` CRUD API backed by H2.
- A stable UUID for every change event.
- A database outbox written in the same transaction as the business change.
- A scheduled publisher that retries pending events and moves exhausted events
  to `DEAD_LETTER`.
- An inbox table that stores received event UUIDs and ignores duplicates.
- REST visibility into pending, published, and dead-letter outbox rows.

## What you can learn

- The business row and outbox intent must commit together; publishing from the
  same transaction cannot provide that guarantee.
- Kafka delivery and consumption are generally at-least-once, not exactly once.
- Stable event IDs and an inbox table make duplicate deliveries harmless.
- Broker failures can happen after a database commit, so the application needs
  replay and retry state outside Kafka.
- A dead-letter state preserves a bounded, observable failure instead of retrying
  forever.

This is an instructional demo, not a complete production delivery system. It
does not add schema evolution, transactions across Kafka and the database,
distributed locking, partition-specific ordering, or operational alerting.

## Technology stack

- Java 25
- Spring Boot 4.2.0
- Spring Data JPA
- H2 in-memory database
- Spring for Apache Kafka
- Kafka 4.1.1
- Maven wrapper
- JUnit 6 and AssertJ

## Project structure

```text
demoWeb-Kafka-Outbox/
├── compose.yaml
├── pom.xml
├── mvnw
├── mvnw.cmd
├── README.md
└── src/
    ├── main/
    │   ├── java/com/fp/kafkaoutbox/
    │   │   ├── controller/     # REST API and outbox visibility
    │   │   ├── messaging/      # Event contract and Kafka listener
    │   │   ├── model/          # Record, outbox, and inbox entities
    │   │   ├── repository/     # JPA persistence
    │   │   └── service/        # Transactional writes, publishing, inbox
    │   └── resources/application.yml
    └── test/java/com/fp/kafkaoutbox/
        └── OutboxDeliveryTests.java
```

## API

| Method | Route | Response |
| --- | --- | --- |
| `POST` | `/api/records` | Create a record and insert a pending outbox event |
| `PUT` | `/api/records/{id}` | Update a record and insert a pending outbox event |
| `DELETE` | `/api/records/{id}` | Delete a record and insert a pending outbox event |
| `GET` | `/api/records` | List committed records |
| `GET` | `/api/outbox` | Show event UUID, payload, status, and attempt count |

Create a record:

```powershell
Invoke-RestMethod `
  -Method Post `
  -Uri http://localhost:8080/api/records `
  -ContentType application/json `
  -Body '{"id":null,"name":"apple"}'
```

## Running locally

Start Kafka:

```powershell
docker compose up -d
```

Start the application:

```powershell
.\mvnw.cmd spring-boot:run
```

Create a record, then inspect the outbox:

```powershell
Invoke-RestMethod http://localhost:8080/api/outbox
```

The scheduled publisher reads `PENDING` rows every second. With Kafka available,
it sends the event and changes the row to `PUBLISHED`. Stop Kafka to demonstrate
failure: the attempts increase, and the row eventually becomes `DEAD_LETTER`
after the configured five attempts.

Demonstrate broker failure:

```powershell
docker compose stop kafka
# Create or update a record while Kafka is unavailable.
Invoke-RestMethod http://localhost:8080/api/outbox
docker compose start kafka
```

After Kafka restarts, the publisher retries pending rows and publishes them.

Restart Kafka or the application and rerun the publisher. Outbox replay is
retained in H2 only until the application restarts because this demo uses
in-memory storage.

## Testing

```powershell
.\mvnw.cmd test
```

The focused tests verify:

- a created record and pending outbox row share the same transaction;
- duplicate events are accepted only once by the inbox.
