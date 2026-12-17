# Java Foundation Examples

This repository contains three independent, tested editions of a Java foundations reference project. Each edition uses the same topic areas while targeting a different Java release, so examples can be compared across Java 17, 21, and 25.

## Modules

| Module | Java release | Version-specific examples |
| --- | --- | --- |
| [`foundations_17`](foundations_17/README.MD) | 17 | Core language and library examples; concurrency uses platform threads and Java 17 executor APIs. |
| [`foundations_21`](foundations_21/README.MD) | 21 | Adds virtual threads and virtual-thread-per-task executors to the concurrency examples. |
| [`foundations_25`](foundations_25/README.MD) | 25 | Adds scoped values and a type-pattern switch, with structured concurrency and primitive type patterns available as opt-in preview examples. |

## Foundation Topics

Across the modules, examples cover:

- Primitive and wrapper types, boxing, conversions, operators, and null handling
- Branching, switch statements/expressions, loops, recursion, methods, overloads, and varargs
- Arrays, searching, sorting, merging, and standard array/stream utilities
- Comparisons, functional interfaces, lambdas, and callback patterns
- Strings and simple text encodings
- Dates and durations with `java.time`
- File paths, text and binary I/O, and resource management
- Exceptions, annotations, and concurrency

## Find an example

Each edition has an `App` menu that runs a single lesson or runs the stable
examples in sequence. The shared lesson classes keep the same names in
`foundations_17`, `foundations_21`, and `foundations_25`, which makes the
release-to-release comparison direct.

| Lesson | Example source | What to look for |
| --- | --- | --- |
| Values and expressions | [FoundationPrimitives](foundations_17/src/main/java/com/frapee/FoundationPrimitives.java), [FoundationBoxing](foundations_17/src/main/java/com/frapee/FoundationBoxing.java), [FoundationOperators](foundations_17/src/main/java/com/frapee/FoundationOperators.java) | Primitive values, wrapper conversion, arithmetic, comparison, and bitwise operators. |
| Control flow and methods | [FoundationBasics](foundations_17/src/main/java/com/frapee/FoundationBasics.java), [FoundationMethods](foundations_17/src/main/java/com/frapee/FoundationMethods.java) | Branching, switch expressions, loops/recursion, overloads, and varargs. |
| Arrays and ordering | [FoundationArray](foundations_17/src/main/java/com/frapee/FoundationArray.java), [FoundationComparison](foundations_17/src/main/java/com/frapee/FoundationComparison.java) | Array operations and algorithms, plus the difference between natural ordering and an explicit comparator. |
| Callbacks and functions | [FoundationCallback](foundations_17/src/main/java/com/frapee/FoundationCallback.java), [FoundationFunctional](foundations_17/src/main/java/com/frapee/FoundationFunctional.java), [FoundationLambda](foundations_17/src/main/java/com/frapee/FoundationLambda.java) | Interfaces as callback contracts, standard functional interfaces, and lambdas as implementations passed to methods. |
| Text, dates, and files | [FoundationStrings](foundations_17/src/main/java/com/frapee/FoundationStrings.java), [FoundationEncodingStrings](foundations_17/src/main/java/com/frapee/FoundationEncodingStrings.java), [FoundationDates](foundations_17/src/main/java/com/frapee/FoundationDates.java), [FoundationFiles](foundations_17/src/main/java/com/frapee/FoundationFiles.java) | String operations, simple encodings, `java.time`, and closing file resources safely. The encoding examples are not cryptography. |
| Errors and nulls | [FoundationExceptions](foundations_17/src/main/java/com/frapee/FoundationExceptions.java), [FoundationNull](foundations_17/src/main/java/com/frapee/FoundationNull.java), [FoundationAnnotations](foundations_17/src/main/java/com/frapee/FoundationAnnotations.java) | Explicit failure handling, null-safe choices, and annotation metadata/compiler behavior. |
| Concurrency | [FoundationAsync](foundations_17/src/main/java/com/frapee/FoundationAsync.java) | Platform-thread and executor tasks, futures, synchronization primitives, and—by comparing module versions—Java 21 virtual threads. |
| Java 25 type patterns | [FoundationPatternMatching](foundations_25/src/main/java/com/frapee/FoundationPatternMatching.java) | A switch that handles `null` and extracts values by their runtime type. |
| Java 25 low-ceremony launch | [Compact source examples](foundations_25/src/compact-source/CompactSourceHello.java) | Compact source files and instance `main` methods beside an equivalent conventional class. |

Start at `App.main` in the edition you are using. It prints the numbered menu
and dispatches each selection to the corresponding lesson class; option 19
runs the Java 17/21 edition's stable examples. The Java 25 preview examples
are separate and require the opt-in Maven profile documented below.

The Java 25 edition also includes stable type-pattern and scoped-value examples. Preview features are separated from the standard build so they do not affect the ordinary reactor test run.

## Requirements

- Apache Maven 3.6.3 or newer
- JDK 25 or newer to build the full reactor
- JDK 25 specifically to compile and run the Java 25 preview examples

Individual modules require a JDK at least as new as their configured release. The Maven compiler uses each module's `--release` setting.

## Build and Test

Run compile and tests for all three modules from this directory:

```powershell
mvn test
```

To build and test one edition:

```powershell
mvn -pl foundations_17 test
mvn -pl foundations_21 test
mvn -pl foundations_25 test
```

To run Java 25 preview examples, use the command documented in the [Java 25 module README](foundations_25/README.MD). The root `pom.xml` is the Maven parent and reactor aggregator for the three modules.