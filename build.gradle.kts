// Coordinates and formatting only: the modules apply the other conventions in build-logic.
plugins {
    id("winter.format-conventions")
}

// Both platforms compile these tests, but no module owns the folder.
spotless {
    java {
        target("test-support/src/*/java/**/*.java")
    }
}
