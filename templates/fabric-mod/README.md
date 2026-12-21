# __TITLE__

**Type:** Fabric mod · **Folder:** `mods/__SLUG__` · **Mod id:** `__MODID__`

**Download:** [releases](https://github.com/streamwizard/minecraft-challenges/releases?q=__SLUG__&expanded=true)

<!-- Everything between page:start and page:end is also the Modrinth and Hangar page. Releases update it. -->
<!-- page:start -->
## Install

1. Install [Fabric](https://fabricmc.net/use/installer/).
2. Put the jar in your `mods/` folder, together with [Fabric API](https://modrinth.com/mod/fabric-api).

## Challenge rules

_Describe the challenge here._

## Commands

Ops only. Press Tab while typing to see what each word does.

| Command | What it does |
|---|---|
| `/challenge start` | Start the challenge |
| `/challenge stop` | Stop the challenge |
| `/challenge set` | Change settings in game |
| `/challenge reset` | Start the game over |
| `/challenge help` | Show all commands |

<!-- page:end -->

## Test locally

```bash
scripts/dev-server.sh fabric __SLUG__
./gradlew :mods:__SLUG__:runClient
./gradlew :mods:__SLUG__:runServer
```

Settings are saved in `config/__MODID__.json`. The defaults are in `src/main/resources/config.json`.
