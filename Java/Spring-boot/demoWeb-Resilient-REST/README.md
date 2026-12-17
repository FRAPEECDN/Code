# Resilient Service-to-Service REST

A Spring Boot 4.2 / Java 25 example of one local service calling another with
Spring's synchronous `RestClient`. This is a single Maven project that runs as
two separate applications: a gateway and a small upstream product service.
Both are local; no database, broker, Docker, or public API is required.

## What this project demonstrates

- Setting connection and response timeouts on an outbound `RestClient`
- Retrying only bounded, transient failures for an idempotent `GET`
- Not retrying malformed responses or `404` responses
- A small circuit breaker with `CLOSED`, `OPEN`, and `HALF_OPEN` states
- Translating not-found, upstream failure, timeout, and open-circuit cases into
  local HTTP responses
- Simulating normal, slow, unavailable, and malformed upstream behavior
- Inspecting provider attempt counts and gateway breaker state

The retry count includes the initial call: `UPSTREAM_MAX_ATTEMPTS=2` means one
initial request and at most one retry. A breaker failure is recorded once per
gateway request after its retries finish, not once per HTTP attempt.

## Follow a request through the components

| Component | Responsibility |
| --- | --- |
| [`GatewayController`](src/main/java/com/fp/resilientrest/controller/GatewayController.java) | Accepts the product ID and scenario, and exposes the breaker snapshot. |
| [`ResilientProductService`](src/main/java/com/fp/resilientrest/service/ResilientProductService.java) | Obtains breaker permission, retries only classified transient failures within the attempt limit, then records one logical success or failure. |
| [`RestProductClient`](src/main/java/com/fp/resilientrest/client/RestProductClient.java) | Makes the HTTP GET and turns upstream status, timeout, connection, and decoding failures into typed application exceptions. |
| [`CircuitBreaker`](src/main/java/com/fp/resilientrest/resilience/CircuitBreaker.java) | Guards the gateway with `CLOSED`, `OPEN`, and single-probe `HALF_OPEN` states. |
| [`UpstreamController`](src/main/java/com/fp/resilientrest/controller/UpstreamController.java) | Implements the local provider's four scenarios and counts requests per scenario. |
| [`ApiExceptionHandler`](src/main/java/com/fp/resilientrest/exception/ApiExceptionHandler.java) | Converts domain/client failures to `404`, `502`, `503`, or `504` problem responses. |

For a normal request, the controller calls the service, which asks the breaker
for permission before the client sends the GET. A success closes/reset the
breaker; a missing product is returned as `404` but is not treated as an
upstream outage. Retryable failures are retried by the service; after attempts
are exhausted, the breaker records one failure for that whole gateway request.
The provider's diagnostics endpoint lets you compare logical gateway calls
with actual HTTP attempts.

## Run the two services

Requirements: Java 25 and PowerShell. No separate Maven installation is needed.
Open two PowerShell terminals in this project directory.

In terminal 1, start the provider on port 8085:

```powershell
$env:SERVER_PORT = "8085"
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=upstream"
```

In terminal 2, start the gateway on port 8084:

```powershell
$env:SERVER_PORT = "8084"
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=gateway"
```

The gateway expects the upstream at `http://localhost:8085` by default.
Override it with `UPSTREAM_BASE_URL` if needed.

## Try the scenarios

Normal product response:

```powershell
Invoke-RestMethod "http://localhost:8084/api/products/1"
```

The local product IDs are `1` (Keyboard) and `2` (Mouse). Any other ID returns
`404 Not Found` without counting as an upstream failure.

The gateway forwards the scenario query to the provider:

```powershell
Invoke-RestMethod "http://localhost:8084/api/products/1?scenario=unavailable"
Invoke-RestMethod "http://localhost:8084/api/products/1?scenario=slow"
Invoke-RestMethod "http://localhost:8084/api/products/1?scenario=malformed"
```

The unavailable scenario returns `503` from the provider. The gateway retries
it up to the configured attempt limit, then returns `502 Bad Gateway`. The slow
scenario exceeds the default 400 ms response timeout and returns
`504 Gateway Timeout` after its retry allowance. The malformed response is not
retried and is mapped to `502`.

Inspect provider call counts and gateway state:

```powershell
Invoke-RestMethod "http://localhost:8085/internal/diagnostics/attempts"
Invoke-RestMethod "http://localhost:8084/api/resilience"
```

Two failed gateway requests open the circuit by default. While it is open, a
gateway request returns `503 Service Unavailable` without calling the provider.
After the 15-second open interval, one request is admitted as the half-open
probe: success closes the circuit; failure opens it again. Restart the gateway
to reset its in-memory breaker and retry counters.

## Configuration

| Environment variable | Default | Purpose |
| --- | --- | --- |
| `SERVER_PORT` | `8084` | Port for the current profile; set to `8085` for upstream |
| `UPSTREAM_BASE_URL` | `http://localhost:8085` | Gateway's upstream URL |
| `UPSTREAM_CONNECT_TIMEOUT` | `300ms` | Maximum outbound connection time |
| `UPSTREAM_READ_TIMEOUT` | `400ms` | Maximum time waiting for the upstream response |
| `UPSTREAM_MAX_ATTEMPTS` | `2` | Total attempts for retryable failures, including the first call |
| `UPSTREAM_RETRY_BACKOFF` | `100ms` | Delay between retry attempts |
| `CIRCUIT_FAILURE_THRESHOLD` | `2` | Failed gateway requests before opening the circuit |
| `CIRCUIT_OPEN_DURATION` | `15s` | Time before a single half-open probe is admitted |
| `PROVIDER_SLOW_DELAY` | `2s` | Delay used by the provider's slow scenario |

Configuration is in `src/main/resources/application.yml`.

## Tests

Run the focused unit tests:

```powershell
.\mvnw.cmd test
```

The tests verify attempt limits, retry classification, breaker opening, and
half-open recovery. They run without either application or any external service.

## Learning boundary

The circuit breaker is a small, synchronized teaching implementation, not a
production resilience library. State is in memory and local to one gateway
process; there is no distributed breaker state, bulkhead, rate limiting,
metrics integration, jitter, or request cancellation. The retry policy is
deliberately limited to `GET` and transient transport failures or upstream
`500`, `502`, `503`, and `504` responses. Production
systems should use a maintained resilience library and tune deadlines and
policies to their own service-level objectives.
