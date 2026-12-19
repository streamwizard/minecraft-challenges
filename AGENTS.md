# AGENTS.md

Instructions for AI coding agents (Claude Code, Codex, Cursor and others) working in this repo.
`CLAUDE.md` only imports this file, so edit this one.

## What this is

"Minecraft, but..." challenges: one repo, one Gradle build, each challenge in its own folder.

- `plugins/<slug>/` Paper plugins (server only, players use a normal client)
- `mods/<slug>/` Fabric mods (client and/or server)
- `shared/paper/` code every Paper challenge shares, built into each challenge's jar (see below)
- `templates/` starting point for new challenges, used by `scripts/new-challenge.sh`
- `build-logic/` shared Gradle conventions: `challenge.paper-plugin`, `challenge.fabric-mod`
- `gradle/libs.versions.toml` the only place Minecraft, Paper and Fabric versions live
- `scripts/` new challenge, local test server, CI helpers

Any folder in `plugins/` or `mods/` with a `build.gradle.kts` is part of the build automatically. Don't edit `settings.gradle.kts` to add one.

## Stack

- Minecraft 26.4.1, Java 25. Plugins and mods are written in **Java only** (no Kotlin, Groovy or Scala in challenge code).
- Build files use Gradle 9 with the Kotlin DSL (`*.gradle.kts`). That's build config only, not plugin code.
- Paper API. Commands use Paper's Brigadier API (`LifecycleEvents.COMMANDS`), not `plugin.yml` commands.
- Fabric Loader + Fabric API with Loom (`net.fabricmc.fabric-loom`). Minecraft 26.x is unobfuscated: use Mojang names, no mappings or remapping.
- Plugins target Paper (and Purpur), not plain Spigot or Bukkit.

## Commands

```bash
./gradlew build                                   # build everything
./gradlew :plugins:<slug>:build                   # one challenge
scripts/dev-server.sh paper <slug>                # Docker test server (--fresh, stop)
./gradlew :plugins:<slug>:runServer               # local Paper test server
./gradlew :mods:<slug>:runClient | runServer      # Fabric
```

## Workflow

- Work on a branch and open a pull request. The **Build** check must pass. Don't push to `main`.
- The PR title becomes the commit message and a line in the release notes, so make it readable.
- Don't change a challenge's `version` unless asked: merging a version change publishes a release.
- Bump Minecraft, Paper or Fabric only in `gradle/libs.versions.toml`, then build and test in game.
- GitHub Actions must be pinned to a full commit SHA, with the version in a comment.
- Keep Gradle code configuration-cache safe: no `project` references inside task actions or lazy providers.

## New challenge

```bash
scripts/new-challenge.sh paper <slug> "Minecraft, but ..."
scripts/new-challenge.sh fabric <slug> "Minecraft, but ..."
```

Then:

- Write the rules in the challenge's `README.md`. The part between `<!-- page:start -->` and `<!-- page:end -->` is also the Modrinth and Hangar page, so write it for players and keep dev-only notes outside it.
- Store page extras: `assets/icon.png` (icon), `assets/gallery*.png` (screenshots, first one is featured), `page.summary` and `page.categories` in `gradle.properties`. Every release syncs them (`scripts/ci/sync-pages.py`); the **Sync pages** workflow does it without a release.
- Put values a player might want to tweak (timers, radius, difficulty) in `config.yml`, not in code, and list them in the challenge's settings so `/challenge set` can change them.

## Shared Paper code

Every Paper challenge extends `ChallengePlugin` from `shared/paper` (package `org.streamwizard.challenges.shared`). It gives each challenge the same `/challenge` command (start, stop, set, reset, intro, help, with tab tooltips and chat buttons), a welcome message for ops, safe respawn and world reset. A challenge fills in `info()`, `challengeSettings()` and `newGame()`, and can add commands with `challengeActions()`.

- `shared` the base: `ChallengePlugin`, `ChallengeInfo`, `Game`
- `shared.command` the `/challenge` command and `CommandAction`
- `shared.setting` `Setting` and the settings every challenge has
- `shared.ui` chat buttons, the welcome message, the spin animation
- `shared.block` `BlockWiper` (change lots of blocks without lag), English block names
- `shared.world` safe respawn, world reset

If code could help more than one challenge, put it in `shared/paper`. A change there changes every Paper challenge, so build all of them. Inside a challenge, split by role the same way (`game`, `settings`, ...).
- New challenges stay at version `0.0.0` until they're ready to release.

## Writing

Player-facing text (READMEs, messages in game) is short and direct. Sentence case headings, no em dashes.
