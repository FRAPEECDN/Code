# Java 25 Foundation Examples

This module is a tested quick reference to core Java programming, compiled with the Java 25 release. It shares the core topic coverage of the Java 17 and 21 editions and adds stable Java 25 examples plus an opt-in area for preview features.

For the shared lesson-to-source map and cross-version comparison, see the
parent [Foundations README](../README.MD).

## Examples

- Primitive values, wrapper types, boxing, conversions, overflow, and operators
- Conditionals, classic and expression-style switches, loops, recursion, methods, overloads, and varargs
- Type-pattern switches, including handling `null`
- Arrays: linear and binary search, quicksort, merging, and equivalent `Arrays` and stream operations
- `Comparable`, `Comparator`, functional interfaces, lambdas, and custom callbacks
- Strings, text processing, and simple alphabetic/alphanumeric encodings
- `java.time` dates and durations; NIO paths, text/binary files, and resource cleanup
- Null handling, exceptions, and annotations
- Platform/virtual threads, executors, futures, `CompletableFuture`, scoped values, latches, atomics, locks, and semaphores
- Compact source files and instance `main` methods, with a conventional-source comparison

## Compact Source and Instance `main`

Java 25 can launch a compact source file without a declared class or static
`main(String[] args)` method. The example is in
[src/compact-source/CompactSourceHello.java](src/compact-source/CompactSourceHello.java).
The [conventional comparison](src/compact-source/ConventionalSourceHello.java)
shows the equivalent ordinary class and static entry point.

Run both from the module directory:

```powershell
java src/compact-source/CompactSourceHello.java
java src/compact-source/ConventionalSourceHello.java
```

The compact example demonstrates:

- an implicit class for a small standalone program;
- an instance `void main()` entry point;
- Java `System.out` output without class-wrapper ceremony;
- the intended lower-ceremony launch model for scripting and small lessons.

Compact source is a launch format, not a replacement for the normal project
structure. It is Java 25-only here and should not be mixed into the shared or
Java 17/21 Maven source trees.

## Java 25 Preview Examples

The `java25-preview` Maven profile adds examples for structured concurrency and primitive type patterns. These are preview features in Java 25 and are kept outside the standard source set.

From the repository root, run the complete Java 25 suite with preview enabled:

```powershell
mvn -pl foundations_25 -Pjava25-preview verify
```

Use JDK 25 for this profile. It adds `src/preview/java` and
`src/preview-test/java` only for this build, and enables preview compilation
and test execution. Outputs and the JaCoCo report are isolated under
`target/java25-preview` (HTML: `target/java25-preview/site/jacoco/index.html`).
A normal `mvn verify` does not compile or run the preview examples.

## Standard Build and Test

```powershell
mvn -pl foundations_25 test
```

The standard edition's menu is `com.frapee.App`; run it after compiling with:

```powershell
mvn -pl foundations_25 test
java -cp foundations_25/target/classes com.frapee.App
```

Use the menu to explore the stable language/library examples. The compact
source files above are separate launch examples, and the preview profile is
also separate; neither is silently enabled by the ordinary menu or build.
