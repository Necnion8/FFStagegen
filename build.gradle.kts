plugins {
    id("java-library")
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.19"
    id("com.gradleup.shadow") version "9.2.2"
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://maven.citizensnpcs.co/repo")
    maven("https://repo.codemc.io/repository/maven-snapshots")
}

dependencies {
    // Paper API
    paperweight.paperDevBundle("1.21.11-R0.1-SNAPSHOT")

    // External plugins
    compileOnly(files("libs/FunctionForge-1.0.0.jar"))
    compileOnly("net.citizensnpcs:citizensapi:2.0.30-SNAPSHOT")

    // Libraries bundled int the plugin
    implementation("net.wesjd:anvilgui:1.10.11-SNAPSHOT")

    // Annotations
    compileOnly("org.jetbrains:annotations:23.0.0")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(21)
}

tasks {
    build {
        dependsOn(shadowJar)
    }

    assemble {
        dependsOn(reobfJar)
    }

    shadowJar {
        archiveClassifier.set("")

        relocate(
            "net.wesjd.anvilgui",
            "${project.group}.cestagegenerator.lib.anvilgui"
        )
    }

    processResources {
        val props = mapOf("version" to project.version)

        inputs.properties(props)
        filteringCharset = "UTF-8"

        filesMatching("paper-plugin.yml") {
            expand(props)
        }
    }
}

paperweight {
    reobfArtifactConfiguration = io.papermc.paperweight.userdev.ReobfArtifactConfiguration.REOBF_PRODUCTION
}
