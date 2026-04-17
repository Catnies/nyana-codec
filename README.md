### Gradle

如果需要使用此库，请使用以下依赖配置。

```kotlin
repositories {
    maven("https://repo.catnies.top/releases/")
}
```
```kotlin
dependencies {
    implementation("net.nyana:nyana-codec:1.0.0")  // Codec Module
    implementation("net.nyana:nyana-codec-network:0.15")  // for Netty 4.2.5.Final
}
```