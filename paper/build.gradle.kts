plugins {
    id("winter.command-platform-conventions")
}

dependencies {
    api(project(":command-core"))
    api(libs.cloud.paper)
    compileOnlyApi(libs.winter.paper)

    testImplementation(libs.winter.paper)
    testImplementation(libs.paper)
}

java {
    toolchain {
        // Paper 26 requires a newer Java than the other modules.
        languageVersion =
            JavaLanguageVersion.of(
                libs.versions.java.paper
                    .get(),
            )
    }
}
