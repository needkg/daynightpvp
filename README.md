<div align="center">

![DayNightPvP Logo](https://www.spigotmc.org/data/resource_icons/102/102250.jpg?1653715145)

# DayNightPvP

**Dynamic PvP for your Minecraft server: on at night, off by day.**

[![Build](https://github.com/needkg/DayNightPvP/actions/workflows/gradle.yml/badge.svg)](https://github.com/needkg/DayNightPvP/actions/workflows/gradle.yml)
[![License: GPL v3](https://img.shields.io/github/license/needkg/DayNightPvP)](LICENSE)
[![Modrinth downloads](https://img.shields.io/modrinth/dt/daynightpvp?logo=modrinth&label=Modrinth)](https://modrinth.com/plugin/daynightpvp)
[![Spigot downloads](https://img.shields.io/spiget/downloads/102250?label=Spigot)](https://www.spigotmc.org/resources/daynightpvp-dynamic-pvp-for-day-night.102250/)

[Spigot](https://www.spigotmc.org/resources/daynightpvp-dynamic-pvp-for-day-night.102250/) |
[Modrinth](https://modrinth.com/plugin/daynightpvp) |
[Wiki](https://github.com/needkg/DayNightPvP/wiki) |
[Discord](https://discord.gg/GCtT4wEXBu)

</div>

DayNightPvP turns PvP on and off by itself as the in-game clock moves between day and night, per world. Players are told when the phase changes, and a set of protections keeps new and respawning players out of trouble.

**Requirements:** Minecraft 26.1 or newer, Spigot or Paper, Java 25. Folia is not supported.

## Features

- **Chest menu:** administrators type `/dnp` in the game and manage worlds, profiles, tiers and the language by clicking.
- **Automatic PvP** per world: following day and night, always on or always off.
- **Custom day length:** make day and night last any number of real seconds.
- **Sleeping:** choose whether sleeping makes the night pass, how many players must be asleep, and whether the night passes quickly under a title that shows the time of day.
- **Notifications:** chat, title, sound, a countdown before the phase changes, and a boss bar with the time left.
- **Protections:** new-player and respawn protection, and claims protected from PvP at night.
- **Damage rules** that cover melee, projectiles, potions, tamed pets and TNT, and resolve each hit to the real attacker.
- **Partial keep** of items when killed by a player, and **money loss** on death.
- **Tiers:** perks for VIPs and other groups.
- **Leaderboard** of kills and deaths, by world, by week and for all time.
- **Temporary combat changes** with `/dnp pvp`, and a live monitor of why each hit between players was blocked or allowed with `/dnp why`.
- **Public API and events** for other plugins.

## Quick start

1. Put the jar in your `plugins` folder and start the server.
2. In the game, type `/dnp` as an administrator.
3. Open **Worlds**, choose **Add a world** and pick the world. PvP now follows its clock.

## Documentation

Everything else is in the [wiki](https://github.com/needkg/DayNightPvP/wiki).

| Page | What you find there |
|---|---|
| [Getting Started](https://github.com/needkg/DayNightPvP/wiki/Getting-Started) | Install the plugin and manage your first world |
| [Menu](https://github.com/needkg/DayNightPvP/wiki/Menu) | Change every setting by clicking |
| [Configuration](https://github.com/needkg/DayNightPvP/wiki/Configuration) and [Settings Reference](https://github.com/needkg/DayNightPvP/wiki/Settings-Reference) | The files, how a value is chosen, and every setting |
| [Sleeping](https://github.com/needkg/DayNightPvP/wiki/Sleeping), [Tiers](https://github.com/needkg/DayNightPvP/wiki/Tiers) and [Leaderboard](https://github.com/needkg/DayNightPvP/wiki/Leaderboard) | How each feature works |
| [Commands](https://github.com/needkg/DayNightPvP/wiki/Commands) and [Permissions](https://github.com/needkg/DayNightPvP/wiki/Permissions) | Who can do what |
| [PlaceholderAPI](https://github.com/needkg/DayNightPvP/wiki/PlaceholderAPI), [WorldGuard](https://github.com/needkg/DayNightPvP/wiki/WorldGuard) and [Integrations](https://github.com/needkg/DayNightPvP/wiki/Integrations) | Other plugins, all optional |
| [Developer API](https://github.com/needkg/DayNightPvP/wiki/Developer-API) | For plugins that need the phase of a world |
| [Upgrading from 1.x](https://github.com/needkg/DayNightPvP/wiki/Upgrading-from-1.x) | The 1.x settings are not converted; here is where each one went |

## Building

```
./gradlew build     # needs JDK 25; the plugin jar is build/libs/DayNightPvP-<version>.jar
```

Install only that jar, never the one that ends in `-plain.jar`. The 1.x code lives on the `1.x` branch and only receives fixes.

## Metrics

DayNightPvP sends anonymous usage statistics to [bStats](https://bstats.org/plugin/bukkit/DayNightPvP/19067/). Besides the data bStats collects for every plugin, it reports only how many worlds are managed, how many worlds use each combat mode, which features are turned on in at least one world, how many tiers exist, whether the language is one of the bundled ones, and which of WorldGuard, GriefPrevention, Vault and PlaceholderAPI are running. It never sends names of worlds, profiles, tiers or players. To turn it off, set `enabled` to `false` in `plugins/bStats/config.yml`.

[<img src="https://bstats.org/signatures/bukkit/daynightpvp.svg">](https://bstats.org/plugin/bukkit/DayNightPvP/19067/)

## Support

Questions or suggestions? Join the [Discord](https://discord.gg/GCtT4wEXBu) or open an [issue](https://github.com/needkg/DayNightPvP/issues).

## License

[GNU General Public License v3.0](LICENSE)
