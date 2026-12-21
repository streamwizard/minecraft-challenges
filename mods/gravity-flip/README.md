# Minecraft, but every block flips gravity

**Type:** Fabric mod · **Folder:** `mods/gravity-flip` · **Mod id:** `gravity_flip`

**Download:** [releases](https://github.com/streamwizard/minecraft-challenges/releases?q=gravity-flip&expanded=true)

<!-- Everything between page:start and page:end is also the Modrinth and Hangar page. Releases update it. -->
<!-- page:start -->
## Install

1. Install [Fabric](https://fabricmc.net/use/installer/).
2. Put the jar in your `mods/` folder, together with [Fabric API](https://modrinth.com/mod/fabric-api).

Every player needs the mod, and so does the server.

## Challenge rules

- Every block you break flips your gravity to a new direction: up, down, north, south, east or west.
- Walls become floors. The sky becomes a pit. Your screen turns with you.
- Beat the Ender Dragon to win.
- Die and you respawn with normal gravity.
- Fall too far without landing (256 blocks, or 64 blocks past the top of the world) and the void gets you, like falling under the world.

Ops get a welcome message with the rules the first time they join, and a line with Start, Settings and All commands buttons every time after that.

A big title shows your new direction. Each player has their own gravity, and everyone sees each other standing on walls and ceilings. Spectators are left alone.

## Commands

| Command | What it does |
|---|---|
| `/challenge start` | Start the challenge |
| `/challenge stop` | Stop the challenge. Everyone's gravity goes back to normal |
| `/challenge set [category] [setting] [value]` | Change settings, see below |
| `/challenge reset` | Start the game over. Everyone's gravity goes back to normal first |
| `/challenge intro` | Show the welcome message again |
| `/challenge help` | Show all commands. `/challenge` on its own does the same |
| `/flip [players] [direction]` | Test: flip gravity now, with title and sound. `/flip`, `/flip north`, `/flip Steve up`, `/flip @a random`. Works without starting |
| `/flip reset [players]` | Test: back to normal gravity |
| `/gravity <direction> [players]` | Set gravity by hand, without title or sound |

Ops only. Press Tab at every word: `/challenge` suggestions have a tooltip that says what they do.

The challenge keeps running after a restart until you stop it.

## Settings

Change settings in game with `/challenge set <category> <setting> <value>`. They save right away and work mid-challenge.

```
/challenge set flip chance 50
/challenge set flip directions north,south,east,west
/challenge set damage fall off
```

`/challenge set` lists the categories, `/challenge set flip` lists its settings. Click one to fill it in.

| Category | Setting | Default | What it does |
|---|---|---|---|
| `flip` | `chance` | `100` | Chance in percent that breaking a block flips your gravity |
| `flip` | `cooldown` | `0` | Seconds after a flip before your gravity can flip again |
| `flip` | `directions` | all six | Directions gravity can flip to, comma separated |
| `damage` | `fall` | `on` | Fall damage |
| `damage` | `void` | `256` | Fall this many blocks without landing and the void gets you. `off` lets you fall forever |
| `effects` | `title` | `on` | Big title with the new direction |
| `effects` | `sound` | `on` | Sound on a flip |
| `general` | `intro` | `on` | Welcome message for ops: the rules on their first join, start buttons on every join |

You can also edit `config/gravity_flip.json` by hand. It is read again on `/challenge start` and `/challenge set`.

<!-- page:end -->

## Test locally

```bash
scripts/dev-server.sh fabric gravity-flip   # Docker test server on localhost
./gradlew :mods:gravity-flip:runClient
./gradlew :mods:gravity-flip:runServer
```

## How it's built (dev notes)

This mod only has the rules (`GravityFlip.java`, `FlipGame.java`). The rest is shared and nested in the jar:

- `shared/fabric`: the `/challenge` command, settings, config and welcome message.
- `shared/fabric-gravity`: gravity in any direction, with the camera and player model. See its README.

Settings defaults are in `src/main/resources/config.json`.
