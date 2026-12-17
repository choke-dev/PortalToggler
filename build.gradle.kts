plugins {
    id("net.fabricmc.fabric-loom") version "1.20.2" apply false
}

subprojects {
    group = "dev.choke"
    version = property("mod_version") as String

    apply(plugin = "java")

    repositories {
        mavenCentral()
        maven("https://repo.papermc.io/repository/maven-public/")
    }

    extensions.configure<JavaPluginExtension> {
        toolchain.languageVersion.set(JavaLanguageVersion.of(25))
    }

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
    }
}
