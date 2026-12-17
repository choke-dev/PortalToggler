// Platform-independent logic shared by the Paper and Fabric builds. Compiled for Java 17 and
// against the Adventure version Paper 1.18.2 ships, so the Paper jar keeps running there.
plugins {
    `java-library`
}

val adventureVersion = property("adventure_compile_version") as String

dependencies {
    compileOnly("net.kyori:adventure-api:$adventureVersion")
    compileOnly("net.kyori:adventure-text-minimessage:$adventureVersion")
    compileOnly("net.kyori:adventure-text-serializer-plain:$adventureVersion")
    compileOnly("org.jetbrains:annotations:24.1.0")
}

tasks.compileJava {
    options.release.set(17)
}
