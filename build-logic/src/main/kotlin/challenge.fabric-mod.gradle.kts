// Convention for every Fabric mod in mods/.
// Usage in a mod's build.gradle.kts:  plugins { id("challenge.fabric-mod") }
// Mod id = folder name with '-' replaced by '_'. Loom, Java and versions: challenge.fabric-base.
// Gravity in any direction (shared/fabric-gravity) is opt-in, see mods/gravity-flip.

plugins {
    id("challenge.fabric-base")
    id("me.modmuss50.mod-publish-plugin")
}

val libs = the<VersionCatalogsExtension>().named("libs")
val minecraftVersion = libs.findVersion("minecraft").get().requiredVersion

dependencies {
    // Shared code (shared/fabric): the /challenge command, settings, welcome message, ...
    // Nested in this mod's jar (jar-in-jar), so a challenge is still one jar to install.
    // With two challenges installed, Fabric loads the newest copy once.
    implementation(project(":shared:fabric"))
    include(project(":shared:fabric"))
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
