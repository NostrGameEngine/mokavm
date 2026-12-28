# MokaVM

MokaVM is the Java bytecode compiler used by [Nostr Game Engine](https://ngengine.org) and [jMonkeyEngine](https://jmonkeyengine.org)
to compile games to WebAssembly GC. 
It is a fork of [TeaVM](https://teavm.org/).

[![Build](https://github.com/NostrGameEngine/mokavm/actions/workflows/ci.yml/badge.svg)](https://github.com/NostrGameEngine/mokavm/actions/workflows/ci.yml)
[![Maven Central](https://img.shields.io/maven-central/v/org.ngengine/mokavm-gradle-plugin)](https://central.sonatype.com/artifact/org.ngengine/mokavm-gradle-plugin)

The [Java Class Library coverage report](https://ngengine.org/mokavm/) compares MokaVM on
`master` with the exported `java.*` packages of JDK 25. Search for a class to see which
public and protected signatures are present. The report updates on each push to `master`.

## Using MokaVM

Use the `org.ngengine.mokavm` Gradle application plugin (or `org.ngengine.mokavm.library`
for a library). For example:

```kotlin
plugins {
    id("org.ngengine.mokavm") version "0.18.0"
}
```

In `settings.gradle.kts`, add `mavenCentral()` to `pluginManagement.repositories` and
to the repositories used for project dependencies. For snapshots, add
`maven("https://central.sonatype.com/repository/maven-snapshots/")` to both repository lists.

Published Maven libraries use the `org.ngengine:mokavm-*` coordinates, for example
`org.ngengine:mokavm-core` and `org.ngengine:mokavm-classlib`. Updates from the
fork's earlier snapshots require changing the artifact prefix and Gradle plugin IDs.
Java packages such as `org.teavm.*` and the Gradle `teavm { ... }` DSL are unchanged.

To build and install locally, run `./gradlew publishToMavenLocal`. The [samples](samples/README.md)
are a separate build. See the [TeaVM documentation](https://teavm.org/docs/intro/getting-started.html)
for compiler options and APIs.

## License and credits

MokaVM is maintained by Nostr Game Engine. It is based on TeaVM, developed by
Alexey Andreev and the [TeaVM contributors](https://github.com/konsoletyper/teavm/graphs/contributors).
The fork and its modifications are distributed under the Apache License, Version 2.0.
See [LICENSE](LICENSE), [NOTICE](NOTICE), and the [original TeaVM license](https://github.com/konsoletyper/teavm/blob/master/LICENSE).
