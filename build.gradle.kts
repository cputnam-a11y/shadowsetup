import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("net.fabricmc.fabric-loom")
    `maven-publish`
    id("org.jetbrains.kotlin.jvm") version "2.4.10"
    id("com.gradleup.shadow") version "9.6.1"
}

version = providers.gradleProperty("mod_version").get()
group = providers.gradleProperty("maven_group").get()

repositories {
}

// register an "include mode" shadow configuration we can use to configure dependencies we want to shadow
val shadow2 = configurations.register("shadow2")
// tell shadow to include non-shaded things in our transitive dependencies
configurations.shadow {
    extendsFrom(configurations.implementation)
}
// add shaded things to the local runtime classpath
configurations.localRuntime {
    extendsFrom(shadow2)
}
// add shaded things to the local compile classpath
configurations.compileOnly {
    extendsFrom(shadow2)
}
// only shadow things in our "include mode" shadow configuration
tasks.shadowJar {
    configurations = shadow2.map(::listOf)
}

// add included mod jars to the shadow jar
loom.nestJars(tasks.shadowJar.apply {
    configure { dependsOn(tasks.processIncludeJars) }
}, objects.fileTree().from(tasks.processIncludeJars.flatMap { it.outputDirectory }))

dependencies {
    minecraft("com.mojang:minecraft:${providers.gradleProperty("minecraft_version").get()}")

    implementation("net.fabricmc:fabric-loader:${providers.gradleProperty("loader_version").get()}")

    implementation("net.fabricmc.fabric-api:fabric-api:${providers.gradleProperty("fabric_api_version").get()}")

    // shade a test dependency, it should be relocated into your jar
    shadow2("org.apache.commons:commons-statistics-distribution:1.3")
    // include a test dependency, it should be jar in jared in your jar, at /META-INF/jars
    include(implementation("net.fabricmc:fabric-language-kotlin:${providers.gradleProperty("fabric_kotlin_version").get()}")!!)

}

tasks.processResources {
    val version = version
    inputs.property("version", version)

    filesMatching("fabric.mod.json") {
        expand("version" to version)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 25
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_25
    }
}

java {
    // Loom will automatically attach sourcesJar to a RemapSourcesJar task and to the "build" task
    // if it is present.
    // If you remove this line, sources will not be generated.
    withSourcesJar()

    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

tasks.jar {
    val projectName = project.name
    inputs.property("projectName", projectName)

    from("LICENSE") {
        rename { "${it}_$projectName" }
    }
}

// configure the maven publication
publishing {
    publications {
        register<MavenPublication>("mavenJava") {
            from(components["java"])
        }
    }

    // See https://docs.gradle.org/current/userguide/publishing_maven.html for information on how to set up publishing.
    repositories {

    }
}
