# Java Observability Demo

This guide connects the Java projects in this folder to the Kafka-free
observability stack at `..\Docker\java-observability-dev`. The same setup works
for a standalone Java application and a Spring Boot application.

## Start the observability stack

In PowerShell:

```powershell
Set-Location C:\Development\Code\Code\Java
docker compose -f ..\Docker\java-observability-dev\docker-compose.yml up -d
docker compose -f ..\Docker\java-observability-dev\docker-compose.yml ps
```

The stack exposes these local services:

| Service | URL |
| --- | --- |
| Grafana | <http://localhost:3000> (`admin` / `admin`) |
| Prometheus | <http://localhost:9090> |
| Loki | <http://localhost:3100> |
| Tempo | <http://localhost:3200> |
| OpenTelemetry Collector (OTLP/gRPC) | `localhost:4317` |
| OpenTelemetry Collector (OTLP/HTTP) | <http://localhost:4318> |
| Grafana Alloy | <http://localhost:12345> |

This stack uses host ports also used by the Kafka observability stack. Stop one
before starting the other if both are checked out and running:

```powershell
docker compose -f ..\Docker\java-observability-dev\docker-compose.yml down
```

## Add OpenTelemetry to either Java project

Use the OpenTelemetry Java agent to automatically instrument supported Java
libraries without adding Spring-specific telemetry code. The agent can emit
traces and runtime/library metrics over OTLP. It does not instrument arbitrary
business methods automatically; add OpenTelemetry API instrumentation for
custom spans when needed.

Download the agent outside the source tree so it is not accidentally committed:

```powershell
$otelVersion = "2.15.0"
$otelDir = Join-Path $env:LOCALAPPDATA "OpenTelemetry"
New-Item -ItemType Directory -Force -Path $otelDir | Out-Null
$env:OTEL_AGENT = Join-Path $otelDir "opentelemetry-javaagent.jar"
Invoke-WebRequest `
  -Uri "https://github.com/open-telemetry/opentelemetry-java-instrumentation/releases/download/v$otelVersion/opentelemetry-javaagent.jar" `
  -OutFile $env:OTEL_AGENT
```

Configure the current PowerShell session for whichever project you run:

```powershell
$env:OTEL_SERVICE_NAME = "plain-java-demo" # Change to a distinct name per app
$env:OTEL_EXPORTER_OTLP_ENDPOINT = "http://localhost:4318"
$env:OTEL_EXPORTER_OTLP_PROTOCOL = "http/protobuf"
$env:OTEL_TRACES_EXPORTER = "otlp"
$env:OTEL_METRICS_EXPORTER = "otlp"
$env:OTEL_LOGS_EXPORTER = "none"
```

Start the application with the agent attached to the **application JVM**:

```powershell
java "-javaagent:$env:OTEL_AGENT" -jar .\path\to\your-app.jar
```

For a standalone application launched by main class, use its normal classpath
and main class instead of `-jar`:

```powershell
java "-javaagent:$env:OTEL_AGENT" -cp ".\path\to\classes;.\path\to\dependencies\*" com.example.Main
```

Use the same agent and OTLP settings for a Spring Boot executable JAR:

```powershell
$env:OTEL_SERVICE_NAME = "spring-boot-demo"
java "-javaagent:$env:OTEL_AGENT" -jar .\path\to\spring-boot-app.jar
```

For an IDE launch, put `-javaagent:<full-path-to-opentelemetry-javaagent.jar>`
in the run configuration's VM options and set the `OTEL_*` variables in
that run configuration's environment. Keep service names distinct when running
both apps so their telemetry can be filtered separately.

For an application running in Docker, attach its Compose service to the
observability network and use the collector's service name instead of
`localhost`:

```yaml
services:
  app:
    environment:
      OTEL_SERVICE_NAME: docker-java-demo
      OTEL_EXPORTER_OTLP_ENDPOINT: http://otel-collector:4318
      OTEL_EXPORTER_OTLP_PROTOCOL: http/protobuf
    networks: [observability]

networks:
  observability:
    external: true
    name: java-observability-dev_observability
```

## View telemetry

- **Metrics:** In Grafana, open Explore and select Prometheus. The collector
  exports OTLP metrics for Prometheus to scrape. Data appears after the app
  emits metrics and the collector scrape completes.
- **Traces:** In Grafana, open Explore and select Tempo. Look up traces by
  service name. HTTP server/client and common library spans require supported
  frameworks/libraries and traffic through the instrumented code.
- **Container logs:** Alloy collects Docker container stdout/stderr into Loki.
  Host-run Java processes are not Docker containers, so their console output
  is not collected automatically; run the app in a container or configure a
  separate log shipping path if host logs are needed.

Check container health and startup output if telemetry does not appear:

```powershell
docker compose -f ..\Docker\java-observability-dev\docker-compose.yml ps
docker compose -f ..\Docker\java-observability-dev\docker-compose.yml logs otel-collector
```

This is a local demo stack with local storage and development Grafana
credentials; do not use it as a production deployment.
