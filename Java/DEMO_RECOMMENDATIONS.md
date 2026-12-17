# Java Demo Recommendations

## Scope reviewed

I read the README files throughout [Foundation](./Foundation/README.md) and
[Spring-boot](./Spring-boot/README.md), including the version-specific Java
17/21/25 READMEs. I also checked representative source and Maven configuration
for the REST, Kafka, and observability demos. The Spring Boot projects target
Java 25 and use Spring Boot 4.2.0.

## What is already demonstrated

- **Core Java:** language and library fundamentals, object-oriented design,
  POJOs and records, collections, exceptions, concurrency, and Java 17/21/25
  progression. The Java 25 material already includes module imports, flexible
  constructor bodies, Stream Gatherers, scoped values, and preview structured
  concurrency. See [Foundation](./Foundation/README.md),
  [foundation-oop](./Foundation/foundation-oop/README.md), and
  [foundations](./Foundation/foundations/README.MD).
- **Java I/O and protocols:** files, Java serialization and JSON, TCP, UDP,
  HTTP/1.1, WebSocket, and virtual-thread/structured-concurrency examples in
  [foundation-io](./Foundation/foundation-io/README.md).
- **Data access:** plain JDBC, PostgreSQL, H2, SQLite, MongoDB documents,
  repository patterns, transactions, and JPA relationships. See
  [foundation-jdbc](./Foundation/foundation-jdbc/README.md),
  [foundation-mongodb](./Foundation/foundation-mongodb/README.md), and
  [demoWeb-JPA-Full](./Spring-boot/demoWeb-JPA-Full/README.md).
- **Web and service interaction:** Spring MVC CRUD APIs, a synchronous
  `RestClient` integration, PostgreSQL/MongoDB persistence, mock and live
  `RestTestClient` HTTP tests, Kafka producer-consumer/outbox delivery, and
  generic AMQP 1.0 messaging.
  See [demoWeb-REST](./Spring-boot/demoWeb-REST/README.md),
  [demoWeb-RestTestClient](./Spring-boot/demoWeb-RestTestClient/README.md),
  [demoWeb-Kafka-Outbox](./Spring-boot/demoWeb-Kafka-Outbox/README.md),
  [demoWeb-Amqp10](./Spring-boot/demoWeb-Amqp10/README.md),
  [demoWeb-Kafka-Producer](./Spring-boot/demoWeb-Kafka-Producer/README.md), and
  [demoWeb-Kafka-consumer](./Spring-boot/demoWeb-Kafka-consumer/README.md).
- **Security and operations:** Basic authentication, custom JWT, TOTP MFA,
  OpenAPI, Testcontainers, and both direct OpenTelemetry SDK and Java-agent
  examples, plus Spring Boot-managed OTLP observability and HTTP-to-Kafka
  tracing. See [demoWeb-Jpa-observe](./Spring-boot/demoWeb-Jpa-observe/README.md),
  the [security demos](./Spring-boot/README.md), and
  [Java observability guide](./OBSERVABILITY.md).

## Recommended additions

| Priority | Demo | Why it is useful |
| --- | --- | --- |
| Implemented | Spring Boot 4.2 HTTP testing with `RestTestClient` | The runnable [demoWeb-RestTestClient](./Spring-boot/demoWeb-RestTestClient/README.md) demonstrates mock MVC binding and a live random-port server. |
| Implemented | Reliable database-to-Kafka delivery | The runnable [demoWeb-Kafka-Outbox](./Spring-boot/demoWeb-Kafka-Outbox/README.md) demonstrates transactional outbox writes, retries, dead-letter state, stable event IDs, and an idempotent inbox. |
| Implemented | Boot-managed observability and cross-service tracing | [demoWeb-Jpa-observe](./Spring-boot/demoWeb-Jpa-observe/README.md) retains the direct-SDK baseline and adds a `boot-native` Maven profile. The Kafka producer and consumer add the same profile for HTTP-to-Kafka trace propagation. |
| Implemented | Java 25 compact source files and instance main methods | [foundations_25](./Foundation/foundations/foundations_25/README.MD) includes side-by-side compact and conventional source files. |
| Implemented | AMQP 1.0 alongside Kafka | [demoWeb-Amqp10](./Spring-boot/demoWeb-Amqp10/README.md) demonstrates generic Spring Boot 4.2 AMQP 1.0 sending and listening against RabbitMQ, separately from Kafka. |
| Implemented | Resilient service-to-service REST | [demoWeb-Resilient-REST](./Spring-boot/demoWeb-Resilient-REST/README.md) runs a local gateway and provider to demonstrate timeouts, selective retry, circuit breaking, and simulated dependency failures. |
| 3 | GraphQL API and transport configuration | No GraphQL demo is present. A small query/mutation API would make Boot 4.2's configurable GraphQL HTTP and SSE methods tangible and contrast GraphQL with the existing REST endpoints. |

### 1. `RestTestClient` for HTTP tests

Status: implemented in
[demoWeb-RestTestClient](./Spring-boot/demoWeb-RestTestClient/README.md).

Extend one existing CRUD project, preferably
[demoWeb-Jdbc](./Spring-boot/demoWeb-Jdbc/README.md), with `RestTestClient`
tests for validation errors, problem responses, and successful CRUD. Show both
a mock MVC binding and a live random-port test so the difference between
controller-level and full HTTP testing is visible. Keep MockMvc examples as a
valid alternative rather than replacing every existing test.

Boot 4.2's release notes deprecate `TestRestTemplate` support and point to
`RestTestClient`; the [Spring Framework reference](https://docs.spring.io/spring-framework/reference/testing/resttestclient.html)
describes mock and live-server bindings.

### 2. Reliable database-to-Kafka flow

Status: implemented in
[demoWeb-Kafka-Outbox](./Spring-boot/demoWeb-Kafka-Outbox/README.md).

Build on the existing
[producer](./Spring-boot/demoWeb-Kafka-Producer/README.md) and
[consumer](./Spring-boot/demoWeb-Kafka-consumer/README.md):

1. Write the business row and an outbox event in the same database transaction.
2. Publish pending events asynchronously, recording attempts and delivery state.
3. Give each event a stable ID and make the consumer idempotent.
4. Demonstrate retry limits, a dead-letter path, and event schema/version
   compatibility.
5. Test broker failure after commit, duplicate delivery, and restart/replay.

This teaches the delivery guarantee honestly: the outbox avoids losing the
intent to publish, while publishing and consuming are generally at-least-once
and therefore require idempotency.

### 3. Spring Boot 4.2 observability

Status: implemented in
[demoWeb-Jpa-observe](./Spring-boot/demoWeb-Jpa-observe/README.md), with
cross-service profiles in
[demoWeb-Kafka-Producer](./Spring-boot/demoWeb-Kafka-Producer/README.md) and
[demoWeb-Kafka-consumer](./Spring-boot/demoWeb-Kafka-consumer/README.md).

Keep the current direct-SDK sample as the low-level baseline. Add a
Boot-managed variant in
[demoWeb-Jpa-observe](./Spring-boot/demoWeb-Jpa-observe/README.md) that uses
Spring observations and Boot configuration for export. Demonstrate:

- one common OTLP endpoint/header/compression configuration for traces, metrics,
  and logs;
- the OpenTelemetry semantic-convention option;
- correlation from an incoming HTTP request through a Kafka event and consumer;
- verification of trace IDs, spans, metrics, and logs in the existing local
  stack.

The [Boot 4.2 release notes](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.2-Release-Notes)
describe the common OTLP fallback and semantic-convention support.

### 4. Java 25 compact launch examples

Status: implemented in
[foundations_25](./Foundation/foundations/foundations_25/README.MD).

Add a small Java 25-only lesson to the Foundation examples that runs the same
simple program first with a conventional class and then as a compact source
file with an instance `main` method. Keep it separate from the shared Java
17/21 source sets. This fills a clear gap in the current Java 25 progression
and complements its existing language-feature examples. See
[JEP 512](https://openjdk.org/jeps/512).

### 5. AMQP 1.0 comparison

Status: implemented in
[demoWeb-Amqp10](./Spring-boot/demoWeb-Amqp10/README.md).

Create a small Spring Boot 4.2 producer/consumer example using the generic
AMQP 1.0 starter, or add it as a clearly separated variant beside the Kafka
pair. Reuse a versioned event record and compare delivery, acknowledgements,
retry/DLQ configuration, and local broker setup. Boot 4.2's AMQP 1.0 support
and the distinction from RabbitMQ's AMQP 0.9 support are covered in the
[release notes](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.2-Release-Notes).

### 6–7. Resilient REST and GraphQL

- For REST, see the implemented
  [demoWeb-Resilient-REST](./Spring-boot/demoWeb-Resilient-REST/README.md):
  it runs two local applications and simulates slow, unavailable, and malformed
  upstream responses with bounded timeouts, safe-GET retries, and a circuit
  breaker.
- For GraphQL, add a small API over the existing academic entities, then show
  query/mutation validation and Boot 4.2's allowed HTTP methods for GraphQL
  and SSE. Keep it separate from the CRUD API so the API styles can be
  compared.

## Suggested order

The recommended examples for HTTP testing, reliable Kafka delivery,
Boot-managed observability, Java 25 compact source files, AMQP 1.0, and
resilient REST are implemented:
`RestTestClient` in [demoWeb-RestTestClient](./Spring-boot/demoWeb-RestTestClient/README.md),
the transactional outbox in
[demoWeb-Kafka-Outbox](./Spring-boot/demoWeb-Kafka-Outbox/README.md), and
Boot-managed observability in
[demoWeb-Jpa-observe](./Spring-boot/demoWeb-Jpa-observe/README.md), Java 25
compact source files in
[foundations_25](./Foundation/foundations/foundations_25/README.MD), AMQP 1.0 in
[demoWeb-Amqp10](./Spring-boot/demoWeb-Amqp10/README.md), and resilient REST in
[demoWeb-Resilient-REST](./Spring-boot/demoWeb-Resilient-REST/README.md).

The remaining priority is GraphQL.

Avoid adding features only to check a version-release checklist. Each new demo
should include a runnable scenario, a failure case, a focused automated test,
and README guidance explaining what the example does not guarantee.
