<p align="center">
  <img src=".github/assets/banner.svg" alt="Minecraft, but... challenge plugins and mods by StreamWizard" width="100%">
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

| Challenge | Type | Status |
|---|---|---|
| [Minecraft, but every minute only blocks with a random letter survive](plugins/random-letter-blocks) | Paper plugin | 🚧 Scaffold |

Have an idea? [Suggest a challenge](https://github.com/streamwizard/minecraft-challenges/issues/new?template=challenge_idea.yml).

## Download

Grab the jars from the [latest release](https://github.com/streamwizard/minecraft-challenges/releases), or the `challenges` artifact of any [build run](https://github.com/streamwizard/minecraft-challenges/actions/workflows/build.yml).

- **Paper plugin:** drop the jar in your server's `plugins/` folder. Players join with a normal Minecraft 26.4.1 client.
- **Fabric mod:** drop the jar in `mods/` together with [Fabric API](https://modrinth.com/mod/fabric-api).

## Repo layout

```
plugins/<slug>/              Paper server plugins
mods/<slug>/                 Fabric mods (client and/or server)
templates/                   starting point for new challenges
scripts/new-challenge.sh     create a challenge from a template
scripts/make-banner.py       regenerate the README banner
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

A new challenge gets a README, a main class, and (Paper) a `/challenge start|stop` command. Add it to the table above.

### Build

```bash
./gradlew build    # build everything
./gradlew dist     # copy all jars to build/dist/{plugins,mods}
```

### Test in game

```bash
./gradlew :plugins:random-letter-blocks:runServer
```

That starts a Paper server with the plugin in `plugins/<slug>/run/`. Connect to `localhost`. For mods use `:mods:<slug>:runClient` or `:mods:<slug>:runServer`.

### Update Minecraft

Bump the versions in [`gradle/libs.versions.toml`](gradle/libs.versions.toml). Every plugin and mod follows.

## Releases

Push a tag like `v0.1.0` and GitHub Actions builds every challenge and publishes the jars as a GitHub release.

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Questions? Ask in [Discord](https://discord.streamwizard.org).

## License

[MIT](LICENSE) © StreamWizard

<sub>NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.</sub>
