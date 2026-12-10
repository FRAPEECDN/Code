# Demo Web REST Client

A Spring Boot 4 / Java 25 example of calling an external HTTP API with
Spring's synchronous `RestClient`. The application exposes a small local
endpoint that reads a post from JSONPlaceholder; it has no database, Kafka, or
messaging dependency.

## What this project demonstrates

- Configuring and injecting a `RestClient` using Spring Boot
- Externalizing the remote base URL and HTTP connection/read timeouts
- Mapping an external JSON response to a local Java record
- Translating an upstream `404` to local `404 Not Found` and other upstream
  failures to `502 Bad Gateway`
- Testing outbound HTTP calls with `MockRestServiceServer`, without network
  access

## Configuration

| Setting | Default | Purpose |
| --- | --- | --- |
| `EXTERNAL_API_BASE_URL` | `https://jsonplaceholder.typicode.com` | Base URL of the external posts API |
| `SERVER_PORT` | `8081` | Port for this application's API |
| `spring.http.client.connect-timeout` | `2s` | Maximum time to establish an outbound connection |
| `spring.http.client.read-timeout` | `5s` | Maximum time to wait for an outbound response |

JSONPlaceholder is a public demo API. Its availability and responses are
outside this application's control. Set `EXTERNAL_API_BASE_URL` to another
compatible service when running against a different endpoint.

## Run

Requirements: Java 25 and PowerShell. A separate Maven installation is not
needed because the Maven wrapper is included.

From this directory:

```powershell
.\mvnw.cmd spring-boot:run
```

The local API calls the external service when requested:

```powershell
Invoke-RestMethod "http://localhost:8081/api/posts/1"
```

The response contains the external post's `userId`, `id`, `title`, and `body`.
Post IDs not found by the upstream service return `404`; connection failures
and other upstream errors return `502` as an RFC 9457 problem response.

## OpenAPI

- OpenAPI JSON: <http://localhost:8081/v3/api-docs>
- Swagger UI: <http://localhost:8081/swagger-ui/index.html>

## Tests

Run all tests:

```powershell
.\mvnw.cmd test
```

The outbound client tests use a mock HTTP server to verify the request,
response mapping, and upstream error handling. MVC tests verify the local API
responses and input validation. The tests do not call JSONPlaceholder and do
not require Docker.
