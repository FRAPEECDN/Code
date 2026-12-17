# Foundation Observe

A Java-only OpenTelemetry demonstration built from the Foundation Gradle
template. The same shared code runs on Java 17, 21, and 25 and uses the
OpenTelemetry Java SDK directly; no Java agent or Spring dependency is needed.

The demo creates:

- **Traces:** an internal `demo.process_item` span for each attempt, including
  exception details and error status for the intentional failed example.
- **Metrics:** success/failure counters and a processing-duration histogram.
- **Logs:** OpenTelemetry API log records correlated with the active span.

## Follow the code

| Component | Responsibility |
| --- | --- |
| `App` | Reads the service name and OTLP base URL from the environment, runs two successful calls and one intentional failure, then closes the SDK. |
| `TelemetryRuntime` | Builds the OpenTelemetry SDK, gives traces/metrics/logs one `service.name`, configures the three OTLP/HTTP exporters, and flushes them on close. |
| `TelemetryDemo` | Creates the item-processing span and records its outcome in the counters, duration histogram, and span-correlated log. |
| `TelemetryDemoTest` | Checks the operation's success/failure behavior without a collector. |
| `TelemetryDemoIntegrationTest` | Uses in-memory exporters to inspect the emitted spans, metrics, and logs without Docker. |

The runtime path is `App -> TelemetryRuntime.connect(...) -> TelemetryDemo.process(...)`.
The demo method makes its span current before processing so emitted log records
inherit the trace context. On failure it records the exception and error
signals, rethrows the original exception, and still records duration and ends
the span in `finally`. `App` catches only the deliberately generated failure
so the telemetry is exported while the demonstration process exits normally.

This project is the low-level SDK version. For a Spring application where Boot
and Micrometer manage telemetry setup, compare it with
[demoWeb-Jpa-observe](../../Spring-boot/demoWeb-Jpa-observe/README.md).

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
