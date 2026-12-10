# Foundation Observe

A Java-only OpenTelemetry demonstration built from the Foundation Gradle
template. The same shared code runs on Java 17, 21, and 25 and uses the
OpenTelemetry Java SDK directly; no Java agent or Spring dependency is needed.

The demo creates:

- **Traces:** an internal `demo.process_item` span for each attempt, including
  exception details and error status for the intentional failed example.
- **Metrics:** success/failure counters and a processing-duration histogram.
- **Logs:** OpenTelemetry API log records correlated with the active span.

## Run against the local observability stack

Start the services described in [`OBSERVABILITY.md`](../../OBSERVABILITY.md)
from the `Java` directory:

```powershell
docker compose -f ..\Docker\java-observability-dev\docker-compose.yml up -d
```

Run the demo with any installed target JDK:

```powershell
.\gradlew.bat :java17:run
.\gradlew.bat :java21:run
.\gradlew.bat :java25:run
```

The defaults export OTLP/HTTP to `http://localhost:4318` and set the service
name to `foundation-observe`. Override `OTEL_SERVICE_NAME` and
`OTEL_EXPORTER_OTLP_ENDPOINT` in the environment to use a distinct name or
collector address. Shutdown flushes pending spans, metrics, and log records.

Explore traces and metrics in Grafana at <http://localhost:3000>. The collector
forwards logs to Loki's OTLP endpoint; in Grafana Explore, select Loki and query
`{service_name="foundation-observe"}`. Host-run process output is not needed for
log collection because the Java SDK exports log records directly over OTLP.

## Tests

```powershell
.\gradlew.bat test
```

The unit tests cover valid and invalid demo operations. The SDK integration
test wires in-memory span, metric, and log exporters and verifies that success
and failure events produce all three telemetry signals without requiring the
Docker stack.
