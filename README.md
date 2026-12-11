# DayNightPvP

<div align="center">

![DayNightPvP Logo](https://www.spigotmc.org/data/resource_icons/102/102250.jpg?1653715145)

**Dynamic PvP for your Minecraft server: on at night, off by day.**

[Spigot](https://www.spigotmc.org/resources/daynightpvp-dynamic-pvp-for-day-night.102250/) |
[Modrinth](https://modrinth.com/plugin/daynightpvp) |
[Discord](https://discord.gg/GCtT4wEXBu)

</div>

## Description

DayNightPvP turns PvP on and off by itself as the in-game clock moves between day and night, per world. Players are told when the phase changes, and a set of protections keeps new and respawning players out of trouble.

**Requirements:** Minecraft 26.1 or newer, Spigot or Paper, Java 25. Folia is not supported.

## Features

- **Chest menu**: administrators type `/dnp` in the game and manage worlds, profiles, ranks and the language by clicking, with every value checked before it is saved.
- **Automatic PvP** per world: `cycle` (day/night), `always` or `never`.
- **Custom day length**: make day and night last any number of real seconds.
- **Worlds without a clock**: the Nether and similar worlds can follow another world's phase.
- **Profiles**: shared settings live in `profiles/<name>.yml`; each world has its own `worlds/<world>.yml` that only lists what differs.
- **Notifications**: chat, title, sound, a countdown before the phase changes, and a boss bar with the time left.
- **Automatic difficulty** for day and night.
- **Protections**: new-player and respawn protection.
- **Damage rules** cover melee, projectiles, splash and lingering potions, tamed pets and TNT. Hits resolve to the real attacker.
- **Partial keep** when killed by a player: a percentage of hotbar, inventory, armor and offhand items, plus **money loss** on death (Vault).
- **Ranks**: perks for VIPs and other groups, set in `ranks/<name>.yml` and given by a permission.
- **Leaderboard**: kills and deaths between players, for each world and for all worlds, by week and for all time, stored in SQLite or MySQL/MariaDB. A kill of the same player by the same killer inside a configurable number of minutes does not count again.
- **Temporary combat changes**: force combat on or off in one world for a chosen time with `/dnp pvp`; players of that world are told when it starts and ends.
- **Blocked-hit monitor**: `/dnp why` shows administrators, live, why each hit between players was blocked, including hits blocked by other plugins.
- **Public API and events** for other plugins.
- **From 1.x**: the old `config.yml` and `lang/` are moved to `backup-1.x/` on first start and 2.0 creates its own files. The layout changed, so copy your settings over by hand (the key table is in [CHANGELOG.md](CHANGELOG.md)).

## Integrations (all optional)

| Plugin | What it adds |
|---|---|
| PlaceholderAPI | Placeholders (below) |
| GriefPrevention | Claims are protected from PvP at night (`protection.allow-pvp-in-claims: false`) |
| Vault / VaultUnlocked | Money lost on death, paid to the killer |
| WorldGuard | Flag `allow-pvp-on-day` enables PvP in a region during the day |

If an integration is missing or fails to load, only that feature turns off and the log says why.

## Configuration

```
plugins/DayNightPvP/
  config.yml            language, update checker, leaderboard and database
  profiles/default.yml  reusable settings (create more profiles as you like)
  worlds/<world>.yml    one file per managed world; the file existing = world managed
  ranks/<name>.yml      perks for players holding dnp.rank.<name> (an example vip.yml is created whenever the ranks/ folder is missing)
  lang/<code>.yml       messages (en-US, pt-BR; add your own)
  data/state.yml        internal; restores game rules when custom day length is turned off
  data/dnp.db           the leaderboard, when it uses SQLite
```

A world file picks a profile and overrides only what it needs:

```yaml
profile: default
time:
  night-starts-at: 13000
notify:
  boss-bar:
    enabled: true
```

You can edit these files by hand and run `/dnp reload`, or change worlds, profiles, ranks and the language in the [menu](#menu). Resolution order for every setting: world file, then profile, then the built-in default. Invalid values fall back to the next level and log the file, path and valid range; the plugin never disables itself over a bad config. Messages use `&` color codes and `&#RRGGBB` hex colors. Sounds are registry keys such as `minecraft:entity.ghast.ambient` (see [docs/sounds.md](docs/sounds.md)).

Order in which each hit is checked (the first rule that decides wins): attacker immune, victim immune, victim protected, attacker bypass, WorldGuard day flag, world phase, GriefPrevention claim.

## Ranks

A rank overrides a few per-player settings for whoever holds the permission `dnp.rank.<name>` (give it to a group in your permissions plugin). The file name of a rank must be in lowercase, for example `ranks/vip.yml`: a file such as `VIP.yml` is ignored and a warning in the server log asks you to rename it. You can also create and change ranks in the [menu](#menu). Only `pvp.keep.*` (including `pvp.keep.split-stacks`) and `protection.respawn-seconds` can be set in a rank; the rank with the highest `priority` wins as a whole, and anything it leaves out falls back to the world. Resolution: rank, then world file, profile and default. `ranks.enabled: false` turns ranks off in a world.

```yaml
# ranks/vip.yml
priority: 10
pvp:
  keep:
    hotbar: 100     # percent of stacks kept
    inventory: 50
    armor: 100
    offhand: 100
    split-stacks: true   # apply the percent to the items inside each stack
protection:
  respawn-seconds: 30
```

With every `pvp.keep.*` at 0 (the default) a death works as in vanilla. If the server or another plugin already keeps the whole inventory, partial keep does nothing. Items with Curse of Vanishing that are kept stay in the inventory. Each slice keeps that percentage of its stacks, chosen at random (so a lone stack, such as the offhand, is kept at 50% or more and lost below that; use `split-stacks` for real probabilities); by default a stack is kept or lost whole. With `pvp.keep.split-stacks: true` the percent applies to the items inside each stack instead: 75% of a stack of 64 keeps 48 and drops 16, and a single item (a sword) is kept with that chance.

## Leaderboard

It is on by default and stores its results in SQLite, which needs no setup. To change the database or turn the leaderboard off, edit `config.yml` and type `/dnp reload`.

```yaml
ranking:
  enabled: true        # false turns the leaderboard off
  timezone: UTC        # decides when a week starts (Monday)
  retention-weeks: 12  # weekly results older than this are deleted
database:
  type: sqlite         # sqlite (the file data/dnp.db), mysql or mariadb
  host: localhost      # the next lines are used only by mysql and mariadb
  port: 3306
  name: daynightpvp
  user: root
  password: ""
  table-prefix: dnp_
```

- Only a player killing another player in a managed world counts, at any time of day. Falls, lava and mobs do not.
- The same killer killing the same player again within `ranking.repeat-kill-minutes` minutes (profile setting, default 10, `0` counts everything) counts neither as a kill nor as a death.
- Every result is stored with its world, so the leaderboard of one world and the one of all worlds both work.
- If the database cannot be reached, only the leaderboard stops; the rest of the plugin keeps working and the log says why.
- The SQLite and MySQL drivers come with Spigot and Paper, so nothing is downloaded.

## Commands

Settings are changed in the [menu](#menu). The commands below are for information, for temporary changes and for the leaderboard, and they also work from the console where noted.

| Command | Who can use it | What it does |
|---|---|---|
| `/dnp` | Administrators (`dnp.admin`) in the game | Opens the menu |
| `/dnp` | The console | Shows the help |
| `/dnp` | Other players who have `dnp.status` | Shows the status of the world they are in |
| `/dnp help` | Administrators and the console | Lists the commands |
| `/dnp status [world]` | Administrators and the console | Shows the phase, the combat state and the time left of every managed world, or of the world you name |
| `/dnp status` | Other players who have `dnp.status` | Shows the status of the world they are in; a world name typed after it is ignored |
| `/dnp reload` | Administrators and the console | Reads the configuration, profiles, worlds, ranks and language files again, and creates the default files that were deleted |
| `/dnp pvp <world> always\|never\|auto [duration]` | Administrators and the console | Forces combat on or off in one world, or gives the world back to its normal rule with `auto`. The duration is written like `30m`, `2h` or `1h30m`, from one minute to seven days; without one the change lasts until `auto` or a restart. Players of the world are told when it starts and ends. Worlds that follow another world's time keep their own rule |
| `/dnp why [player]` | Administrators in the game | Turns on or off a monitor that shows in your chat the reason why each hit between players was blocked. A player name shows only the hits of that player |
| `/dnp top [week\|all] [world]` | Administrators and players who have `dnp.top` | Shows the ten best players of the leaderboard, for this week or all time, in every world or in the world you name |
| `/dnp stats <player>` | Administrators and the console | Shows the kills and deaths of a player in each world and in total |
| `/dnp ranking reset <week\|all> [world] [confirm]` | Administrators and the console | Deletes the results of this week or of all time, in every world or in one. Without `confirm` it only explains what would be deleted |
| `/dnp ranking remove <player> [confirm]` | Administrators and the console | Deletes the results of a player and stops counting them, for example after cheating |
| `/dnp ranking restore <player>` | Administrators and the console | Counts a removed player again; the deleted results do not come back |

A player's status has one labelled line each for the phase, the combat state and the time left, and does not show world names. In a world that the plugin does not manage it says that the world has no day and night rule. A managed world that has no day and night of its own and follows no other world shows only the combat line.

## Menu

Administrators open the menu by typing `/dnp` in the game. The menu changes the same files described in [Configuration](#configuration) and applies each change at once, so you do not need to restart the server or to know the names of the settings. The console cannot open a chest, so `help`, `status` and `reload` are also available as text commands. The menu checks the permission `dnp.admin` at every click: if an administrator loses it while the menu is open, the next click closes the menu.

The main menu has five buttons.

| Button | What it does |
|---|---|
| Worlds | Lists the managed worlds with their profile, phase, combat state and time left. Open a world to change its profile or its settings, or to remove it. **Add a world** lists the loaded worlds that are not managed yet; the world you pick starts with the profile `default`. |
| Profiles | Lists the profiles and how many worlds use each one. You can create, duplicate, change and delete profiles. |
| Ranks | Lists the ranks with their priority and permission. You can create, duplicate, change and delete ranks. |
| Language | Lists the files in the folder `lang/`. Click one to change the language of the menu and of the messages. The choice is saved in `config.yml`, and the comments in that file are kept. |
| Reload | Does the same as `/dnp reload`. |

If the file of a world cannot be read, for example because of a typing mistake in the YAML, the world appears in red in the list and the only thing you can do with it is remove it. Correct the file and reload the plugin to use the world again.

### How worlds, profiles and ranks relate

- A world uses one profile, which is `default` unless you choose another one. The value of each setting comes from the file of the world if the world sets it there, otherwise from its profile, otherwise from the default of the plugin. Every setting in the menu shows where its current value comes from.
- Changing a value in a profile changes every world that uses the profile and does not set that value itself. The menu shows how many worlds are affected.
- A rank does not belong to a world. It applies to the players who have the permission `dnp.rank.<name>`, which the rank screen shows, in every world where ranks are enabled. A rank sets only the values listed on its screen. The rank with the highest priority wins as a whole, and the values it does not set come from the world where the player is.
- A world without day and night of its own, such as the Nether, needs another world to follow. When you add one, the plugin makes it follow the first managed world that has a clock. If there is none, the plugin sets `pvp.mode` to `always` for it.

### Screens

- **World:** the buttons are Profile (shows the current profile and lets you pick another one, with the worlds that use each profile), then one button for each group of settings: Time, PvP, Protection, Difficulty, Notifications, Death penalty and Ranks. **Remove this world** asks for confirmation first.
- **Profile:** the item **Worlds using this profile**, the same groups of settings (without the setting World to follow, which only a world can have), **Duplicate this profile** and **Delete this profile**. The profile `default` cannot be deleted, and neither can a profile that a world still uses: the message lists those worlds.
- **Rank:** **Priority** (a whole number from 0 to 1000), **Permission** (the name to give to your players), **Settings of this rank** (the values a rank can set: which items players keep when another player kills them, and the protection time after respawning), **Duplicate this rank** and **Delete this rank**.

### Changing a value

Every setting shows its current value, where the value comes from, and its minimum and maximum when it has them.

- **On and off settings, and settings with a few options:** one left click saves the change. Each click on a setting with options moves to the next option.
- **Numbers:** a left click opens a screen with buttons to add or subtract, **Type a value** to type the number in the chat, **Confirm** to save it and **Cancel** to leave without saving.
- **Texts** (the sound names and the world to follow): a left click asks you to type the value in the chat.
- **Lists** (the seconds of the countdown): a left click opens a screen where you click a number to remove it, add a new number, or restore the default list.
- **Right click** restores the default: the value is removed from the file of that world or profile, so it comes from the next level again. In a rank, a right click makes the rank stop setting the value, so players use the value of the world where they are.

### Typing a value in the chat

When the menu needs a value, it closes the chest and sends messages that say what to type, with examples. What you type is not sent to the other players. If the value is not accepted, the plugin explains why and you can try again. You have 60 seconds to answer.

To cancel, click the red **[Cancel]** text in the chat, or type the word `cancel`. The word of the active language works as well, for example `cancelar` in Brazilian Portuguese. The menu then opens again and nothing is changed. If the 60 seconds pass, nothing is changed either, and you can open the menu again with `/dnp`. The request also ends when you leave the game or open the menu again.

- **Sound names** may be typed with or without `minecraft:`, for example `entity.chicken.ambient`. To see the sounds that exist, type `/playsound ` in the chat without sending it and press the Tab key. The volume and the pitch of each sound are separate settings.
- **Names of profiles and ranks** become file names. Use only lowercase letters, digits, hyphens and underscores, without spaces, with up to 32 characters, and a name that is not already in use.
- **Numbers** accept decimals when the setting does, written with a dot, for example `0.5`.

### Removed files

Removing a world, or deleting a profile or a rank, never erases the file. It is moved to the folder `.removed` inside `worlds/`, `profiles/` or `ranks/`, with the date and the time added to its name, for example `ranks/.removed/vip-20261210-093000.yml`. To bring it back, move the file to its folder, remove the date and the time from its name and run `/dnp reload`.

## Permissions

| Permission | Default | Effect |
|---|---|---|
| `dnp.admin` | op | Opens the menu and allows every command (`/dnp help`, `status` for every world, `reload`, `pvp`, `why`, `stats` and `ranking`); also receives update notices |
| `dnp.status` | everyone | `/dnp` and `/dnp status` show the status of the world the player is in |
| `dnp.top` | everyone | `/dnp top` shows the leaderboard |
| `dnp.bypass` | nobody | Can hit any player who is not immune or protected, ignoring the day rule, claims and the WorldGuard flag |
| `dnp.immune` | nobody | Cannot hit or be hit |
| `dnp.losemoney.<1-100>` | nobody | Percent of money lost on death; the highest one wins |
| `dnp.rank.<name>` | nobody, except operators | Applies the rank in `ranks/<name>.yml`; the highest `priority` wins. `dnp.rank.*` applies every rank, so the highest priority wins. Operators hold every rank permission unless your permissions plugin denies it to them, so an operator also gets the rank with the highest priority: test ranks with an account that is not an operator |

## Placeholders (PlaceholderAPI, identifier `dnp`)

```
%dnp_pvp_status_current_world%    %dnp_pvp_status_world:<world>%
%dnp_phase_current_world%         %dnp_phase_world:<world>%
%dnp_time_left_current_world%     %dnp_time_left_world:<world>%
```

Leaderboard placeholders answer instantly and show `-` when there is nothing to show or the leaderboard is off. Add `_world:<world>` at the end of any of them to count one world only.

```
%dnp_top_week_1_name%    %dnp_top_week_1_kills%    (position 1 to 10; use all instead of week for all time)
%dnp_stats_kills%        %dnp_stats_deaths%        %dnp_stats_kills_week%
%dnp_top_all_1_kills_world:<world>%
```

## WorldGuard flag

```
allow-pvp-on-day   Allows PvP during the day inside a region (both players must be inside)
```

## Developer API

```java
DayNightPvPApi api = Bukkit.getServicesManager().load(DayNightPvPApi.class);
api.getPhase(world);            // DAY or NIGHT
api.isPvpAllowed(world);        // world rules only
api.getTimeUntilChange(world);  // Optional<Duration>, empty = clock stopped
api.canDamage(attacker, victim);// full damage rules, no messages or side effects
```

`PvpPhaseChangeEvent` fires on every phase change. Only the `org.callv2.daynightpvp.api` package is public; everything else may change.

## Building

```
./gradlew build     # needs JDK 25; the plugin jar is build/libs/DayNightPvP-<version>.jar
```

## Metrics

[<img src="https://bstats.org/signatures/bukkit/daynightpvp.svg">](https://bstats.org/plugin/bukkit/DayNightPvP/19067/)

## Support

Questions or suggestions? Join the [Discord](https://discord.needkg.com).

## License

[MIT](LICENSE)
