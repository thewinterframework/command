plugins {
    id("winter.java-conventions")
    id("winter.publish-conventions")
}

// Type-safe `libs` accessors are not generated inside precompiled script plugins.
val libs = versionCatalogs.named("libs")

dependencies {
    testImplementation(libs.findLibrary("mockito-core").get())
    testImplementation(libs.findLibrary("adventure").get())
    testImplementation(libs.findLibrary("slf4j-api").get())
}
