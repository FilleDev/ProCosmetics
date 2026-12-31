plugins {
    id("java-library")
    id("signing")
    id("com.vanniktech.maven.publish") version "0.37.0"
}

group = "se.filledev"
version = "2.0.2"

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

repositories {
    mavenCentral()
}

dependencies {
    // Spigot API
    compileOnly("org.spigotmc:spigot-api:26.4.1-R0.1-SNAPSHOT")

    compileOnlyApi("net.kyori:adventure-api:4.26.1")
    compileOnlyApi("net.kyori:adventure-text-minimessage:4.26.1")
    compileOnlyApi("it.unimi.dsi:fastutil:8.5.19")

    // Annotations
    compileOnlyApi("org.jetbrains:annotations:26.1.0")

    // NoteBlockAPI
    compileOnly("com.github.FilleDev:NoteBlockAPI:1.7.0")
}

publishing {
    repositories {
        maven {
            name = "reposilite"
            url = uri("https://repo.filledev.se/releases")

            credentials {
                username = providers.gradleProperty("reposiliteUsername").orNull
                password = providers.gradleProperty("reposiliteToken").orNull
            }
        }
    }
}

mavenPublishing {
    //publishToMavenCentral()

    signAllPublications()

    coordinates(
        groupId = "se.filledev",
        artifactId = "procosmetics-api",
        version = version.toString()
    )

    pom {
        name.set("ProCosmetics API")
        description.set("Public API for the ProCosmetics Minecraft plugin.")
        url.set("https://github.com/FilleDev/ProCosmetics")

        licenses {
            license {
                name.set("GNU General Public License v3.0")
                url.set("https://www.gnu.org/licenses/gpl-3.0.en.html")
            }
        }

        developers {
            developer {
                id.set("filledev")
                name.set("FilleDev")
            }
        }

        scm {
            url.set("https://github.com/FilleDev/ProCosmetics")
            connection.set("scm:git:https://github.com/FilleDev/ProCosmetics.git")
            developerConnection.set("scm:git:ssh://git@github.com:FilleDev/ProCosmetics.git")
        }
    }
}

signing {
    useGpgCmd()
}
