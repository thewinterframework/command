plugins {
    `java-library`
    `maven-publish`
    id("io.deepmedia.tools.deployer")
}

deployer {
    // Credentials come from the user's Gradle home or the environment.
    signing {
        key.set(secret("winterSigningKey"))
        password.set(secret("winterSigningPassphrase"))
    }

    content {
        component {
            fromJava()
        }
    }

    projectInfo {
        description.set("Winter command integration for Cloud on Paper and Velocity.")
        url.set("https://github.com/thewinterframework/command")
        license(MIT)

        groupId.set(project.group.toString())
        artifactId.set(project.name)
        scm.fromGithub("thewinterframework", "command")
        developer("Diego Cardenas", "diego.cardenas.v06@gmail.com")
    }

    centralPortalSpec {
        signing.key.set(secret("winterSigningKey"))
        signing.password.set(secret("winterSigningPassphrase"))
        auth.user.set(secret("winterRepositoryUsername"))
        auth.password.set(secret("winterRepositoryPassword"))
    }
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
        }
    }
}
