# Foundation Gradle Template

A reusable Gradle multi-project starter. It builds the same shared Java code with Java 17, 21, and 25, and supports version-specific code in each module.

## What the example shows

The starter's `App` creates a `Greeting` and prints its message. This tiny
example is intentionally simple: it shows where application code belongs and
lets you verify that all three toolchain modules can build and run the same
shared class. It is a template to copy and extend, not a feature-rich demo.

## Structure

```text
shared/src/main/java/       Common application code
shared/src/test/java/       Tests run by all three modules
java17/src/main/java/       Java 17-only code, when needed
java21/src/main/java/       Java 21-only code, when needed
java25/src/main/java/       Java 25-only code, when needed
```

Each Java-version module adds `shared/src/main/java` and
`shared/src/test/java` to its source sets, so the shared application and test
are compiled separately against each module's Java toolchain. Put code needed
by all versions in `shared`; put APIs or language syntax that only exists in
one release under that version's own `src/main/java`. Lombok is configured
for main and test sources, and the shared test uses JUnit 5.

The division is about source compatibility, not three different copies of the
same project: a shared source must compile with the oldest supported release.
The Java 17 module therefore cannot directly use Java 21 or Java 25 APIs.

## Run

```powershell
.\gradlew.bat build
.\gradlew.bat :java17:run
.\gradlew.bat :java21:run
.\gradlew.bat :java25:run
```

Each module selects its JDK through a Gradle toolchain. The Foojay resolver can provision a missing JDK when network access is available.

Run the same example on each release and compare the output:

```powershell
.\gradlew.bat :java17:run
.\gradlew.bat :java21:run
.\gradlew.bat :java25:run
```

Add a shared behavior in `shared/src/main/java` and cover it in
`shared/src/test/java`; use a version-specific source folder only when the
lesson depends on a newer JDK feature. `build` aggregates the subprojects, so
it checks shared code against all configured toolchains.