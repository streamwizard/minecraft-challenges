# AGENTS.md

Instructions for AI coding agents (Claude Code, Codex, Cursor and others) working in this repo.
`CLAUDE.md` only imports this file, so edit this one.

## What this is

StreamWizard's "Minecraft, but..." challenges: one repo, one Gradle build, each challenge in its own folder.

- `plugins/<slug>/` Paper plugins (server only, players use a normal client)
- `mods/<slug>/` Fabric mods (client and/or server)
- `templates/` starting point for new challenges, used by `scripts/new-challenge.sh`
- `build-logic/` shared Gradle conventions: `challenge.paper-plugin`, `challenge.fabric-mod`, publishing (`ChallengePublishing.kt`), local test servers (`DevServer.kt`)
- `gradle/libs.versions.toml` the only place Minecraft, Paper, Fabric and plugin versions live
- `dev/compose.yaml` Docker test servers, started by `scripts/dev-server.sh`
- `scripts/` new challenge, release PR, dev server, brand images, CI helpers in `scripts/ci/`

Any folder in `plugins/` or `mods/` with a `build.gradle.kts` is part of the build automatically. Don't edit `settings.gradle.kts` to add one.

## Stack

- Minecraft 26.4.1, Java 25, Gradle 9 with the Kotlin DSL
- Paper API (`io.papermc.paper:paper-api`). Commands use Paper's Brigadier API (`LifecycleEvents.COMMANDS`), not `plugin.yml` commands.
- Fabric Loader + Fabric API with Loom (`net.fabricmc.fabric-loom`). Minecraft 26.x is unobfuscated: use Mojang names, no mappings or remapping.
- Plugins run on Paper (and Purpur) only, not plain Spigot or Bukkit.

## Commands

```bash
./gradlew build                                   # build everything
./gradlew :plugins:<slug>:build                   # one challenge
./gradlew dist                                    # jars into build/dist/{plugins,mods}
scripts/dev-server.sh paper <slug>                # Docker test server (Docker Desktop), --fresh, stop
./gradlew :plugins:<slug>:runServer               # local Paper test server
./gradlew :mods:<slug>:runClient | runServer      # Fabric
./gradlew :plugins:<slug>:publishChallenge -PpublishDryRun   # what a release would upload
```

Test servers accept the EULA and op the name in `MC_OP` (`dev/.env`) automatically.

## Workflow rules

- `main` is protected. Work on a branch, open a PR, wait for the **Build** check, squash merge. Never push to `main`.
- The PR title becomes the commit message and a line in the release notes, so make it readable.
- Never create, move or delete tags. Release tags (`<slug>/v*`) are immutable.
- Don't change repo settings, rulesets, environments or secrets unless the user asks.
- Never commit secrets, `dev/.env`, `dev/data/`, `run/` folders or `branding-preview/`.

## New challenge

```bash
scripts/new-challenge.sh paper <slug> "Minecraft, but ..."
scripts/new-challenge.sh fabric <slug> "Minecraft, but ..."
```

This creates the folder, a README, a main class and (Paper) a `/challenge start|stop` command, and adds the challenge to the README table and the bug report form. Then:

- Write the rules in the challenge's `README.md`.
- Keep `/challenge start` and `/challenge stop` so every Paper challenge works the same in game.
- Put streamer-tweakable values (timers, radius, difficulty) in `config.yml`, not in code.
- `slug` is lowercase kebab-case. It is the folder name, project path and (with `_`) the Fabric mod id.

## Versions and releases

- Each challenge's version is `version = "x.y.z"` in its `build.gradle.kts`. `0.0.0` means "never released".
- **Merging a PR that changes that version releases the challenge.** `.github/workflows/auto-release.yml` tags `<slug>/v<version>` and runs `release.yml`, which publishes to GitHub Releases, Hangar, Modrinth and (mods) CurseForge.
- Only bump a version when the user wants a release. `scripts/release.sh <slug> <version>` opens that PR.
- A version with a dash (`1.0.0-beta.1`) is a pre-release (Hangar `Beta` channel).
- Platform project ids live in the challenge's `gradle.properties` (`hangar.id`, `modrinth.id`, `curseforge.id`). Blank means skip.
- Bump Minecraft, Paper or Fabric only in `gradle/libs.versions.toml`, then build and test in game.

## CI and security

- GitHub Actions must be pinned to a full commit SHA with the version in a comment. Only GitHub's own actions and `gradle/actions` are allowed.
- Publishing tokens (`MODRINTH_TOKEN`, `CURSEFORGE_TOKEN`, `HANGAR_API_KEY`) are secrets in the `release` environment. Never print them or move them elsewhere.
- Keep Gradle code configuration-cache safe: no `project` references inside task actions or lazy providers.

## Writing and branding

User-facing text (READMEs, platform pages, release notes, messages in game) follows StreamWizard's guides:

- Tone: [tone_of_voice.md](https://github.com/streamwizard/streamwizard/blob/staging/docs/tone_of_voice.md). Direct, specific, a bit funny. No em dashes. Sentence case headings. One emoji max. None of: leverage, synergy, powerful, seamless, cutting-edge, unlock, solution, robust, utilize, streamline.
- Visuals: [branding.md](https://github.com/streamwizard/streamwizard/blob/staging/docs/branding.md). Background `#0a0a0a`, accent Wizard purple `#9e7aff`, font Geist. Use the logo as is: no glow, recolouring of the file, or edits to the shape. Name is always "StreamWizard".
- Regenerate images with `GEIST_DIR=<fonts> python3 scripts/make-brand-images.py` (writes to `branding-preview/`), and show them to the user before uploading anywhere.
- Every public page ends with: "Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft."

## Talking to the user

- Keep replies short. Plain words, short sentences, a TLDR first.
- Show images, page text and bios to the user before publishing them on Hangar, Modrinth or CurseForge.
