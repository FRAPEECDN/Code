# Demo Web AMQP 1.0

A focused Spring Boot 4.2 comparison demo for broker-neutral AMQP 1.0 messaging.
It uses Spring Boot's generic AMQP 1.0 support, not the RabbitMQ AMQP 0.9.1
client or Spring AMQP 0.9 listener APIs.

## What this demo provides

- A small in-memory CRUD API.
- A versioned-change event with an UUID, operation, record, and timestamp.
- Generic `AmqpClient` sending to an AMQP 1.0 queue address.
- A generic `@AmqpListener` receiver and an in-memory event store.
- A local RabbitMQ 4.1.1 broker for a runnable example.
- Kafka and AMQP comparison guidance for protocol and delivery choices.

## Follow a record change

1. [`RecordController`](src/main/java/com/fp/amqp10/controller/RecordController.java)
   changes the in-memory record and calls the publisher for create, update, or
   delete operations.
2. [`RecordChangePublisher`](src/main/java/com/fp/amqp10/messaging/RecordChangePublisher.java)
   wraps the operation and record in a versioned event with an event ID and
   timestamp, then sends it to the configured AMQP 1.0 address.
3. [`RecordChangeListener`](src/main/java/com/fp/amqp10/messaging/RecordChangeListener.java)
   receives the event from the broker and passes it to
   [`ReceivedEventStore`](src/main/java/com/fp/amqp10/messaging/ReceivedEventStore.java).
4. The `GET /api/records/events` endpoint returns the listener's in-memory
   event history. [`RecordChangeEvent`](src/main/java/com/fp/amqp10/messaging/RecordChangeEvent.java)
   is the message contract shared by publisher and listener.

The record store and received-event store are both in memory. Publishing is
performed after the local record map changes, so this sample does not provide
atomic database-and-message delivery; it is intended to teach the generic
AMQP 1.0 client/listener path and compare it with Kafka.

## Technology stack

- Java 25
- Spring Boot 4.2.0
- Generic AMQP 1.0 starter
- Spring AMQP 4.2 client and listener infrastructure
- RabbitMQ 4.1.1 for local AMQP 1.0 access
- Maven wrapper
- JUnit 6 and AssertJ

## Run locally

Start RabbitMQ:

```powershell
docker compose up -d
```

The Compose healthcheck declares the durable `simple-record-events` queue.
Docker reports the broker healthy only after the queue is available, keeping
the listener address reproducible before the application starts.

Start the application:

```powershell
.\mvnw.cmd spring-boot:run
```

Create a record:

```powershell
Invoke-RestMethod `
  -Method Post `
  -Uri http://localhost:8083/api/records `
  -ContentType application/json `
  -Body '{"id":null,"name":"apple"}'
```

View delivered events:

```powershell
Invoke-RestMethod http://localhost:8083/api/records/events
```

RabbitMQ management is available at
<http://localhost:15672> with `guest` / `guest`.

## API

| Method | Route | Behavior |
| --- | --- | --- |
| `POST` | `/api/records` | Create a record and publish `CREATE` |
| `PUT` | `/api/records/{id}` | Update a record and publish `UPDATE` |
| `DELETE` | `/api/records/{id}` | Delete a record and publish `DELETE` |
| `GET` | `/api/records` | List in-memory records |
| `GET` | `/api/records/events` | List received event history |

## AMQP 1.0 versus Kafka

| Topic | Kafka | AMQP 1.0 |
| --- | --- | --- |
| Primary model | Partitioned, append-only log | Broker queues and exchanges/address routing |
| Consumer state | Group offsets retained by Kafka | Delivery and acknowledgements managed by broker/listener |
| Replay | Strong replay through offsets/log retention | Broker-specific queue and retention behavior |
| Delivery unit | Record retained in a partition | Routed message delivered to a queue/address |
| Scaling | Consumer groups and partitions | Broker and receiver configuration |
| Use this demo for | Event-log and stream semantics | Portable queued message semantics |

AMQP 1.0 support and acknowledgement behavior differ by broker. This demo uses
RabbitMQ locally to make the protocol runnable, but the generic Spring client
is intended to remain portable across AMQP 1.0-compatible brokers.

This demo does not demonstrate transactions, durable broker-topology setup,
dead-letter configuration, backpressure, schema registry, or exactly-once
delivery.

## Testing

```powershell
.\mvnw.cmd test
```

The unit tests verify newest-first event retention and listener inbox behavior
without requiring a broker.
