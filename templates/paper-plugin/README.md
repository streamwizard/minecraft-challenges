# __TITLE__

**Type:** Paper plugin · **Folder:** `plugins/__SLUG__`

**Download:** [releases](https://github.com/streamwizard/minecraft-challenges/releases?q=__SLUG__&expanded=true)

<!-- Everything between page:start and page:end is also the Modrinth and Hangar page. Releases update it. -->
<!-- page:start -->
## Install

1. Run a [Paper](https://papermc.io/downloads/paper) or [Purpur](https://purpurmc.org/) server.
2. Put the jar in the server's `plugins/` folder and restart.
3. Players join with a normal Minecraft client. No mods needed.

## Challenge rules

_Describe the challenge here._

## Commands

| Command | What it does |
|---|---|
| `/challenge start` | Start the challenge |
| `/challenge stop` | Stop the challenge |
| `/challenge set [category] [setting] [value]` | Change settings in game. Saves to `config.yml`, works right away |
| `/challenge reset game` | Start the game over. Keeps the world |
| `/challenge reset world` | Delete the world and restart the server for a fresh one. Other worlds (like a lobby) are kept. Asks you to confirm |
| `/challenge intro` | Show the welcome message again |
| `/challenge help` | Show all commands. `/challenge` on its own does the same |

All need the `challenge.admin` permission (ops have it). Press Tab at every word: each suggestion has a tooltip.

## Settings

Change them in game with `/challenge set`, or edit [`config.yml`](src/main/resources/config.yml).

| Setting | Default | What it does | `config.yml` key |
|---|---|---|---|
| `game seconds` | `60` | Seconds between events | `seconds` |
| `general intro` | `on` | Welcome message for ops: the rules on their first join, start buttons on every join | `intro` |
| `respawn enabled` | `on` | Respawn on solid ground, not above a hole | `safe-respawn.enabled` |
| `respawn search-radius` | `256` | How far to look for land, in blocks. The nearest land wins | `safe-respawn.search-radius` |

<!-- page:end -->

## Test locally

```bash
scripts/dev-server.sh paper __SLUG__
```
