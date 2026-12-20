<p align="center">
  <img src=".github/assets/banner.png" alt="Minecraft, but... Paper plugins and Fabric mods by StreamWizard" width="100%">
</p>

<p align="center">
  <a href="https://github.com/streamwizard/minecraft-challenges/releases"><img src="https://img.shields.io/github/v/release/streamwizard/minecraft-challenges?include_prereleases&label=release&color=f5c518" alt="Latest release"></a>
  <img src="https://img.shields.io/badge/Minecraft-26.4.1-5fa23a" alt="Minecraft 26.4.1">
  <img src="https://img.shields.io/badge/Paper-plugins-2f6fde" alt="Paper plugins">
  <img src="https://img.shields.io/badge/Fabric-mods-c2a073" alt="Fabric mods">
  <a href="./LICENSE"><img src="https://img.shields.io/badge/License-MIT-blue.svg" alt="License: MIT"></a>
  <a href="https://discord.streamwizard.org"><img src="https://img.shields.io/badge/Discord-Join-5865F2?logo=discord&logoColor=white" alt="Discord"></a>
</p>

"Minecraft, but..." challenges you can play with your friends or on stream. Each one is a Paper plugin or a Fabric mod. Free and open source.

## About

**StreamWizard** makes open source tools for Twitch streamers: cloud OBS for IRL, overlays, clips, VOD clipping and analytics. And now Minecraft challenges too. Built for streamers, by streamers. Check it out at [streamwizard.org](https://streamwizard.org).

This repo is the Minecraft side of StreamWizard. Every "Minecraft, but..." challenge we build lives here, ready to drop on your own server. They're made for streams: rules you can explain to chat in one sentence, a start and stop command, and settings you can tweak in one file.

## Challenges

<!-- challenges:start (scripts/new-challenge.sh adds rows here) -->
| Challenge | Type | Status | Download |
|---|---|---|---|
| [Minecraft, but every minute only blocks with a random letter survive](plugins/random-letter-blocks) | Paper plugin | ✅ Released | [Releases](https://github.com/streamwizard/minecraft-challenges/releases?q=random-letter-blocks&expanded=true) |
| [Minecraft, but every block flips gravity](mods/gravity-flip) | Fabric mod | 🚧 In progress | [Releases](https://github.com/streamwizard/minecraft-challenges/releases?q=gravity-flip&expanded=true) |
<!-- challenges:end -->

Click a challenge for its rules, commands and settings.

Have an idea for a challenge? Open a ticket in our [Discord](https://discord.streamwizard.org).

## Download

Get a challenge from the **Download** link in the table, or from:

- [GitHub releases](https://github.com/streamwizard/minecraft-challenges/releases)
- [Hangar](https://hangar.papermc.io/streamwizard) (plugins)
- [Modrinth](https://modrinth.com/organization/streamwizard) (plugins and mods)
- [CurseForge](https://www.curseforge.com/minecraft) (mods)

All challenges need **Minecraft 26.4.1**.

## Install

**Paper plugin** (most challenges)

1. Run a [Paper](https://papermc.io/downloads/paper) or [Purpur](https://purpurmc.org/) server.
2. Put the jar in the server's `plugins/` folder and restart.
3. Players join with a normal Minecraft client. No mods needed.

**Fabric mod**

1. Install [Fabric](https://fabricmc.net/use/installer/).
2. Put the jar in your `mods/` folder, together with [Fabric API](https://modrinth.com/mod/fabric-api).

## Play

Paper challenges all work the same way:

| Command | Does |
|---|---|
| `/challenge start` | Start the challenge |
| `/challenge stop` | Stop it |

You need op (or the `challenge.admin` permission) to use them. Settings like timers and radius are in the plugin's `config.yml`.

## Support and ideas

Questions, problems or a challenge idea? Open a ticket in our [Discord](https://discord.streamwizard.org): click **Create ticket** in the support channel, or type `/ticket new`. We reply there.

Prefer GitHub? [Report a bug](https://github.com/streamwizard/minecraft-challenges/issues/new?template=bug_report.yml) or [suggest a challenge](https://github.com/streamwizard/minecraft-challenges/issues/new?template=challenge_idea.yml) as an issue.

## Contributing

Want to build a challenge or fix something? See [CONTRIBUTING.md](CONTRIBUTING.md).

## License

[MIT](LICENSE) © StreamWizard

<sub>NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.</sub>
