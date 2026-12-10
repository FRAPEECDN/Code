# Code Examples and Reference

This repository collects development examples and reusable project templates. It is intended as a practical reference for projects I work with.

## Java

`Java` contains independent Java learning projects and Spring Boot demos:

- [Foundation](Java/Foundation/README.md) includes Java fundamentals, collections, I/O, JDBC, MongoDB, Kafka, observability, and reusable Gradle and Maven templates. Several projects include Java 17, 21, and 25 variants.
- [Spring Boot](Java/Spring-boot/README.md) contains nine standalone web, outbound HTTP, and security demos, including CRUD APIs backed by JPA, JDBC, and MongoDB, an observability example, and authentication examples.

Each project has its own README with prerequisites and build, run, and test instructions.

## Docker

[`Docker`](Docker/README.md) contains local development environments managed with Docker Compose:

- `kafka-dev-docker`: single-node Kafka for application development and testing.
- `kafka-observability-dev`: Grafana, Prometheus, Loki, Tempo, and Alloy for local application observability, with optional Kafka UI.
- `java-observability-dev`: a Kafka-free observability stack for Java and Spring Boot applications.
- `mongodb-docker-secrets-package`: MongoDB with Mongo Express.
- `postgres-db`: PostgreSQL with Docker Secrets.
- `postgres-db-admin`: PostgreSQL and pgAdmin with Docker Secrets.

The Compose files, initialization scripts, service configuration, and READMEs are part of the examples and should be committed. Local build output, coverage data, IDE metadata, and operating-system files are excluded by `.gitignore`.

## Source and AI

Some examples may be AI-assisted. Code is included as a learning and reference aid, with the goal of understanding how it works.
