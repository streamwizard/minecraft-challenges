# Contributing

Thanks for helping out. New challenges, fixes and ideas are all welcome.

## Ideas

No code needed: [open a challenge idea](https://github.com/streamwizard/minecraft-challenges/issues/new?template=challenge_idea.yml) or post it in [Discord](https://discord.streamwizard.org).

## Setup

1. Install **JDK 25** (Gradle can also download it for you).
2. Clone the repo and run `./gradlew build`.
3. Open the folder in IntelliJ IDEA (recommended) as a Gradle project.

## Add a challenge

```bash
scripts/new-challenge.sh paper <slug> "Minecraft, but ..."
```

- Use `paper` when the challenge only needs server-side logic (most do). Players can join with an unmodded client.
- Use `fabric` when it needs client changes: new rendering, HUD, keybinds, or mixins into client code.
- `<slug>` is lowercase kebab-case, e.g. `random-letter-blocks`. It becomes the folder name, project path and mod id.

Then:

1. Write the rules in the challenge's `README.md`.
2. Build the logic and test it with `./gradlew :plugins:<slug>:runServer` (or `:mods:<slug>:runClient`).
3. Open a pull request. (The script already added your challenge to the root README table and the bug report form.)

## Conventions

- One challenge per folder. Shared code goes in `build-logic/` (build config), not copied between challenges.
- Minecraft, Paper and Fabric versions live only in `gradle/libs.versions.toml`. Don't hardcode versions in a challenge.
- Paper challenges use `/challenge start` and `/challenge stop`, so they all feel the same in game.
- Keep `config.yml` options for anything a streamer might want to tweak (timers, radius, difficulty).

## Releases

Maintainers release one challenge at a time from `main`:

```bash
scripts/release.sh <slug> <new-version>
```

The tag is `<slug>/v<version>` and must match `version` in the challenge's `build.gradle.kts`; the release workflow fails otherwise. Preview the notes without tagging anything remote: `scripts/ci/release-prepare.sh <slug>/v<version> /tmp/release` (needs a local tag).
