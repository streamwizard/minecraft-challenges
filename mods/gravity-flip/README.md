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

Every block you break turns your gravity to a new direction: up, down, north, south, east or west.
Walls become floors, the sky becomes a pit. Beat the Ender Dragon without falling to your death.

When you die, you respawn with normal gravity.

<!-- page:end -->

## Test locally

```bash
./gradlew :mods:gravity-flip:runClient
./gradlew :mods:gravity-flip:runServer
```

In game, `/gravity <direction> [players]` (ops only) turns gravity by hand.

## How gravity works (dev notes)

Each player has a gravity direction (`gravity/Gravity.java`, a synced Fabric attachment).
The mixins turn world vectors into the player's local space, where "down" is -Y again, run the
normal Minecraft rule there and turn the result back (`gravity/GravityMath.java`).
Only players have turned gravity.

Inspired by Gravity Changer (MIT): https://github.com/NightEpiphany/gravity-changer-1.21.1

Water and lava run vanilla code with the speed held in local space (`gravity/LocalSpeed.java`).
On the client, the camera and model swing smoothly to a new gravity (`client/GravityTurn.java`).

Not done yet: the challenge itself (flip on block break), elytra, boats and horses, portals.
