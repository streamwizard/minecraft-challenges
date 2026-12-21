// Code every Fabric challenge shares: the /challenge command, settings with buttons, the JSON
// config and the welcome message. challenge.fabric-mod nests it in each challenge's jar.
//
// It's a small Fabric mod of its own, so with two challenges installed Fabric loads it once,
// the newest version. Bump the version below on every change here.
plugins {
    id("challenge.fabric-base")
}

version = "1.0.0"
base.archivesName = "streamwizard-challenges"
