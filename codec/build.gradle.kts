publishing {
    repositories {
        maven {
            name = "Catnies"
            url = uri("https://repo.catnies.top/releases")
            credentials(PasswordCredentials::class)
            authentication { create<BasicAuthentication>("basic") }
        }
    }

    publications {
        create<MavenPublication>("maven") {
            groupId = "net.nyana"
            artifactId = "nayana-codec"
            version = version
            from(components["java"])
            pom {
                name = "Nyana Codec"
                url = "https://github.com/Catnies/nyana-serialization"
            }
        }
    }
}