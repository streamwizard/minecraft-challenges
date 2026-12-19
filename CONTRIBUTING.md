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

- One challenge per folder. Shared code goes in `build-logic/` (build config), not copied between challenges.
- Minecraft, Paper and Fabric versions live only in `gradle/libs.versions.toml`. Don't hardcode versions in a challenge.
- Paper challenges use `/challenge start` and `/challenge stop`, so they all feel the same in game.
- Keep `config.yml` options for anything a streamer might want to tweak (timers, radius, difficulty).

## Pull requests

`main` is protected: every change goes through a pull request, the **Build** check must pass, and PRs are squash-merged (the PR title becomes the commit message and shows up in release notes, so make it readable).

## Releases

Merging a PR that changes a challenge's `version` releases it. Nothing else releases.

```bash
scripts/release.sh <slug> <new-version>   # opens that PR for you
```

- New challenges start at `0.0.0`, which means "not released yet". Pick the first real version (`0.1.0`, `1.0.0`) when it's ready.
- After the merge, the Auto release workflow tags `<slug>/v<version>` and runs Release. Watch it under Actions.
- Release tags can't be moved or deleted, so a bad release is fixed with a new version, not by retagging. If a release run fails after tagging, re-run the failed jobs.

## Publishing to Hangar, Modrinth and CurseForge

Every release goes to GitHub. It also goes to these platforms when the challenge has a project there:

| Type | Platforms |
|---|---|
| Paper plugin | Hangar, Modrinth |
| Fabric mod | Modrinth, CurseForge |

To turn a platform on for a challenge:

1. Create the project on the platform, under the StreamWizard organization (Modrinth: `streamwizard`, Hangar: `streamwizard`). CurseForge has no organizations, so it goes on the StreamWizard account. Use the challenge's `assets/icon.png` and `assets/gallery.png`.
2. Put its id in the challenge's `gradle.properties` (`hangar.id`, `modrinth.id`, `curseforge.id`) and merge that in a PR.

A blank id means that platform is skipped. Hangar pre-releases (`1.2.0-beta.1`) go to a `Beta` channel, so create that channel on the Hangar project first.

The release workflow's `platforms` job uploads the exact jar and notes from the GitHub release. API tokens are secrets in the `release` environment, which only `<challenge>/v*` tags can use:

| Secret | Platform | Notes |
|---|---|---|
| `MODRINTH_TOKEN` | Modrinth | Personal access token: create versions, read projects/versions/user/orgs. Expires 2027-12-19. |
| `CURSEFORGE_TOKEN` | CurseForge | Author API token from legacy.curseforge.com/account/api-tokens |
| `HANGAR_API_KEY` | Hangar | API key with "create version" permission |

Check what would be uploaded without uploading anything:

```bash
./gradlew :plugins:<slug>:publishChallenge -PpublishDryRun
```

(Hangar has no dry run, so it's skipped unless its id is set.)

