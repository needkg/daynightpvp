## Summary

PvP that turns on at night and off by day, in each world you choose. Manage everything from a chest menu, with protection for new players, control over sleeping, tiers and a leaderboard.

## Description

```markdown
# DayNightPvP

**PvP that turns on at night and off by day, in each world you choose.**

DayNightPvP follows the in-game clock: players can fight at night and are safe by day. Everyone is told when the phase changes, and new and respawning players are protected. Administrators change every setting from a chest menu, without editing files.

**Requirements:** Minecraft 26.1 or newer, Spigot or Paper, Java 25. Folia is not supported. Looking for an older version? The 1.x versions remain available in the version list.

## Features

- **Chest menu:** type `/dnp` in the game to manage worlds, profiles, tiers and the language by clicking. Every value is checked before it is saved.
- **Automatic PvP** for each world: following day and night, always on, or always off.
- **Custom day length:** make day and night last any number of real seconds.
- **Sleeping:** choose whether sleeping makes the night pass, how many players must be asleep, and whether the night passes quickly under a title that shows the time of day.
- **Notifications:** chat, title, sound, a countdown before the phase changes, and a boss bar with the time left.
- **Protections:** new-player and respawn protection, and claims that stay safe from PvP at night.
- **Fair damage rules:** melee, arrows, potions, tamed pets and TNT all count, and each hit is credited to the real attacker.
- **Partial keep:** players keep a percentage of their items when killed by another player, and can lose money on death.
- **Tiers:** perks for VIPs and other groups.
- **Leaderboard** of kills and deaths, by world, by week and for all time.
- **Temporary combat changes:** turn combat on or off in one world for a chosen time.
- **Developer API and events** for other plugins.

## Commands

| Command | What it does |
|---|---|
| `/dnp` | Opens the menu (administrators), or shows the status of your world |
| `/dnp status [world]` | Phase, combat state and time left |
| `/dnp reload` | Reads the configuration again |
| `/dnp pvp <world> always\|never\|auto [duration]` | Forces combat on or off for a while |
| `/dnp why [player]` | Shows why each hit between players was blocked or allowed |
| `/dnp top [week\|all] [world]` | The leaderboard |
| `/dnp top <player>` | Kills and deaths of a player |
| `/dnp ranking reset <week\|all> [world]` | Deletes leaderboard results, after you click to confirm |
| `/dnp ranking remove\|restore <player>` | Removes a player from the leaderboard, or counts them again |

## Permissions

| Permission | Default | What it does |
|---|---|---|
| `dnp.admin` | op | Opens the menu and allows every command |
| `dnp.status` | everyone | Shows the status of the world the player is in |
| `dnp.top` | everyone | Shows the leaderboard |
| `dnp.bypass` | nobody | Can hit any player who is not immune or protected |
| `dnp.immune` | nobody | Cannot hit or be hit |
| `dnp.losemoney.<1-100>` | nobody | Percent of money lost on death |
| `dnp.tier.<name>` | nobody, except operators | Applies a tier |

## Works with (all optional)

- **PlaceholderAPI:** show the phase, the combat state and the time left on a scoreboard or a tab list.
- **WorldGuard:** the flag `allow-pvp-on-day` allows PvP in a region during the day.
- **GriefPrevention:** keep claims safe from PvP at night.
- **Vault:** money lost on death, paid to the killer.

If one of them is missing, only that feature turns off.

## Documentation and support

- [Wiki](https://github.com/needkg/DayNightPvP/wiki): installation, every setting, commands, placeholders and the API
- [Upgrading from 1.x](https://github.com/needkg/DayNightPvP/wiki/Upgrading-from-1.x): the 1.x settings are not converted
- [Source code and issues](https://github.com/needkg/DayNightPvP)
- [Discord](https://discord.gg/GCtT4wEXBu)

[<img src="https://bstats.org/signatures/bukkit/daynightpvp.svg">](https://bstats.org/plugin/bukkit/DayNightPvP/19067/)
```

## Project settings to change on Modrinth

| Field | Today | Change to |
|---|---|---|
| Issues link | `github.com/CallVDois/DayNightPvP/issues` | `https://github.com/needkg/DayNightPvP/issues` |
| Wiki link | empty | `https://github.com/needkg/DayNightPvP/wiki` |
| License | GPL-3.0-only | No change: it already matches the `LICENSE` file and the README |
| Gallery | no images | Screenshots of the chest menu, the phase title and the boss bar; the first one featured |
| Game versions | up to 1.21.4 | The 2.0 file must list 26.1 and newer, and no older version |
| Loaders | bukkit, paper, purpur, spigot | `spigot` and `paper`; add `bukkit` only if you want it listed; `purpur` has not been tested |
