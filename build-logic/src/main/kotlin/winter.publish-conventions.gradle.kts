import com.vanniktech.maven.publish.JavaLibrary
import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.SourcesJar

plugins {
    `java-library`
    id("com.vanniktech.maven.publish")
}

mavenPublishing {
    // The Java conventions already add the Javadoc and sources JARs to the component.
    configure(JavaLibrary(javadocJar = JavadocJar.None(), sourcesJar = SourcesJar.Sources()))

    // Uploads and validates only: a release cannot be changed, so a person publishes it in the Central Portal.
    publishToMavenCentral(automaticRelease = false)
    // Credentials come from the user's Gradle home or the environment.
    signAllPublications()

    coordinates(project.group.toString(), project.name, project.version.toString())

    pom {
        name.set(project.name)
        description.set("Winter command integration for Cloud on Paper and Velocity.")
        url.set("https://github.com/thewinterframework/command")
        licenses {
            license {
                name.set("MIT")
                url.set("https://opensource.org/licenses/MIT")
            }
        }
        developers {
            developer {
                name.set("Diego Cardenas")
                email.set("diego.cardenas.v06@gmail.com")
            }
        }
        scm {
            url.set("https://github.com/thewinterframework/command")
            connection.set("scm:git:git://github.com/thewinterframework/command.git")
            developerConnection.set("scm:git:ssh://git@github.com/thewinterframework/command.git")
        }
    }
}
