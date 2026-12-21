pluginManagement {
    // Shared build conventions (challenge.paper-plugin / challenge.fabric-mod)
    includeBuild("build-logic")
    repositories {
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/") { name = "Fabric" }
    }
}

plugins {
    // Lets Gradle download the right JDK automatically if it is missing.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "minecraft-challenges"

// Code shared by every Paper challenge (built into each challenge's jar)
include(":shared:paper")
// Code shared by Fabric challenges (nested in each challenge's jar): the challenge library,
// and gravity in any direction for the mods that want it
include(":shared:fabric")
include(":shared:fabric-gravity")

// Every folder in plugins/ or mods/ with a build.gradle.kts is picked up automatically.
// Project path becomes :plugins:<folder> or :mods:<folder>.
for (category in listOf("plugins", "mods")) {
    file(category).listFiles()
        ?.filter { it.isDirectory && it.resolve("build.gradle.kts").isFile }
        ?.sortedBy { it.name }
        ?.forEach { include(":$category:${it.name}") }
}
