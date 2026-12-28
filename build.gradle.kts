import com.vanniktech.maven.publish.JavaLibrary
import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.SourcesJar

plugins {
    id("java-library")
    id("jacoco")
    id("com.vanniktech.maven.publish") version "0.37.0"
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
    maven("https://repo.momirealms.net/releases/") {
        content { includeGroup("net.momirealms") }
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
    compileOnly("net.momirealms:craft-engine-bukkit:26.12.1") { isTransitive = false }
    compileOnly("net.momirealms:craft-engine-core:26.12.1") { isTransitive = false }

    testImplementation("org.spigotmc:spigot-api:1.21-R0.1-SNAPSHOT")
    testImplementation("org.junit.jupiter:junit-jupiter:6.1.0")
    // Gradle 9 no longer provides the JUnit Platform launcher, it has to be declared
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:6.1.0")
}

// Maven Central (Central Portal). The credentials and the signing key come from Gradle properties, in the CI from the
// environment: ORG_GRADLE_PROJECT_mavenCentralUsername, ORG_GRADLE_PROJECT_mavenCentralPassword,
// ORG_GRADLE_PROJECT_signingInMemoryKey, ORG_GRADLE_PROJECT_signingInMemoryKeyPassword.
mavenPublishing {
    configure(JavaLibrary(javadocJar = JavadocJar.Javadoc(), sourcesJar = SourcesJar.Sources()))
    coordinates(project.group.toString(), "core", project.version.toString())
    publishToMavenCentral()
    // Signed when a key is given: always in the release workflow, never needed for a local build
    if (providers.gradleProperty("signingInMemoryKey").isPresent) {
        signAllPublications()
    }

    pom {
        name.set("RecipesAPI")
        description.set("Custom recipes for Spigot and Paper plugins, in code or in YAML, with custom items as ingredients")
        inceptionYear.set("2024")
        url.set("https://github.com/Traqueur-dev/RecipesAPI")
        licenses {
            license {
                name.set("MIT License")
                url.set("https://opensource.org/licenses/MIT")
                distribution.set("repo")
            }
        }
        developers {
            developer {
                id.set("traqueur")
                name.set("Traqueur")
                url.set("https://github.com/Traqueur-dev")
            }
        }
        scm {
            connection.set("scm:git:git://github.com/Traqueur-dev/RecipesAPI.git")
            developerConnection.set("scm:git:ssh://git@github.com/Traqueur-dev/RecipesAPI.git")
            url.set("https://github.com/Traqueur-dev/RecipesAPI")
        }
        issueManagement {
            system.set("GitHub")
            url.set("https://github.com/Traqueur-dev/RecipesAPI/issues")
        }
    }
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
