plugins {
    // Minecraft 26.1+ is not obfuscated: this Loom plugin does not remap.
    id("net.fabricmc.fabric-loom")
}

val common = project(":common")

base {
    archivesName.set("PortalToggler-fabric")
}

val minecraftVersion = property("minecraft_version") as String
val adventureVersion = property("adventure_bundle_version") as String

// Libraries the server does not provide, bundled inside the mod jar (jar-in-jar). Gson comes
// with Minecraft; the annotation-only artifacts are not needed at runtime.
val bundledLibraries = listOf(
    "net.kyori:adventure-api:$adventureVersion",
    "net.kyori:adventure-key:$adventureVersion",
    "net.kyori:adventure-text-minimessage:$adventureVersion",
    "net.kyori:adventure-text-serializer-plain:$adventureVersion",
    "net.kyori:adventure-text-serializer-gson:$adventureVersion",
    "net.kyori:adventure-text-serializer-json:$adventureVersion",
    "net.kyori:adventure-text-serializer-commons:$adventureVersion",
    "net.kyori:examination-api:1.3.0",
    "net.kyori:examination-string:1.3.0",
    "net.kyori:option:1.1.0",
    "org.yaml:snakeyaml:${property("snakeyaml_version")}",
)

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")
    implementation("net.fabricmc:fabric-loader:${property("fabric_loader_version")}")
    implementation("net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")

    implementation(common)
    bundledLibraries.forEach {
        implementation(it)
        include(it)
    }
    compileOnly("org.jetbrains:annotations:24.1.0")
}

tasks {
    compileJava {
        options.release.set(25)
    }

    processResources {
        val props = mapOf("version" to project.version)
        inputs.properties(props)
        filesMatching("fabric.mod.json") {
            expand(props)
        }
    }

    // The shared classes and default config files go inside the mod jar.
    jar {
        from(common.the<SourceSetContainer>()["main"].output)
    }
}
