## Summary

Automatic Day/Night PvP toggle and manager plugin for Minecraft servers. PvP is only enabled at night and disabled during the daytime, with per-world settings, dynamic customizable time cycles and schedule, sleep control, and WorldGuard support.

## Description

```markdown
# DayNightPvP

**An automatic day and night PvP plugin for Minecraft servers. Enable PvP at night, disable it during the day, and customize combat rules for each world.**

<p align="center">
  <a href="https://github.com/needkg/DayNightPvP/wiki"><b>Wiki</b></a> ·
  <a href="https://discord.gg/GCtT4wEXBu"><b>Discord</b></a> ·
  <a href="https://github.com/needkg/DayNightPvP"><b>Source code</b></a> ·
  <a href="https://github.com/needkg/DayNightPvP/issues"><b>Issues</b></a>
</p>

DayNightPvP is an automatic PvP management plugin for Minecraft survival, SMP and multiplayer servers. It controls when players can fight based on the in-game day and night cycle, without requiring administrators to manually enable or disable PvP.

Whether you want a night-only PvP survival experience, different combat rules for each world, or complete control over your server's PvP schedule, DayNightPvP provides a configurable solution.

**Requirements:**
- Minecraft 26.1 or newer
- Spigot, Paper or Purpur
- Java 25.

## ⚙️ Highly configurable

Type `/dnp` in-game to open an interactive chest GUI where you can manage the plugin's settings. All values are validated before being saved.

- **Server, world and profile settings:** configure PvP globally, customize individual worlds, or share settings through profiles.
- **Custom day and night durations:** define how long each phase lasts in real-world seconds.
- **Custom gameplay rules:** control sleeping behavior, death item retention, notifications and permission-based tiers.
- **Multi-language support:** English, Portuguese (Brazil), Spanish and Russian are included. You can also add your own translations.

See the [**Gallery**](https://modrinth.com/plugin/daynightpvp/gallery) for screenshots of the GUI, notifications and profile settings.

## ✨ Features

- **Automatic Day/Night PvP:** automatically enables PvP at night and disables it during the day. Each world can also have PvP always enabled or disabled.
- **Custom PvP schedules:** configure day and night durations independently for your server's gameplay.
- **Sleep management:** choose whether sleeping advances the night, configure the required number of sleeping players, and enable fast night skipping with a title displaying the time of day.
- **PvP notifications:** chat messages, titles, sounds, phase-change countdowns and a boss bar showing the remaining time.
- **Player protections:** new-player and respawn protection, plus claim protection against nighttime PvP.
- **Accurate combat detection:** melee attacks, arrows, potions, tamed pets and TNT are supported, with damage attributed to the actual attacker.
- **Partial Keep Inventory:** allow players to retain a percentage of their items when killed by another player. You can also configure money loss on death.
- **Permission-based tiers:** provide different gameplay perks for VIPs and other permission groups.
- **PvP leaderboard:** track player kills and deaths per world, weekly or across all time.
- **Temporary PvP control:** enable or disable combat in a specific world for a configurable duration.
- **Developer API and events:** integrate DayNightPvP with other Minecraft plugins.

## 🚀 Installation

1. Download the latest version from the **Versions** tab.
2. Place the downloaded JAR file in your server's `plugins` folder.
3. Start your server. DayNightPvP will generate its configuration files automatically.
4. Type `/dnp` in-game to configure the worlds that should follow the automatic day and night PvP cycle.

<details>
<summary><b>Commands</b></summary>

| Command | What it does |
|---|---|
| `/dnp` | Opens the menu (administrators), or shows the status of your current world |
| `/dnp help` | Lists the commands (administrators and the console) |
| `/dnp status [world]` | Shows the current phase, combat state and remaining time |
| `/dnp reload` | Reloads the configuration |
| `/dnp pvp <world> always\|never\|auto [duration]` | Forces combat on or off for a specified duration |
| `/dnp why [player]` | Explains why hits between players are allowed or blocked |
| `/dnp top [week\|all] [world]` | Displays the leaderboard |
| `/dnp top <player>` | Shows a player's kills and deaths |
| `/dnp ranking reset <week\|all> [world]` | Resets leaderboard results after confirmation |
| `/dnp ranking remove\|restore <player>` | Removes a player from the leaderboard or restores their ranking |

</details>

<details>
<summary><b>Permissions</b></summary>

| Permission | Default | What it does |
|---|---|---|
| `dnp.admin` | op | Opens the menu and allows access to all commands |
| `dnp.status` | everyone | Shows the status of the world the player is in |
| `dnp.top` | everyone | Allows access to the leaderboard |
| `dnp.bypass` | nobody | Can hit any player who is not immune or protected |
| `dnp.immune` | nobody | Cannot hit or be hit by other players |
| `dnp.losemoney.<1-100>` | nobody | Sets the percentage of money lost on death |
| `dnp.tier.<name>` | nobody, except operators | Applies a tier |

</details>

## 🔌 Integrations (all optional)

- **PlaceholderAPI:** display the current phase, combat state, remaining time and the leaderboard on scoreboards, tab lists or holograms.
- **WorldGuard:** the `allow-pvp-on-day` flag allows PvP in a region during the day.
- **GriefPrevention:** keep claims protected from PvP at night.
- **Vault:** handle money lost on death and paid to the killer.

If a dependency is missing, only the features that rely on it are disabled.

<details>
<summary><b>Placeholders</b></summary>

Replace `<N>` with a position from `1` to `10` and `<world>` with the name of a world. Leaderboard placeholders show `-` when there is nothing to show or the leaderboard is turned off.

| Placeholder | What it shows |
|---|---|
| `%dnp_pvp_status_current_world%` | Whether PvP is on or off in the world of the player |
| `%dnp_phase_current_world%` | The current phase in the world of the player |
| `%dnp_time_left_current_world%` | The time left in the current phase in the world of the player |
| `%dnp_pvp_status_world:<world>%` | Whether PvP is on or off in that world |
| `%dnp_phase_world:<world>%` | The current phase in that world |
| `%dnp_time_left_world:<world>%` | The time left in the current phase in that world |
| `%dnp_top_week_<N>_name%` | The player in that position of the week |
| `%dnp_top_week_<N>_kills%` | The kills of that player this week |
| `%dnp_top_all_<N>_name%` | The player in that position of all time |
| `%dnp_top_all_<N>_kills%` | The kills of that player of all time |
| `%dnp_stats_kills%` | The kills of the player who sees the text, all time |
| `%dnp_stats_deaths%` | The deaths of the player who sees the text, all time |
| `%dnp_stats_kills_week%` | The kills of the player who sees the text this week |

Add `_world:<world>` at the end of any leaderboard placeholder to count one world only, for example `%dnp_top_week_1_name_world:<world>%`. The `stats` placeholders need a player who sees the text, so they do not work on a hologram without a viewer.

</details>

## ❓ Frequently asked questions

**Does it work on Folia?**

No. DayNightPvP supports Spigot, Paper and Purpur only.

**Can PvP behave differently in each world?**

Yes. Each world can follow the day and night cycle, keep PvP always on, or keep it always off.

**Can I allow PvP in a specific area during the day?**

Yes. Use the WorldGuard `allow-pvp-on-day` flag.

## 📚 Documentation and support

- [Wiki](https://github.com/needkg/DayNightPvP/wiki): installation, settings, commands, placeholders and API documentation.
- [Upgrading from 1.x](https://github.com/needkg/DayNightPvP/wiki/Upgrading-from-1.x): settings from version 1.x are not automatically converted.
- [Source code and issues](https://github.com/needkg/DayNightPvP)
- [Discord](https://discord.gg/GCtT4wEXBu)

[<img src="https://bstats.org/signatures/bukkit/daynightpvp.svg">](https://bstats.org/plugin/bukkit/DayNightPvP/19067/)
```
