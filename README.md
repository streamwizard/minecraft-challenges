# Minecraft, but...

A collection of Minecraft challenge plugins and mods ("Minecraft, but every minute ..." style).
One repo, one Gradle build, every challenge in its own folder.

| Challenge | Type | Folder | Status |
|---|---|---|---|
| Minecraft, but every minute only blocks with a random letter survive | Paper plugin | [`plugins/random-letter-blocks`](plugins/random-letter-blocks) | Scaffold |

## Layout

```
plugins/<slug>/        Paper server plugins (vanilla clients can join)
mods/<slug>/           Fabric mods (client and/or server)
templates/             Starting point for new challenges (used by the script)
scripts/new-challenge.sh
build-logic/           Shared Gradle conventions (challenge.paper-plugin, challenge.fabric-mod)
gradle/libs.versions.toml   Minecraft / Paper / Fabric versions for the whole repo
```

Any folder in `plugins/` or `mods/` with a `build.gradle.kts` is picked up automatically.

## Versions

- Minecraft **26.4.1**, Java **25**
- Paper API, Fabric Loader, Fabric API, Loom: see [`gradle/libs.versions.toml`](gradle/libs.versions.toml)

Update Minecraft for every challenge at once by bumping the versions in that one file.

## Requirements

- JDK 25 (Gradle finds an installed one, or downloads it)
- Nothing else: use the bundled `./gradlew`

## New challenge

```bash
# Paper plugin -> plugins/no-jumping
scripts/new-challenge.sh paper no-jumping "Minecraft, but you can't jump"

# Fabric mod -> mods/tiny-world
scripts/new-challenge.sh fabric tiny-world "Minecraft, but the world is tiny"
```

Each new challenge gets a README, a main class, and a `/challenge start|stop` command (Paper).

## Build

```bash
./gradlew build                                    # build everything
./gradlew dist                                     # copy all jars to build/dist/{plugins,mods}
./gradlew :plugins:random-letter-blocks:build      # build one challenge
```

## Test locally

```bash
./gradlew :plugins:random-letter-blocks:runServer  # Paper server with the plugin, in plugins/<slug>/run
./gradlew :mods:<slug>:runClient                   # Minecraft client with the mod
./gradlew :mods:<slug>:runServer                   # Fabric server with the mod
```

Connect to `localhost` from Minecraft 26.4.1.

## CI

GitHub Actions builds every challenge on each push and PR and uploads the jars as a build artifact.
