// Convention for every Paper plugin in plugins/.
// Usage in a plugin's build.gradle.kts:  plugins { id("challenge.paper-plugin") }

plugins {
    java
    id("xyz.jpenilla.run-paper")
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

// ./gradlew dist  ->  copies every challenge jar into build/dist/
tasks.register<Copy>("dist") {
    group = "build"
    description = "Copy this challenge's jar to <root>/build/dist"
    from(tasks.jar)
    into(rootProject.layout.buildDirectory.dir("dist/plugins"))
}
