plugins {
    id("winter.command-conventions")
}

dependencies {
    api(libs.winter.core)
    api(libs.cloud.core)
    api(libs.cloud.annotations)

    // The tests run a real plugin with generated component indexes.
    testAnnotationProcessor(libs.winter.core)
}
