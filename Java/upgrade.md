# JUnit 5 to JUnit 6 upgrade assessment

**Assessment date:** 2026-12-17
**Scope:** all project roots under `Foundation` and `Spring-boot` (26 roots).
**Status:** assessment and migration plan only; JUnit dependencies have not been
changed by this document.

## Executive summary

The migration is low risk and mostly a dependency-alignment task:

- The 15 Spring Boot projects already resolve JUnit Jupiter **6.1.3** through
  Spring Boot **4.2.0** test starters. A dependency-tree check of
  `demoWeb-REST` confirmed Jupiter API, params, engine, and Platform artifacts
  all resolve at 6.1.3. The other Spring Boot projects use the same parent and
  have no explicit JUnit version overrides.
- The Foundation projects still pin Jupiter **5.12.1** and Platform
  **1.12.1**. Upgrade these centrally through their shared Maven parent and
  Gradle version catalogs, aligning all JUnit artifacts to **6.1.3**.
- All configured Java targets are 17 or newer. This meets JUnit 6's Java 17
  runtime baseline, including the Java 17 Foundation variants.
- The source scan found Jupiter tests throughout the projects, but no JUnit 4
  imports, Vintage engine, JUnit 4 runners/rules, or references to the scanned
  JUnit 6-removed Platform APIs. No mass source or annotation rename is
  expected.
- Integration coverage must remain part of the migration gate. Seven Spring
  Boot projects use Maven Failsafe for 30 `*IT` classes; Foundation's
  integration-style tests run through its normal Gradle/Maven test tasks.

The current JUnit release used for this assessment is 6.1.3. See the upstream
[JUnit 5-to-6 upgrade guide](https://github.com/junit-team/junit-framework/wiki/Upgrading-to-JUnit-6.0),
[JUnit 6 release notes](https://docs.junit.org/current/release-notes.html), and
[build-tool support guide](https://docs.junit.org/current/running-tests/build-support.html).

## Project inventory

### Foundation: Gradle

Each root below has a Gradle version catalog pinning Jupiter 5.12.1 and
Platform 1.12.1, and configures tests with `useJUnitPlatform()`. All seven
Gradle wrappers use Gradle 9.2.0.

| Project root | Variants / migration notes |
| --- | --- |
| [foundation-collection](./Foundation/foundation-collection/) | Java 17, 21, and 25 variants |
| [foundation-gradle-template](./Foundation/foundation-gradle-template/) | Java 17, 21, and 25 variants; shared test source |
| [foundation-io](./Foundation/foundation-io/) | Java 17, 21, and 25 variants |
| [foundation-jdbc](./Foundation/foundation-jdbc/) | `app` plus Java 17, 21, and 25 variants; `app` declares the Platform launcher without using the catalog alias, so normalize it during the version update |
| [foundation-kafka](./Foundation/foundation-kafka/) | Producer and consumer variants for Java 17, 21, and 25 |
| [foundation-mongodb](./Foundation/foundation-mongodb/) | Java 17, 21, and 25 variants; opt-in MongoDB integration cases require `MONGODB_INTEGRATION_URI` |
| [foundation-observe](./Foundation/foundation-observe/) | Java 17, 21, and 25 variants; includes in-memory telemetry integration tests |

### Foundation: Maven

All four Maven reactor roots inherit JUnit from
[foundation-maven-template/pom.xml](./Foundation/foundation-maven-template/pom.xml),
which currently sets `junit.version` to 5.12.1 and declares `junit-jupiter`.
Updating this shared parent covers the Java 17, 21, and 25 modules in each
reactor.

| Project root | Version-specific modules |
| --- | --- |
| [foundation-maven-template](./Foundation/foundation-maven-template/) | `java17`, `java21`, `java25` |
| [foundation-oop](./Foundation/foundation-oop/) | `foundation-oop_17`, `foundation-oop_21`, `foundation-oop_25` |
| [foundation-pojo](./Foundation/foundation-pojo/) | `foundations-pojo_17`, `foundations-pojo_21`, `foundations-pojo_25` |
| [foundations](./Foundation/foundations/) | `foundations_17`, `foundations_21`, `foundations_25`; Java 25 preview tests are an additional profile |

The shared Maven template configures Surefire 3.6.0, which exceeds JUnit 6's
minimum Surefire/Failsafe version of 3.0.0. Preserve the Java 25 preview
profile's compiler and forked-test `--enable-preview` flags when updating its
JUnit version.

### Spring Boot

All 15 projects use Spring Boot 4.2.0, Java 25, and Boot-managed test
dependencies. They use Boot's test starters rather than declaring JUnit
versions directly; do not add a separate JUnit BOM or override Boot's managed
version without a specific reason.

- `demoWeb-Amqp10`
- `demoWeb-JPA-Full`
- `demoWeb-Jdbc`
- `demoWeb-Jpa-observe`
- `demoWeb-Jpa`
- `demoWeb-Kafka-Outbox`
- `demoWeb-Kafka-Producer`
- `demoWeb-Kafka-consumer`
- `demoWeb-REST`
- `demoWeb-Resilient-REST`
- `demoWeb-RestTestClient`
- `demoWeb-mongo`
- `securityDemo-BasicAuth`
- `securityDemo-Jwt`
- `securityDemo-Totp`

## Integration-test inventory

The following projects configure Maven Failsafe and contain 30 `*IT` classes.
Run `verify`, not only `test`, to execute them. The observed Boot-managed
Failsafe version is 3.6.1, above JUnit 6's 3.0.0 minimum.

| Project | `*IT` classes | Integration setup |
| --- | ---: | --- |
| `demoWeb-JPA-Full` | 6 | PostgreSQL/Testcontainers |
| `demoWeb-Jpa-observe` | 6 | PostgreSQL/Testcontainers; also H2 and in-memory telemetry coverage |
| `demoWeb-Jdbc` | 5 | PostgreSQL/Testcontainers |
| `demoWeb-Jpa` | 5 | PostgreSQL/Testcontainers |
| `demoWeb-Kafka-Producer` | 5 | PostgreSQL/Testcontainers |
| `demoWeb-mongo` | 2 | MongoDB Testcontainers replica set |
| `demoWeb-Kafka-consumer` | 1 | Kafka Testcontainers; explicitly uses the Testcontainers JUnit Jupiter extension |
| **Total** | **30** | |

The security projects also have integration-style HTTP tests named `Test*`;
Surefire discovers these as ordinary tests. Keep their naming or update
Surefire/Failsafe include patterns deliberately. Testcontainers-backed suites
require Docker.

Foundation has no separate Gradle `integrationTest` source set: integration
cases are part of the normal `test` task. In particular,
`foundation-mongodb` conditionally skips its database integration checks unless
`MONGODB_INTEGRATION_URI` is set. Run that suite with a replica-set MongoDB URI
and confirm there are no unexpected skips. The Java 25 preview test source is
also part of migration validation:

```powershell
# From Java\Foundation\foundations
mvn -pl foundations_25 -Pjava25-preview clean verify
```

## Recommended migration

1. **Record the baseline.** The preceding Foundation/Spring Boot run recorded
   1,139 passing test executions with no skips, including the opt-in MongoDB
   checks. Keep this as the comparison point for test discovery and failures.
2. **Upgrade Foundation Gradle versions centrally.** In each of the seven
   `gradle/libs.versions.toml` files, align Jupiter and Platform to 6.1.3 (or
   use the JUnit BOM at 6.1.3). Update the `foundation-jdbc/app` launcher
   declaration to use its version-catalog alias so it cannot drift.
3. **Upgrade Foundation Maven centrally.** Change the shared
   `junit.version` in `foundation-maven-template/pom.xml` to 6.1.3. Keep
   dependency versions aligned; JUnit 6 assigns one version line to Jupiter,
   Platform, and Vintage artifacts.
4. **Leave Spring Boot dependency versions managed by Boot.** These projects
   already resolve JUnit 6.1.3. Do not duplicate or fight the Boot dependency
   management. Check the resolved tree after any future Spring Boot upgrade.
5. **Keep the test source unchanged unless validation finds a real incompatibility.**
   JUnit Jupiter still uses the `org.junit.jupiter.api` package. Review
   compilation warnings and failures for removed deprecated APIs rather than
   mechanically changing imports.
6. **Run the complete matrix**, including all Maven Failsafe tests, Gradle
   tests, Docker-backed services, the MongoDB opt-in cases, and the Java 25
   preview profile. Compare executed/skipped counts with the baseline and
   regenerate the JaCoCo reports.

Suggested commands, run from each corresponding project root:

```powershell
.\gradlew.bat clean build
mvn clean verify
.\mvnw.cmd clean verify
```

Use the Gradle command for each Foundation Gradle root, Maven for each
Foundation reactor, and the Maven wrapper for each Spring Boot project. For
`foundation-mongodb`, set `MONGODB_INTEGRATION_URI` before running the build.
For Testcontainers projects, make Docker available. On completion, inspect
dependency trees to confirm Foundation no longer resolves JUnit 5 / Platform
1.x artifacts and Spring Boot remains consistently managed at JUnit 6.

## JUnit 6 compatibility notes

- JUnit 6 requires Java 17 or newer. Every configured project target is Java
  17, 21, or 25, so no Java-baseline change is needed.
- JUnit 6.0 removed APIs and modules that had been deprecated for more than
  two years. The source scan found no JUnit 4 imports/runners, `junit-platform-runner`,
  `junit-platform-jfr`, `junit-platform-suite-commons`, or the specifically
  checked removed/deprecated Platform APIs.
- The Vintage engine remains available but is deprecated and intended only as
  a temporary bridge for JUnit 3/4 tests. No such tests were found, so do not
  add Vintage.
- Surefire and Failsafe must be at least 3.0.0. Foundation's configured
  Surefire and the Spring Boot-managed Failsafe satisfy this requirement;
  verify the effective plugin versions during the migration.
- JUnit 6 adopts JSpecify annotations. No project-owned JUnit extensions were
  found, so this is not expected to require source changes; review any new
  nullability warnings during compilation.

## Additional Foundation third-party component review

This section inventories direct dependencies and build tools in `Foundation`.
Version comparisons were checked against Maven Central metadata and the Gradle
release page on 2026-12-17. This is a version-freshness review, not a complete
transitive dependency or CVE scan. No dependency changes have been made.

### Direct component inventory

| Foundation project | Third-party components |
| --- | --- |
| `foundation-collection` | Guava, Apache Commons Collections, Eclipse Collections, JavaTuples, Lombok, JUnit |
| `foundation-gradle-template` | Lombok, JUnit |
| `foundation-io` | Jackson Databind, Java-WebSocket, JUnit |
| `foundation-jdbc` | Guava, H2, PostgreSQL JDBC, SQLite JDBC, HikariCP, SnakeYAML, SLF4J NOP, Lombok, JUnit |
| `foundation-kafka` | Apache Kafka clients, Jackson Databind, Apache Avro, SLF4J Simple, Lombok, JUnit |
| `foundation-mongodb` | MongoDB synchronous driver, `mongo-java-server` test server, Lombok, JUnit |
| `foundation-observe` | OpenTelemetry API, SDK, OTLP exporter, SDK testing, JUnit |
| Maven Foundation reactors | Shared Lombok and JUnit from `foundation-maven-template`; `foundations` additionally uses JavaTuples and Hamcrest |

Build tooling is also third-party: all seven Gradle roots use Gradle 9.2.0
and Foojay toolchain resolver plugin 1.0.0; Gradle JaCoCo is set to 0.8.16.
The Maven parent pins Enforcer 3.6.3, Compiler 3.16.0, Surefire 3.6.0,
Javadoc 3.12.0, Build Helper 3.6.1, Exec 3.5.0, and JaCoCo 0.8.15.

### Upgrade recommendations

| Component | Current Foundation pin(s) | Current stable release checked | Recommendation |
| --- | --- | --- | --- |
| Gradle wrapper | 9.2.0 (all seven Gradle roots) | 9.9.4 | **Upgrade soon.** Gradle marks only the latest minor of the current major as supported for fixes; 9.2.0 is behind the supported line. Test the Foojay resolver and all toolchains after updating. |
| JUnit | Jupiter 5.12.1 / Platform 1.12.1 | 6.1.3 | **Upgrade** as described earlier in this file. |
| JaCoCo Maven plugin | 0.8.15 | 0.8.16 | **Upgrade.** Match the Foundation Gradle JaCoCo version and keep Java 25 report generation working. |
| Maven Enforcer | 3.6.3 | 3.7.0 | Update in the next build-tool maintenance pass. |
| Maven Surefire | 3.6.0 | 3.7.0 | Update in the next build-tool maintenance pass; retain preview JVM flags for Java 25. |
| Maven Build Helper | 3.6.1 | 3.9.0 | Update in the next build-tool maintenance pass and verify shared source registration. |
| Maven Exec | 3.5.0 | 3.8.0 | Update in the next build-tool maintenance pass and verify the example launch tasks. |
| Guava | 33.4.6-jre (`foundation-jdbc`), 33.7.2-jre (`foundation-collection`) | 33.8.0-jre | **Align both projects** on the current release. |
| SLF4J | 1.7.36 (`slf4j-nop` in JDBC), 2.0.13 (`slf4j-simple` in Kafka) | 2.0.20 stable (2.1.0 is still an alpha) | **Plan a coordinated move to 2.0.x** and align the API and provider. JDBC currently resolves HikariCP 6.3.0 and SLF4J API/NOP 1.7.36 together, so do not update only one side of that runtime combination. |
| H2 | 2.3.232 | 2.5.252 | Upgrade after checking SQL, schema, and test-database behavior. |
| PostgreSQL JDBC | 42.7.5 | 42.7.15 | Upgrade to the current patch release and rerun PostgreSQL/Testcontainers tests. |
| SQLite JDBC | 3.49.1.0 | 3.55.0.0 | Upgrade and rerun the SQLite repository examples. |
| HikariCP | 6.3.0 | 7.1.0 | **Evaluate separately:** this is a major version change. Check Java baseline and pool behavior before adopting it. |
| SnakeYAML | 2.4 | 2.7 | Upgrade and rerun YAML/configuration examples. |
| Jackson Databind | 2.22.3 | 2.23.1 | Upgrade the version used by both IO and Kafka examples; verify serialization compatibility. |
| Apache Kafka clients | 4.3.1 | 4.4.0 | Upgrade and run producer/consumer integration checks against the supported broker. |
| Apache Avro | 1.12.0 | 1.12.2 | Apply the patch update and rerun codec/serialization tests. |
| MongoDB sync driver | 5.5.1 | 5.17.0 | Upgrade after reviewing driver release notes; rerun the replica-set integration checks on Java 17, 21, and 25. |
| OpenTelemetry | 1.45.0 (BOM) | 1.69.1 | **Strongly recommend a planned BOM upgrade.** This spans many releases; keep API, SDK, OTLP exporter, and test artifacts aligned, then verify exported traces, metrics, and logs. |
| Lombok | 1.18.42 | 1.18.48 | Upgrade the shared Gradle and Maven version pins, then compile all Java-version variants. |

The following checked components are already at the latest stable versions
reported by Maven Central metadata: Commons Collections 4.6.0, Eclipse
Collections 13.0.0, Java-WebSocket 1.6.0, the `io.arxila.javatuples` 2.0.1
artifact used by `foundation-collection`, `mongo-java-server` 1.47.0, and
Hamcrest 3.0. No version bump is indicated for these at this time. The Maven
Javadoc plugin is also at its current 3.12.0 release. Do not select the
Maven Compiler Plugin 4.0 beta solely because its version number is higher
than the stable 3.x plugin.

### Items needing a deliberate decision

- **JavaTuples differs across examples.** `foundation-collection` uses
  `io.arxila.javatuples:javatuples:2.0.1`; the Maven `foundations` reactor uses
  `org.javatuples:javatuples:1.2`, the last release of that original
  coordinate. Treat the newer artifact as a different project/fork, not a
  drop-in version bump. Decide whether the examples should intentionally
  demonstrate different lines or converge after checking package/API
  compatibility and license/provenance.
- **HikariCP and SLF4J should be reviewed together.** The current JDBC runtime
  resolves SLF4J API 1.7.36 through HikariCP 6.3.0 and uses the matching
  `slf4j-nop` 1.7.36 provider. Kafka separately uses SLF4J 2.0.13. Moving JDBC
  to SLF4J 2.x is reasonable, but validate the selected HikariCP line and
  ensure there is exactly one compatible provider.
- **No upgrade is automatically required just because a newer release exists.**
  HikariCP 7.x and the large OpenTelemetry jump warrant release-note review;
  database driver and serialization changes need the integration checks above.
  Run a transitive vulnerability scan before declaring the dependency set
  security-clean; this review only compared direct pins with current releases.

