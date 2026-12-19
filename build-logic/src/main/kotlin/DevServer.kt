import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.TaskAction

/**
 * Prepares a local test server folder before runServer:
 * accepts the Minecraft EULA (eula.txt) and makes you operator (ops.json).
 *
 * Your Minecraft name comes from, in order: the MC_OP environment variable,
 * -PmcOp=<name>, or MC_OP=<name> in dev/.env (scripts/dev-server.sh asks for it once).
 */
abstract class PrepareDevServer : DefaultTask() {
    @get:Internal
    abstract val runDir: DirectoryProperty

    @get:Input
    @get:Optional
    abstract val opName: Property<String>

    init {
        group = "minecraft"
        description = "Accept the EULA and op yourself in the local test server folder"
        doNotTrackState("Edits files the server itself also writes")
    }

    @TaskAction
    fun prepare() {
        val dir = runDir.get().asFile.apply { mkdirs() }
        dir.resolve("eula.txt").writeText("# Accepted by PrepareDevServer for local testing.\neula=true\n")

        val name = opName.orNull?.trim().orEmpty()
        if (name.isEmpty()) {
            logger.lifecycle("No Minecraft name set, so nobody is op. Set MC_OP in dev/.env (or run scripts/dev-server.sh once).")
            return
        }
        val ops = dir.resolve("ops.json")
        if (ops.isFile && ops.readText().contains("\"name\": \"$name\"", ignoreCase = true)) return

        val uuid = lookupUuid(name)
        if (uuid == null) {
            logger.warn("Couldn't look up Minecraft name '$name', so it isn't op. Check the spelling in dev/.env.")
            return
        }
        ops.writeText(
            """
            [
              {
                "uuid": "$uuid",
                "name": "$name",
                "level": 4,
                "bypassesPlayerLimit": true
              }
            ]
            """.trimIndent() + "\n"
        )
        logger.lifecycle("$name is op on this test server.")
    }

    private fun lookupUuid(name: String): String? = try {
        val client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()
        val request = HttpRequest.newBuilder(URI("https://api.mojang.com/users/profiles/minecraft/$name"))
            .timeout(Duration.ofSeconds(10)).GET().build()
        val response = client.send(request, HttpResponse.BodyHandlers.ofString())
        Regex("\"id\"\\s*:\\s*\"([0-9a-fA-F]{32})\"").find(response.body())?.groupValues?.get(1)?.let {
            "${it.substring(0, 8)}-${it.substring(8, 12)}-${it.substring(12, 16)}-${it.substring(16, 20)}-${it.substring(20)}"
        }
    } catch (e: Exception) {
        null
    }
}

/** Minecraft name to op on local test servers: MC_OP env, -PmcOp, or MC_OP in dev/.env. */
fun Project.devOpName(): Provider<String> {
    val envFile = rootProject.layout.projectDirectory.file("dev/.env")
    val fromFile = providers.fileContents(envFile).asText.map { text ->
        text.lineSequence().map { it.trim() }.firstOrNull { it.startsWith("MC_OP=") }?.removePrefix("MC_OP=")?.trim()?.trim('"').orEmpty()
    }
    return providers.environmentVariable("MC_OP")
        .orElse(providers.gradleProperty("mcOp"))
        .orElse(fromFile)
}

/** Registers prepareDevServer and runs it before the given run task. */
fun Project.prepareDevServerBefore(runTaskName: String) {
    val prepare = tasks.register("prepareDevServer", PrepareDevServer::class.java) {
        runDir.set(layout.projectDirectory.dir("run"))
        opName.set(devOpName())
    }
    tasks.named(runTaskName) { dependsOn(prepare) }
}
