# Contributing

Thanks for helping out. New challenges, fixes and ideas are all welcome.

## Ideas

No code needed: [open a challenge idea](https://github.com/streamwizard/minecraft-challenges/issues/new?template=challenge_idea.yml) or open a ticket in [Discord](https://discord.streamwizard.org).

## Setup

1. Install **JDK 25** (Gradle can also download it for you).
2. Clone the repo and run `./gradlew build`.
3. Open the folder in IntelliJ IDEA (recommended) as a Gradle project.
4. Optional: Docker Desktop, for `scripts/dev-server.sh` test servers.

Running a test server (Docker or `runServer`) accepts the [Minecraft EULA](https://www.minecraft.net/eula) for you.

## Repo layout

```
plugins/<slug>/              Paper server plugins
mods/<slug>/                 Fabric mods (client and/or server)
templates/                   starting point for new challenges
scripts/new-challenge.sh     create a challenge from a template
scripts/dev-server.sh        local test server in Docker
dev/compose.yaml             the Docker test servers (Paper, Fabric)
build-logic/                 shared Gradle conventions (challenge.paper-plugin, challenge.fabric-mod)
gradle/libs.versions.toml    Minecraft, Paper and Fabric versions for the whole repo
```

Any folder in `plugins/` or `mods/` with a `build.gradle.kts` is part of the build automatically.

## Build

```bash
./gradlew build    # build everything
./gradlew dist     # copy all jars to build/dist/{plugins,mods}
```

## Test in game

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

Both make you op. The first time, `dev-server.sh` asks for your Minecraft name and saves it in `dev/.env` (not committed). Connect to `localhost`.

## Add a challenge

```bash
scripts/new-challenge.sh paper <slug> "Minecraft, but ..."
```

- Use `paper` when the challenge only needs server-side logic (most do). Players can join with an unmodded client.
- Use `fabric` when it needs client changes: new rendering, HUD, keybinds, or mixins into client code.
- `<slug>` is lowercase kebab-case, e.g. `random-letter-blocks`. It becomes the folder name, project path and mod id.

Then:

1. Write the rules in the challenge's `README.md`. The part between `<!-- page:start -->` and `<!-- page:end -->` also becomes the challenge's Modrinth and Hangar page, so write it for players.
2. Optional: an icon (`assets/icon.png`) and screenshots (`assets/gallery*.png`) for the store page.
3. Build the logic and test it in game (see [Test in game](#test-in-game)).
4. Open a pull request. (The script already added your challenge to the root README table and the bug report form.)

## Conventions

- Java only for plugin and mod code. (The `*.gradle.kts` build files are Kotlin, but that's just Gradle config.)
- One challenge per folder. Shared code goes in `build-logic/` (build config), not copied between challenges.
- Minecraft, Paper and Fabric versions live only in `gradle/libs.versions.toml`. Don't hardcode versions in a challenge.
- Paper challenges use `/challenge start` and `/challenge stop`, so they all feel the same in game.
- Keep `config.yml` options for anything a streamer might want to tweak (timers, radius, difficulty).

## Update Minecraft

Bump the versions in [`gradle/libs.versions.toml`](gradle/libs.versions.toml), then build and test in game. Every plugin and mod follows.

## Pull requests

`main` is protected: every change goes through a pull request, the **Build** check must pass, and PRs are squash-merged (the PR title becomes the commit message and shows up in release notes, so make it readable).

Workflows on a first-time contributor's PR run after a maintainer approves them.

## Releases

Maintainers release challenges. Merging a PR that changes a challenge's `version` publishes that challenge, so don't change a version in your PR unless a maintainer asks. New challenges stay at `0.0.0` (not released yet).
