import org.gradle.api.Project
import org.gradle.api.file.RegularFile
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.bundling.AbstractArchiveTask
import org.gradle.jvm.tasks.Jar
import org.gradle.kotlin.dsl.named
import org.gradle.kotlin.dsl.withType

// Helpers shared by challenge.paper-plugin and challenge.fabric-mod for publishing to
// Hangar, Modrinth and CurseForge. The release workflow runs:
//   ./gradlew :plugins:<slug>:publishChallenge -PreleaseNotes=release/notes.md -PreleaseJar=release/<jar>

/** A platform project id from the challenge's own gradle.properties (e.g. `modrinth.id`), or null if blank. */
fun Project.platformId(key: String): String? =
    (findProperty(key) as String?)?.trim()?.takeIf { it.isNotEmpty() }

/** Markdown notes from `-PreleaseNotes=<file>` (written by scripts/ci/release-prepare.sh). */
fun Project.releaseNotes(): Provider<String> {
    // Copy into locals so the lambdas don't capture the Project (configuration cache).
    val root = rootProject.layout.projectDirectory
    val providers = providers
    return providers.gradleProperty("releaseNotes")
        .flatMap { providers.fileContents(root.file(it)).asText }
        .orElse("See the GitHub release for details.")
}

/** The exact jar attached to the GitHub release (`-PreleaseJar=<file>`), or this project's jar. */
fun Project.releaseJar(): Provider<RegularFile> {
    val path = providers.gradleProperty("releaseJar").orNull
        ?: return tasks.named<Jar>("jar").flatMap { it.archiveFile } // keeps the dependency on the jar task
    val file = rootProject.layout.projectDirectory.file(path)
    return providers.provider { file }
}

/** `-PpublishDryRun`: write what would be uploaded to build/ instead of uploading. */
fun Project.publishDryRun(): Provider<Boolean> =
    providers.gradleProperty("publishDryRun").map { true }.orElse(false)

/** Modrinth/CurseForge release type for a version: 1.0.0 stable, 1.0.0-beta.1 beta, 1.0.0-alpha.1 alpha. */
fun releaseTypeName(version: String): String = when {
    "alpha" in version -> "ALPHA"
    '-' in version -> "BETA"
    else -> "STABLE"
}

/** Same input, same jar bytes: rebuilding a release gives an identical file. */
fun Project.reproducibleArchives() {
    tasks.withType<AbstractArchiveTask>().configureEach {
        isPreserveFileTimestamps = false
        isReproducibleFileOrder = true
    }
}
