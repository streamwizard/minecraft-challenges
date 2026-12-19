// Convention for every Fabric mod in mods/.
// Usage in a mod's build.gradle.kts:  plugins { id("challenge.fabric-mod") }
// Mod id = folder name with '-' replaced by '_'.

plugins {
    java
    id("net.fabricmc.fabric-loom")
}

val libs = the<VersionCatalogsExtension>().named("libs")
val javaVersion = libs.findVersion("java").get().requiredVersion.toInt()
val minecraftVersion = libs.findVersion("minecraft").get().requiredVersion
val loaderVersion = libs.findVersion("fabric-loader").get().requiredVersion
val modId = project.name.replace('-', '_')

loom {
    splitEnvironmentSourceSets()
    mods {
        register(modId) {
            sourceSet(sourceSets["main"])
            sourceSet(sourceSets["client"])
        }
    }
}

dependencies {
    "minecraft"("com.mojang:minecraft:$minecraftVersion")
    implementation(libs.findLibrary("fabric-loader").get())
    implementation(libs.findLibrary("fabric-api").get())
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(javaVersion)
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = javaVersion
}

tasks.processResources {
    val props = mapOf(
        "version" to project.version.toString(),
        "minecraftVersion" to minecraftVersion,
        "loaderVersion" to loaderVersion,
        "javaVersion" to javaVersion.toString(),
    )
    inputs.properties(props)
    filesMatching("fabric.mod.json") { expand(props) }
}

// ./gradlew dist  ->  copies every challenge jar into build/dist/
tasks.register<Copy>("dist") {
    group = "build"
    description = "Copy this challenge's jar to <root>/build/dist"
    from(tasks.jar)
    into(rootProject.layout.buildDirectory.dir("dist/mods"))
}
