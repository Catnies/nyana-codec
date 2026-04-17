dependencies {
    implementation(project(":codec"))
    compileOnly("io.netty:netty-all:4.2.5.Final")

    testImplementation(project(":codec"))
    testImplementation("io.netty:netty-all:4.2.5.Final")
}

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
            artifactId = "nayana-codec-network"
            version = version
            from(components["java"])
            pom {
                name = "Nyana Codec NetWork"
                url = "https://github.com/Catnies/nyana-serialization"
            }
        }
    }
}