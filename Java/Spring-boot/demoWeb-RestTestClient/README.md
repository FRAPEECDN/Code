# Demo Web RestTestClient

A small, runnable Spring Boot 4.2 CRUD API that demonstrates Spring Framework
7 `RestTestClient` testing. The demo exercises both MVC mock infrastructure
and a live embedded HTTP server, and shows how response assertions can cover
successful CRUD operations, bean-validation failures, and RFC 9457 problem
details.

This project is educational rather than production-ready: it uses H2
in-memory storage, has no authentication or authorization, and does not
persist records across application restarts.

## What this demo provides

- A runnable Spring MVC API for simple records.
- H2-backed persistence with Spring JDBC and parameterized SQL.
- Bean validation that produces field-level validation details.
- RFC 9457 problem responses for validation and missing-record failures.
- Two HTTP test styles based on the same `RestTestClient` API.

## What you can learn

- How mock MVC binding tests controller dispatch and exception advice without
  starting a TCP listener.
- How a random-port test starts the real embedded server and exercises JSON,
  routing, serialization, and network transport.
- How to choose mock binding for fast controller-focused coverage and live
  binding for server configuration or end-to-end HTTP confidence.
- How to assert status codes, content types, JSON paths, validation properties,
  and CRUD state with a fluent HTTP test client.

## Technology stack

- Java 25
- Spring Boot 4.2.0
- Spring Web MVC
- Spring JDBC
- H2 in-memory database
- JUnit 6 and AssertJ
- Maven wrapper
- Spring MVC Test and embedded Tomcat

## Project structure

```text
demoWeb-RestTestClient/
├── src/main/java/com/fp/resttestclient/
│   ├── controller/     # HTTP endpoints
│   ├── service/        # Application behavior
│   ├── repository/     # Spring JDBC persistence
│   ├── advice/         # RFC 9457 error mapping
│   ├── exception/      # Missing-record exception
│   └── model/          # Validated request and response record
└── src/test/java/com/fp/resttestclient/controller/
    ├── RecordControllerMockBindingTests.java
    └── RecordControllerLiveServerTests.java
```

## API

| Method | Route | Response |
| --- | --- | --- |
| `GET` | `/api/records` | `200` with all records |
| `GET` | `/api/records/{id}` | `200`, or `404` with a problem detail |
| `POST` | `/api/records` | `201`, or `400` for invalid input |
| `PUT` | `/api/records/{id}` | `200`, or `404` |
| `DELETE` | `/api/records/{id}` | `204`, or `404` |

The request and response body is:

```json
{
  "id": 1,
  "name": "apple"
}
```

Names must contain 3 to 50 characters. Validation and missing-record failures
return `application/problem+json` response bodies.

Example validation problem detail:

```json
{
  "title": "Invalid request",
  "status": 400,
  "detail": "Request validation failed",
  "errors": [
    {
      "field": "name",
      "message": "Name must contain 3 to 50 characters"
    }
  ]
}
```

Example missing-record problem detail:

```json
{
  "title": "Record not found",
  "status": 404,
  "detail": "Record not found: 9223372036854775807"
}
```

## RestTestClient bindings

The mock binding test creates the client from the full Spring
`WebApplicationContext`. It exercises MVC request handling and controller advice
without opening a listening TCP port:

```java
RestTestClient.bindToApplicationContext(applicationContext).build();
```

The live binding test starts the application on a random port and sends HTTP
requests through the network stack:

```java
RestTestClient.bindToServer()
    .baseUrl("http://localhost:" + port)
    .build();
```

Use the mock binding for fast controller-focused tests. Use the live binding
when the test needs to confirm real server configuration and HTTP serialization
behavior. Both bindings use the same `RestTestClient` assertion API.

## Running

Run the application:

```powershell
.\mvnw.cmd spring-boot:run
```

Create a record:

```powershell
Invoke-RestMethod `
  -Method Post `
  -Uri http://localhost:8080/api/records `
  -ContentType application/json `
  -Body '{"id":null,"name":"apple"}'
```

## Testing

```powershell
.\mvnw.cmd test
```

The tests demonstrate:

- mock MVC binding for a validation problem response;
- mock MVC binding for a 404 problem response;
- mock MVC binding for create and read operations;
- live random-port CRUD operations over an actual HTTP server.

The mock and live test classes reset the H2 table before every test. The
mock-binding tests execute MVC dispatch without a listening socket, while the
random-port tests start Tomcat and make real HTTP requests.
