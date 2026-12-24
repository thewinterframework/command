plugins {
    id("winter.command-conventions")
}

// Type-safe `libs` accessors are not generated inside precompiled script plugins.
val libs = versionCatalogs.named("libs")

dependencies {
    compileOnly(libs.findLibrary("auto-service-annotations").get())
    annotationProcessor(libs.findLibrary("auto-service").get())
}

// Both platforms run the same processor tests against their own classpath.
sourceSets.test {
    java.srcDir(rootProject.file("test-support/src/main/java"))
}

tasks.withType<Test>().configureEach {
    systemProperty("command.test.platform", project.name.removePrefix("command-"))
    systemProperty(
        "command.test.classpath",
        sourceSets.test
            .get()
            .runtimeClasspath.asPath,
    )
    systemProperty(
        "command.test.processorpath",
        sourceSets.main
            .get()
            .runtimeClasspath.asPath,
    )
}
