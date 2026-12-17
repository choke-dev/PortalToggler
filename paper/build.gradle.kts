val common = project(":common")

base {
    archivesName.set("PortalToggler-paper")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:${property("paper_api_version")}")
    compileOnly(common)
}

tasks {
    compileJava {
        options.release.set(17)
    }

    processResources {
        filteringCharset = "UTF-8"
        val props = mapOf("version" to project.version)
        inputs.properties(props)
        filesMatching("plugin.yml") {
            expand(props)
        }
    }

    // The shared classes and default config files go inside the plugin jar.
    jar {
        from(common.the<SourceSetContainer>()["main"].output)
    }
}
