# Spring Boot Demos

All fifteen projects in this folder use Spring Boot 4 and target Java 25 only; there are no Java 17 or Java 21 variants here. Each project is built independently. Its README has the complete prerequisites and build, run, and test instructions.

## Suggested review paths

Each project README explains the example's purpose, the roles of its main
components, how to run and test it, and the behavior it intentionally does not
provide. The project rows below are independent applications; follow these
paths when you want to compare related designs:

- **Persistence:** compare the same CRUD shape in
  [JPA](demoWeb-Jpa/README.md), [JDBC](demoWeb-Jdbc/README.md), and
  [MongoDB](demoWeb-mongo/README.md), then look at the broader relationship
  model in [JPA Full](demoWeb-JPA-Full/README.md).
- **HTTP:** distinguish inbound request testing in
  [RestTestClient](demoWeb-RestTestClient/README.md) from outbound calls in
  [REST](demoWeb-REST/README.md), then follow the two-service failure scenarios
  in [Resilient REST](demoWeb-Resilient-REST/README.md).
- **Messaging:** trace a producer into its
  [Kafka consumer](demoWeb-Kafka-consumer/README.md), compare its delivery
  limits with the [transactional outbox](demoWeb-Kafka-Outbox/README.md), then
  contrast Kafka with [AMQP 1.0](demoWeb-Amqp10/README.md).
- **Cross-cutting concerns:** compare direct SDK and Boot-managed
  [observability](demoWeb-Jpa-observe/README.md), then review the separate
  [Basic Auth](securityDemo-BasicAuth/README.md), [JWT](securityDemo-Jwt/README.md),
  and [TOTP](securityDemo-Totp/README.md) security flows.

| Project | What it demonstrates |
| --- | --- |
| [demoWeb-Jpa](demoWeb-Jpa/README.md) | **Example:** A validated MVC CRUD API backed by JPA and PostgreSQL, with OpenAPI and H2/Testcontainers tests. **Learn:** Spring MVC validation, Spring Data JPA repositories, JPA persistence, API documentation, and database test setup. |
| [demoWeb-Kafka-Producer](demoWeb-Kafka-Producer/README.md) | **Example:** A JPA/PostgreSQL CRUD API that publishes record-change events to Kafka. **Learn:** Publishing domain events after data changes, Kafka producer configuration, message contracts, and failure behavior. |
| [demoWeb-Kafka-consumer](demoWeb-Kafka-consumer/README.md) | **Example:** A Kafka consumer for producer events, with a REST API, Swagger UI, and browser event viewer. **Learn:** Kafka listener configuration, consumer behavior, viewing asynchronous events, and connecting messaging with HTTP. |
| [demoWeb-Jpa-observe](demoWeb-Jpa-observe/README.md) | **Example:** The JPA CRUD API with both a direct Java OpenTelemetry SDK and a Spring Boot-managed OTLP variant, plus Kafka cross-service tracing. **Learn:** OpenTelemetry SDK setup, Spring Boot auto-configuration, OTLP traces/metrics/logs, HTTP-to-Kafka propagation, and framework-managed observability. |
| [demoWeb-JPA-Full](demoWeb-JPA-Full/README.md) | **Example:** JPA entities and repositories that demonstrate scalar types, enums, and one-to-one, one-to-many, many-to-one, and many-to-many mappings. **Learn:** Object-relational mapping choices and how association ownership and fetching affect a Java data model. |
| [demoWeb-Jdbc](demoWeb-Jdbc/README.md) | **Example:** The validated CRUD API implemented with Spring JDBC and parameterized SQL instead of an ORM. **Learn:** `JdbcTemplate`/SQL operations, explicit row mapping, database schema setup, and the manual approach to persistence. |
| [demoWeb-mongo](demoWeb-mongo/README.md) | **Example:** The validated CRUD API backed by Spring Data MongoDB. **Learn:** Document persistence, repository conventions, MongoDB mappings, and when a document store differs from a relational database. |
| [demoWeb-REST](demoWeb-REST/README.md) | **Example:** An outbound HTTP integration using `RestClient` with configurable timeouts and upstream error mapping. **Learn:** Configuring HTTP clients, handling slow or failed upstream responses, asserting HTTP calls, and translating external errors into API responses. |
| [demoWeb-Resilient-REST](demoWeb-Resilient-REST/README.md) | **Example:** A local gateway and upstream service that simulate normal, slow, unavailable, and malformed responses. **Learn:** Outbound client deadlines, selective bounded retries for safe GETs, circuit-breaker state transitions, and translating dependency failures into HTTP responses. |
| [demoWeb-RestTestClient](demoWeb-RestTestClient/README.md) | **Example:** A CRUD API tested with Spring Framework 7 `RestTestClient` using mock MVC binding and a live random-port HTTP server. **Learn:** Controller validation and problem responses, fast mock MVC testing, real embedded-server HTTP testing, and the tradeoffs between both bindings. |
| [demoWeb-Kafka-Outbox](demoWeb-Kafka-Outbox/README.md) | **Example:** A transactional database-outbox, Kafka publisher, retry/dead-letter state, and idempotent inbox consumer. **Learn:** Reliable delivery after database commits, at-least-once delivery, stable event IDs, replay, retry limits, and duplicate-event handling. |
| [demoWeb-Amqp10](demoWeb-Amqp10/README.md) | **Example:** A generic Spring Boot AMQP 1.0 producer and listener with a local RabbitMQ broker. **Learn:** Broker-neutral AMQP 1.0 addresses, queued-message delivery, acknowledgements and listener configuration, and the differences from Kafka partition logs. |
| [securityDemo-Jwt](securityDemo-Jwt/README.md) | **Example:** Stateless bearer-token authentication using a custom JWT filter, users, roles, authorities, CSRF protection, and Swagger. **Learn:** JWT request processing, access-control rules, role/authority authorization, and security configuration boundaries. |
| [securityDemo-BasicAuth](securityDemo-BasicAuth/README.md) | **Example:** In-memory HTTP Basic and form-login security with role/authority rules, CSRF protection, method security, and Swagger. **Learn:** Spring Security authentication mechanisms, endpoint and method authorization, and CSRF behavior in a browser-style login flow. |
| [securityDemo-Totp](securityDemo-Totp/README.md) | **Example:** Password login followed by a TOTP multifactor challenge and role authorization. **Learn:** Stateful session security, MFA step-up flow, post-MFA authorization, and protection of CSRF and authenticated sessions. |

These are instructional examples, not production-ready authentication configurations. In particular, the security demos use in-memory demonstration accounts and credentials; consult each project README for its specific behavior and limitations.

## Test and coverage reports

Run `.\mvnw.cmd clean verify` in each project directory to run unit and
integration tests and generate its JaCoCo report at
`target/site/jacoco/index.html` (with XML at `target/site/jacoco/jacoco.xml`).
Integration tests may start Docker containers; see each project's README for
its prerequisites. The requested 95% target is the test-case pass rate, not a
universal JaCoCo coverage threshold.
