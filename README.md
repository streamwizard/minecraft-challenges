<p align="center">
  <img src=".github/assets/banner.png" alt="Minecraft, but... Paper plugins and Fabric mods by StreamWizard" width="100%">
</p>

<p align="center">
  <a href="https://github.com/streamwizard/minecraft-challenges/actions/workflows/build.yml"><img src="https://img.shields.io/github/actions/workflow/status/streamwizard/minecraft-challenges/build.yml?branch=main&label=build&logo=githubactions&logoColor=white" alt="Build"></a>
  <a href="https://github.com/streamwizard/minecraft-challenges/releases"><img src="https://img.shields.io/github/v/release/streamwizard/minecraft-challenges?include_prereleases&label=release&color=f5c518" alt="Latest release"></a>
  <img src="https://img.shields.io/badge/Minecraft-26.4.1-5fa23a" alt="Minecraft 26.4.1">
  <img src="https://img.shields.io/badge/Java-25-d9622b?logo=openjdk&logoColor=white" alt="Java 25">
  <img src="https://img.shields.io/badge/Paper-plugins-2f6fde" alt="Paper plugins">
  <img src="https://img.shields.io/badge/Fabric-mods-c2a073" alt="Fabric mods">
  <a href="./LICENSE"><img src="https://img.shields.io/badge/License-MIT-blue.svg" alt="License: MIT"></a>
  <a href="https://discord.streamwizard.org"><img src="https://img.shields.io/badge/Discord-Join-5865F2?logo=discord&logoColor=white" alt="Discord"></a>
</p>

Every "Minecraft, but..." challenge we play, as a Paper plugin or Fabric mod. One repo, one Gradle build, each challenge in its own folder.

## Challenges

<!-- challenges:start (scripts/new-challenge.sh adds rows here) -->
| Challenge | Type | Status | Download |
|---|---|---|---|
| [Minecraft, but every minute only blocks with a random letter survive](plugins/random-letter-blocks) | Paper plugin | 🚧 In progress | [Releases](https://github.com/streamwizard/minecraft-challenges/releases?q=random-letter-blocks&expanded=true) |
<!-- challenges:end -->

Have an idea? [Suggest a challenge](https://github.com/streamwizard/minecraft-challenges/issues/new?template=challenge_idea.yml).

## Download

Every challenge has its own releases on GitHub, and on [Hangar](https://hangar.papermc.io/) and [Modrinth](https://modrinth.com/) (plugins) or Modrinth and [CurseForge](https://www.curseforge.com/minecraft) (mods) once it has a page there. On GitHub, use the **Releases** link in the table above, or browse [all releases](https://github.com/streamwizard/minecraft-challenges/releases). Untested builds of `main` are attached to each [build run](https://github.com/streamwizard/minecraft-challenges/actions/workflows/build.yml) as the `challenges` artifact (GitHub login needed).

- **Paper plugin:** drop the jar in your server's `plugins/` folder. Players join with a normal Minecraft 26.4.1 client.
- **Fabric mod:** drop the jar in `mods/` together with [Fabric API](https://modrinth.com/mod/fabric-api).

## Repo layout

```
plugins/<slug>/              Paper server plugins
mods/<slug>/                 Fabric mods (client and/or server)
templates/                   starting point for new challenges
scripts/new-challenge.sh     create a challenge from a template
scripts/release.sh           open a version-bump PR (merging it releases)
scripts/dev-server.sh        local test server in Docker
dev/compose.yaml             the Docker test servers (Paper, Fabric)
scripts/make-brand-images.py regenerate the banner, avatar and challenge images
build-logic/                 shared Gradle conventions (challenge.paper-plugin, challenge.fabric-mod)
gradle/libs.versions.toml    Minecraft, Paper and Fabric versions for the whole repo
```

Any folder in `plugins/` or `mods/` with a `build.gradle.kts` is part of the build automatically.

## Development

You need **JDK 25**. Gradle finds an installed one or downloads it. Everything else comes through `./gradlew`.

### New challenge

```bash
scripts/new-challenge.sh paper no-jumping "Minecraft, but you can't jump"
```

```bash
scripts/new-challenge.sh fabric tiny-world "Minecraft, but the world is tiny"
```

A new challenge gets a README, a main class, and (Paper) a `/challenge start|stop` command. The script also adds it to the table above and to the bug report form.

### Build

```bash
./gradlew build    # build everything
./gradlew dist     # copy all jars to build/dist/{plugins,mods}
```

### Test in game

**In Docker** (Docker Desktop works). Builds the jars and starts a server with them:

```bash
scripts/dev-server.sh paper                        # Paper + every plugin
scripts/dev-server.sh paper random-letter-blocks   # Paper + one plugin
scripts/dev-server.sh fabric                       # Fabric + every mod + Fabric API
scripts/dev-server.sh paper --fresh                # new world
scripts/dev-server.sh stop
```

**Or straight from Gradle:**

```bash
./gradlew :plugins:random-letter-blocks:runServer
./gradlew :mods:<slug>:runServer
./gradlew :mods:<slug>:runClient
```

Both accept the Minecraft EULA for you and make you op. The first time, `dev-server.sh` asks for your Minecraft name and saves it in `dev/.env` (not committed). Connect to `localhost`.

### Update Minecraft

Bump the versions in [`gradle/libs.versions.toml`](gradle/libs.versions.toml). Every plugin and mod follows.

## Releases

**Merging a version bump releases it.** Each challenge has its own version in its `build.gradle.kts`:

```kotlin
version = "0.2.0"
```

Change it in a PR (or let `scripts/release.sh random-letter-blocks 0.2.0` open that PR for you). When the PR is merged, GitHub Actions tags `random-letter-blocks/v0.2.0`, builds only that challenge and publishes the jar to GitHub, Hangar, Modrinth and CurseForge (wherever the challenge has a project).

- `0.0.0` means "not released yet". New challenges start there.
- A version with a dash (`0.2.0-beta.1`) becomes a pre-release (Hangar: the `Beta` channel).
- Other merges to `main` don't release anything.

| Workflow | Runs on | Does |
|---|---|---|
| [Build](.github/workflows/build.yml) | push to `main`, pull requests, manual | builds every challenge (unchanged ones come from the cache), uploads jars as an artifact |
| [Auto release](.github/workflows/auto-release.yml) | push to `main` that changes a `build.gradle.kts` | finds versions without a release, tags them, starts Release |
| [Release](.github/workflows/release.yml) | started by Auto release, or a pushed tag `<challenge>/v*` | checks the tag matches the version, builds that challenge, publishes a GitHub release, then uploads the same jar to Hangar / Modrinth / CurseForge |

## Repo rules

| Who | Can |
|---|---|
| Anyone | Open issues, fork, open pull requests (workflows on a first-time contributor's PR run after a maintainer approves them) |
| Maintainers | Merge pull requests into `main` once the **Build** check passes (squash merge only) |
| GitHub Actions | Creates release tags when a version bump is merged. Release tags (`<challenge>/v*`) can never be moved or deleted. |

`main` can't be pushed to directly, force-pushed or deleted. Workflows may only use GitHub's own actions and `gradle/actions`, pinned to a commit SHA.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Questions? Ask in [Discord](https://discord.streamwizard.org).

## License

[MIT](LICENSE) © StreamWizard

<sub>NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.</sub>
