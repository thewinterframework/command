plugins {
    id("winter.command-platform-conventions")
}

dependencies {
    api(project(":command-core"))
    api(libs.cloud.velocity)
    compileOnlyApi(libs.winter.velocity)
    compileOnly(libs.velocity)

    testImplementation(libs.velocity)
    testImplementation(libs.winter.velocity)
}
