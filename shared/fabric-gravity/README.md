# StreamWizard Gravity (shared/fabric-gravity)

Gravity in any direction for players, as a small Fabric library mod. A challenge nests it in its
jar (jar-in-jar), see `mods/gravity-flip/build.gradle.kts`:

```kotlin
dependencies {
    implementation(project(":shared:fabric-gravity"))
    include(project(":shared:fabric-gravity"))
}
```

Add `"streamwizard_gravity": ">=1.0.0"` to the mod's `depends` in `fabric.mod.json`.

## Use it

```java
Gravity.set(player, Direction.UP);   // turn a player, keeps them in place
Gravity.of(player);                  // which way they fall now
```

`/gravity <direction> [players]` is a test command for ops. Gravity is saved with the player and
cleared on death. With gravity up, 64 blocks over the build limit is a void, like 64 blocks under the world.

## How it works

Each player has a gravity direction (`Gravity.java`, a synced Fabric attachment). The mixins turn
world vectors into the player's local space, where "down" is -Y again, run the normal Minecraft
rule there and turn the result back (`GravityMath.java`). Only players have turned gravity.

Water and lava run vanilla code with the speed held in local space (`LocalSpeed.java`). On the
client, the camera and model swing smoothly to a new gravity (`client/GravityTurn.java`).

Inspired by Gravity Changer (MIT): https://github.com/NightEpiphany/gravity-changer-1.21.1

Not done yet: elytra, boats and horses, portals, knockback along your own up.

## Changing it

Fabric loads one copy when two mods nest it: the newest version. Bump `version` in
`build.gradle.kts` on every change, and keep old methods working.
