/*
 *  Copyright 2023 Alexey Andreev.
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *       http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */

pluginManagement {
    repositories {
        gradlePluginPortal()
    }
    includeBuild("build-logic")
}
plugins {
    id("dependency-relocation")
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "teavm"

include("core")
include("interop:core")
include("extension:apis", "extension:spi", "extension:spi-util", "extension:processor", "extension:bridge")
include("metaprogramming:api", "metaprogramming:impl")
include("jso:core", "jso:apis", "jso:impl")
include("platform")
include("classlib")
include("tools:core")
include("tools:browser-runner")
include("tools:deobfuscator-js")
include("tools:deobfuscator-wasm-gc")
include("tools:junit")
include("tools:perf")
include("tools:benchmark-report")
include("tools:devserver:core")
include("tools:devserver:runner")
include("tools:devserver:client")
include("tools:c-incremental")
include("tools:chrome-rdp")
include("tools:cli")
include("tools:gradle")
include("tools:ide-deps")
include("tools:idea")
include("tools:maven:plugin")
include("tools:maven:webapp")
include("tools:maven:webapp-wasm-gc")
include("tools:classlib-comparison-gen")
include("tools:wasm-disassembly")
include("tools:internal-tools")
include("tests")
include("benchmarks")
include("compiler-benchmarks")
include("extras-slf4j")
include("bootstrap-compiler:core")
include("bootstrap-compiler:junit-compiler")
include("bootstrap-compiler:junit")

val teavmVersion = providers.gradleProperty("teavm.project.version").get()
val releaseCandidate = providers.gradleProperty("releaseCandidate").map { it.toBoolean() }.getOrElse(false)
val development = teavmVersion.endsWith("-SNAPSHOT", ignoreCase = true)
if (releaseCandidate) {
    require(teavmVersion.matches(Regex("""[0-9][0-9A-Za-z]*(?:[.-][0-9A-Za-z]+)*""")) &&
            !Regex("""(?i)-(SNAPSHOT|RC)(?:$|[-.])""").containsMatchIn(teavmVersion)) {
        "Set -Pteavm.project.version to the final artifact version for an RC build"
    }
}

gradle.allprojects {
    repositories {
        if (development) {
            maven("https://central.sonatype.com/repository/maven-snapshots/") {
                mavenContent { snapshotsOnly() }
            }
            maven("https://maven.ngengine.org/snapshots/") {
                content { includeGroupByRegex("""org\.ngengine(\..*)?""") }
                mavenContent { snapshotsOnly() }
            }
        }
        if (development || releaseCandidate) {
            maven("https://maven.ngengine.org/staging/") {
                content { includeGroupByRegex("""org\.ngengine(\..*)?""") }
                mavenContent { releasesOnly() }
            }
        }
        mavenCentral()
    }
    version = teavmVersion
}

gradle.allprojects {
    apply(plugin = "javaVersion")

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
    }
    tasks.withType<Javadoc>().configureEach {
        options.encoding = "UTF-8"
    }
    tasks.withType<JavaExec>().configureEach {
        if (name.endsWith("main()")) {
            notCompatibleWithConfigurationCache("JavaExec created by IntelliJ")
        }
    }
}

gradle.afterProject {
    val java = extensions.findByType<JavaPluginExtension>()
    if (java != null) {
        apply<CheckstylePlugin>()
        extensions.configure<CheckstyleExtension> {
            toolVersion = extensions.getByType<VersionCatalogsExtension>().named("libs")
                    .findVersion("checkstyle").get().requiredVersion
        }
    }

    extensions.findByType<PublishingExtension>()?.apply {
        publications.all {
            if (this is MavenPublication) {
                pom { setupPom(this@afterProject) }
            }
        }
    }
}

fun MavenPom.setupPom(project: Project) {
    name = project.description?.let { "MokaVM: $it" } ?: "MokaVM"
    description = project.description ?: "Nostr Game Engine's fork of the TeaVM Java bytecode compiler"
    licenses {
        license {
            name = "The Apache Software License, Version 2.0"
            url = "http://www.apache.org/licenses/LICENSE-2.0.txt"
            distribution = "repo"
            comments = "Applies to upstream TeaVM and MokaVM modifications; see LICENSE and NOTICE."
        }
    }
    organization {
        name = "Nostr Game Engine"
        url = "https://github.com/NostrGameEngine"
    }
    developers {
        developer {
            id = "konsoletyper"
            name = "Alexey Andreev"
            email = "konsoletyper@gmail.com"
            timezone = "Europe/Berlin"
        }
        developer {
            id = "rblb"
            name = "Riccardo Balbo"
            email = "os@rblb.it"
            timezone = "Europe/Rome"
        }
    }
    scm {
        url = "https://github.com/NostrGameEngine/mokavm"
        connection = "scm:git:git@github.com:NostrGameEngine/mokavm.git"
    }
    url = "https://github.com/NostrGameEngine/mokavm"
}

dependencyRelocation {
    for (asmLib in listOf("asm", "asm-tree", "asm-analysis", "asm-commons", "asm-util")) {
        library("libs", asmLib) {
            relocate("org.objectweb.asm", "org.teavm.asm")
        }
    }
    library("libs", "rhino") {
        relocate("org.mozilla", "org.teavm.rhino")
    }
    library("libs", "hppc") {
        relocate("com.carrotsearch.hppc", "org.teavm.hppc")
    }

    skip(":tools:gradle")
}
