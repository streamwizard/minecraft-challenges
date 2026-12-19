# Contributing

Thanks for helping out. New challenges, fixes and ideas are all welcome.

## Ideas

No code needed: [open a challenge idea](https://github.com/streamwizard/minecraft-challenges/issues/new?template=challenge_idea.yml) or post it in [Discord](https://discord.streamwizard.org).

## Setup

1. Install **JDK 25** (Gradle can also download it for you).
2. Clone the repo and run `./gradlew build`.
3. Open the folder in IntelliJ IDEA (recommended) as a Gradle project.
4. Optional: Docker Desktop, for `scripts/dev-server.sh` test servers.

Running a test server (Docker or `runServer`) accepts the [Minecraft EULA](https://www.minecraft.net/eula) for you.

## Add a challenge

```bash
scripts/new-challenge.sh paper <slug> "Minecraft, but ..."
```

- Use `paper` when the challenge only needs server-side logic (most do). Players can join with an unmodded client.
- Use `fabric` when it needs client changes: new rendering, HUD, keybinds, or mixins into client code.
- `<slug>` is lowercase kebab-case, e.g. `random-letter-blocks`. It becomes the folder name, project path and mod id.

Then:

1. Write the rules in the challenge's `README.md`.
2. Build the logic and test it with `scripts/dev-server.sh paper <slug>` (or `./gradlew :plugins:<slug>:runServer`, `:mods:<slug>:runClient`).
3. Open a pull request. (The script already added your challenge to the root README table and the bug report form.)

## Conventions

- Java only for plugin and mod code. (The `*.gradle.kts` build files are Kotlin, but that's just Gradle config.)
- One challenge per folder. Shared code goes in `build-logic/` (build config), not copied between challenges.
- Minecraft, Paper and Fabric versions live only in `gradle/libs.versions.toml`. Don't hardcode versions in a challenge.
- Paper challenges use `/challenge start` and `/challenge stop`, so they all feel the same in game.
- Keep `config.yml` options for anything a streamer might want to tweak (timers, radius, difficulty).

## Pull requests

`main` is protected: every change goes through a pull request, the **Build** check must pass, and PRs are squash-merged (the PR title becomes the commit message and shows up in release notes, so make it readable).

## Releases

Maintainers release challenges. Merging a PR that changes a challenge's `version` publishes that challenge, so don't change a version in your PR unless a maintainer asks. New challenges stay at `0.0.0` (not released yet).
