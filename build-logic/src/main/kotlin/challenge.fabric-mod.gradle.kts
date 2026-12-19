// Convention for every Fabric mod in mods/.
// Usage in a mod's build.gradle.kts:  plugins { id("challenge.fabric-mod") }
// Mod id = folder name with '-' replaced by '_'.

plugins {
    java
    id("net.fabricmc.fabric-loom")
    id("me.modmuss50.mod-publish-plugin")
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

// Local test server: accept the EULA and op yourself (see DevServer.kt)
prepareDevServerBefore("runServer")

// ./gradlew dist  ->  copies every challenge jar into build/dist/
tasks.register<Copy>("dist") {
    group = "build"
    description = "Copy this challenge's jar to <root>/build/dist"
    from(tasks.jar)
    into(rootProject.layout.buildDirectory.dir("dist/mods"))
}

// ---- Publishing: Modrinth + CurseForge ---------------------------------------------------
// Project ids live in the challenge's gradle.properties (modrinth.id, curseforge.id).
// A blank id skips that platform.

reproducibleArchives()

publishMods {
    file = releaseJar()
    changelog = releaseNotes()
    modLoaders.add("fabric")
    dryRun = publishDryRun()

    platformId("modrinth.id")?.let { id ->
        modrinth {
            projectId = id
            accessToken = providers.environmentVariable("MODRINTH_TOKEN")
            minecraftVersions.add(minecraftVersion)
            requires("fabric-api")
        }
    }
    platformId("curseforge.id")?.let { id ->
        curseforge {
            projectId = id
            accessToken = providers.environmentVariable("CURSEFORGE_TOKEN")
            minecraftVersions.add(minecraftVersion)
            client = true
            server = true
            requires("fabric-api")
        }
    }
}

// Version-dependent settings: a challenge sets `version` after the plugins block, so wait for it.
afterEvaluate {
    val v = project.version.toString()
    publishMods {
        version = v
        displayName = v
        type = when (releaseTypeName(v)) { "ALPHA" -> ALPHA; "BETA" -> BETA; else -> STABLE }
    }
}

tasks.register("publishChallenge") {
    group = "publishing"
    description = "Publish this mod to every platform it has a project id for"
    dependsOn("publishMods")
}
