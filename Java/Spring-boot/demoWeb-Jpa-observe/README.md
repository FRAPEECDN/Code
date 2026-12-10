# Demo Web JPA Observability

A Spring Boot 4 and Java 25 demo based on `demoWeb-Jpa`. It preserves the
existing validated Spring MVC CRUD API, Spring Data JPA persistence, and
PostgreSQL support, and adds a Java OpenTelemetry SDK example that exports
traces, metrics, and correlated logs over OTLP/HTTP.

## Telemetry demonstration

The endpoint `GET /api/observability/demo?item=sample-order` emits:

- an internal `demo.process_item` span;
- processed/failed item counters and a processing-duration histogram;
- an OpenTelemetry log record attached to the active span.

Sending an empty `item` deliberately throws an `IllegalArgumentException` after
recording a failed span, counter, and error log. The duration histogram records
both successful and failed attempts.

The SDK uses `OTEL_SERVICE_NAME` (defaults to the Spring application name) and
`OTEL_EXPORTER_OTLP_ENDPOINT` (defaults to `http://localhost:4318`). Signal
paths are appended automatically. The Spring bean closes the SDK on shutdown
so batched spans/logs and the final metric collection are flushed.

## Run with the local observability stack

From the `Java` directory, start the services described in
[`OBSERVABILITY.md`](../../OBSERVABILITY.md):

```powershell
docker compose -f ..\Docker\java-observability-dev\docker-compose.yml up -d
```

Start the PostgreSQL database and application from this project directory.
Set the database credentials and encryption key in the process environment as
described in [`demoWeb-Jpa`](../demoWeb-Jpa/README.md), then run:

```powershell
.\scripts\run-with-docker-db.ps1
```

Call the demo and use Swagger UI:

```powershell
Invoke-RestMethod "http://localhost:8081/api/observability/demo?item=sample-order"
Start-Process "http://localhost:8081/swagger-ui/index.html"
```

View traces in Tempo, metrics in Prometheus, and OTLP logs in Loki through
Grafana at <http://localhost:3000>. The existing CRUD endpoints remain under
`/api/simple`; Spring Actuator exposes health, info, and metrics under
`/actuator`.

## Tests

Run unit tests:

```powershell
.\mvnw.cmd test
```

Run only the Spring HTTP/telemetry integration test (H2 and in-memory
OpenTelemetry exporters; no Docker required):

```powershell
.\mvnw.cmd "-Dit.test=TelemetryDemoIT" verify
```

The integration test drives the endpoint through a random-port Spring Boot
server with both successful and failing inputs, then verifies exported spans,
metric values, and trace-correlated success/error logs.
The existing PostgreSQL/Testcontainers integration suite can be run with
`.\mvnw.cmd verify` when Docker is available.
