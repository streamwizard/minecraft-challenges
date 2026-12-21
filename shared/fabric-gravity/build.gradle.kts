// Gravity in any direction for players: movement, collision, camera and player model.
// A mod opts in by nesting it (see mods/gravity-flip/build.gradle.kts). Turn a player with
// Gravity.set(player, direction); /gravity <direction> is a test command for ops.
//
// It's a small Fabric mod of its own, so with two mods that use it, Fabric loads it once
// (the newest version) and the mixins apply once. Bump the version below on every change here.
plugins {
    id("challenge.fabric-base")
}

version = "1.1.0"
base.archivesName = "streamwizard-gravity"
