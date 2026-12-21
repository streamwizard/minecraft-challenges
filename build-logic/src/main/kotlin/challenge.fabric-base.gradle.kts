// What every Fabric project shares: challenge mods in mods/ and the shared libraries in
// shared/fabric*. Loom, Minecraft, Fabric Loader + API, Java and fabric.mod.json values.
// Mod id = the `mod.id` property, or the folder name with '-' replaced by '_'.

plugins {
    java
    id("net.fabricmc.fabric-loom")
}

val libs = the<VersionCatalogsExtension>().named("libs")
val javaVersion = libs.findVersion("java").get().requiredVersion.toInt()
val minecraftVersion = libs.findVersion("minecraft").get().requiredVersion
val loaderVersion = libs.findVersion("fabric-loader").get().requiredVersion
val modId = (findProperty("mod.id") as String?) ?: project.name.replace('-', '_')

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
