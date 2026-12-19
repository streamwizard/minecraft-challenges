import org.gradle.kotlin.dsl.support.serviceOf

// Convention for every Paper plugin in plugins/.
// Usage in a plugin's build.gradle.kts:  plugins { id("challenge.paper-plugin") }

plugins {
    java
    id("xyz.jpenilla.run-paper")
    id("me.modmuss50.mod-publish-plugin")
    id("io.papermc.hangar-publish-plugin")
}

val libs = the<VersionCatalogsExtension>().named("libs")
val javaVersion = libs.findVersion("java").get().requiredVersion.toInt()
val minecraftVersion = libs.findVersion("minecraft").get().requiredVersion

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/") { name = "PaperMC" }
}

dependencies {
    compileOnly(libs.findLibrary("paper-api").get())
    // Shared code (shared/paper): the /challenge command, settings, intro, safe respawn, ...
    implementation(project(":shared:paper"))
}

// Build the shared code into this plugin's jar, so a challenge is still one jar to install.
// Not relocated: Paper loads a plugin's own classes first, so two challenges on one server
// each use their own copy.
val archives = serviceOf<ArchiveOperations>()
tasks.jar {
    val runtime = configurations.runtimeClasspath
    dependsOn(runtime)
    from(runtime.map { files -> files.map { archives.zipTree(it) } }) {
        exclude("META-INF/**")
    }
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
    )
    inputs.properties(props)
    filesMatching(listOf("plugin.yml", "paper-plugin.yml")) { expand(props) }
}

// ./gradlew :plugins:<name>:runServer  ->  local Paper test server in plugins/<name>/run/
tasks.runServer {
    minecraftVersion(minecraftVersion)
    jvmArgs("-Dcom.mojang.eula.agree=true")
}

// Local test server: accept the EULA and op yourself (see DevServer.kt)
prepareDevServerBefore("runServer")

// ./gradlew dist  ->  copies every challenge jar into build/dist/
tasks.register<Copy>("dist") {
    group = "build"
    description = "Copy this challenge's jar to <root>/build/dist"
    from(tasks.jar)
    into(rootProject.layout.buildDirectory.dir("dist/plugins"))
}

// ---- Publishing: Hangar + Modrinth -------------------------------------------------------
// Project ids live in the challenge's gradle.properties (hangar.id, modrinth.id).
// A blank id skips that platform.

reproducibleArchives()

publishMods {
    file = releaseJar()
    changelog = releaseNotes()
    modLoaders.addAll("paper", "purpur")
    dryRun = publishDryRun()

    platformId("modrinth.id")?.let { id ->
        modrinth {
            projectId = id
            accessToken = providers.environmentVariable("MODRINTH_TOKEN")
            minecraftVersions.add(minecraftVersion)
        }
    }
}

val hangarId = platformId("hangar.id")

// Version-dependent settings: a challenge sets `version` after the plugins block, so wait for it.
afterEvaluate {
    val v = project.version.toString()
    publishMods {
        version = v
        displayName = v
        type = when (releaseTypeName(v)) { "ALPHA" -> ALPHA; "BETA" -> BETA; else -> STABLE }
    }
    if (hangarId != null) {
        hangarPublish {
            publications.register("plugin") {
                id = hangarId
                version = v
                // Pre-releases go to a "Beta" channel, which must exist on the Hangar project.
                channel = if ('-' in v) "Beta" else "Release"
                changelog = releaseNotes()
                apiKey = providers.environmentVariable("HANGAR_API_KEY")
                platforms {
                    paper {
                        jar = releaseJar()
                        platformVersions = listOf(minecraftVersion)
                    }
                }
            }
        }
    }
}

tasks.register("publishChallenge") {
    group = "publishing"
    description = "Publish this plugin to every platform it has a project id for"
    dependsOn("publishMods")
    if (hangarId != null) dependsOn("publishAllPublicationsToHangar")
}
