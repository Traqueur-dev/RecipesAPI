plugins {
    id("java-library")
    id("jacoco")
}

allprojects {
    group = "dev.traqueur.recipes"
    version = rootProject.property("version") as String

    apply(plugin = "java-library")

    repositories {
        mavenCentral()
        maven("https://hub.spigotmc.org/nexus/content/repositories/snapshots/") {
            content { includeGroup("org.spigotmc") }
        }
    }

    java {
        toolchain.languageVersion.set(JavaLanguageVersion.of(21))
    }

    tasks.withType<JavaCompile>().configureEach {
        options.release.set(21)
        options.encoding = "UTF-8"
    }

    tasks.withType<Javadoc>().configureEach {
        options.encoding = "UTF-8"
    }
}

repositories {
    maven("https://repo.nexomc.com/releases") {
        content { includeGroup("com.nexomc") }
    }
    maven("https://repo.oraxen.com/releases") {
        content { includeGroup("io.th0rgal") }
    }
}

dependencies {
    // The oldest supported version: nothing newer can be called by mistake
    compileOnly("org.spigotmc:spigot-api:1.21-R0.1-SNAPSHOT")

    compileOnly("org.jetbrains:annotations:26.0.2")

    // Optional plugins: only their API classes are needed, never at runtime
    compileOnly("com.nexomc:nexo:1.31.0") { isTransitive = false }
    compileOnly("io.th0rgal:oraxen:1.191.0") { isTransitive = false }
    compileOnly("beer.devs:itemsadder-api:4.0.17") { isTransitive = false }

    testImplementation("org.spigotmc:spigot-api:1.21-R0.1-SNAPSHOT")
    testImplementation("org.junit.jupiter:junit-jupiter:6.1.0")
    // Gradle 9 no longer provides the JUnit Platform launcher, it has to be declared
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:6.1.0")
}

java {
    withSourcesJar()
    withJavadocJar()
}

tasks.javadoc {
    // Not for the plugins that use the library
    exclude("fr/traqueur/recipes/internal/**")
    (options as StandardJavadocDocletOptions).addBooleanOption("Xdoclint:all", true)
    (options as StandardJavadocDocletOptions).addBooleanOption("Werror", true)
}

tasks.jar {
    manifest {
        attributes["Implementation-Version"] = project.version.toString()
    }
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        events("skipped", "failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
    finalizedBy(tasks.jacocoTestReport)
}

tasks.jacocoTestReport {
    reports {
        xml.required.set(true)
        html.required.set(true)
    }
}
