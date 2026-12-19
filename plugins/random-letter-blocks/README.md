# Minecraft, but every minute only blocks with a random letter survive

**Type:** Paper plugin · **Folder:** `plugins/random-letter-blocks`

**Download:** [releases](https://github.com/streamwizard/minecraft-challenges/releases?q=random-letter-blocks&expanded=true)

## Challenge rules

Every minute a random letter (A–Z) is picked. When the timer runs out, every block
that doesn't match the letter disappears.

**Status:** scaffold only, logic not built yet.

Open decisions:
- Match rule: block name *starts with* the letter, or *contains* it? (maybe configurable)
- Radius: chunks around each player, or a fixed radius?
- Which name: `minecraft:` id (`oak_log`) or display name (`Oak Log`)?

## Commands

| Command | What it does |
|---|---|
| `/challenge start` | Start the challenge |
| `/challenge stop` | Stop the challenge |

## Config

See [`config.yml`](src/main/resources/config.yml).

## Test locally

```bash
./gradlew :plugins:random-letter-blocks:runServer
```
