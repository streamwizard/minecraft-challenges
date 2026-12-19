// Code every Paper challenge shares: the /challenge command, settings, buttons, intro,
// safe respawn, world reset and the block wiper. challenge.paper-plugin builds it into
// each challenge's jar, so players still install one jar per challenge.
plugins {
    `java-library`
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/") { name = "PaperMC" }
}

dependencies {
    compileOnly(libs.paper.api)
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(libs.versions.java.get().toInt())
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = libs.versions.java.get().toInt()
}
