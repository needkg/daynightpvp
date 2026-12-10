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
  config.yml            language, update checker
  profiles/default.yml  reusable settings (create more profiles as you like)
  worlds/<world>.yml    one file per managed world; the file existing = world managed
  ranks/<name>.yml      perks for players holding dnp.rank.<name> (an example vip.yml is created whenever the ranks/ folder is missing)
  lang/<code>.yml       messages (en-US, pt-BR; add your own)
  data/state.yml        internal; restores game rules when custom day length is turned off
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

Resolution order for every setting: world file, then profile, then the built-in default. Invalid values fall back to the next level and log the file, path and valid range; the plugin never disables itself over a bad config. Messages use `&` color codes and `&#RRGGBB` hex colors. Sounds are registry keys such as `minecraft:entity.ghast.ambient` (see [docs/sounds.md](docs/sounds.md)).

Order in which each hit is checked (the first rule that decides wins): attacker immune, victim immune, victim protected, attacker bypass, WorldGuard day flag, world phase, GriefPrevention claim.

## Ranks

A rank overrides a few per-player settings for whoever holds the permission `dnp.rank.<name>` (give it to a group in your permissions plugin). Only `pvp.keep.*` (including `pvp.keep.split-stacks`) and `protection.respawn-seconds` can be set in a rank; the rank with the highest `priority` wins as a whole, and anything it leaves out falls back to the world. Resolution: rank, then world file, profile and default. `ranks.enabled: false` turns ranks off in a world.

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

## Commands

```
/dnp                              Help (admins) or PvP status (everyone else)
/dnp status [world]               Phase, PvP state and time left
/dnp reload                       Reload config, profiles, worlds and language
/dnp addworld <world> [profile]   Manage a world
/dnp delworld <world>             Stop managing a world (its file moves to worlds/.removed/)
/dnp editworld <world> [key] [value|default]
                                  Show or change one setting of a world; "default" removes the override
/dnp lang <code>                  Change the plugin language
```

## Permissions

| Permission | Default | Effect |
|---|---|---|
| `dnp.admin` | op | Admin commands and update notices |
| `dnp.status` | everyone | `/dnp status` |
| `dnp.bypass` | nobody | Can hit any player who is not immune or protected, ignoring the day rule, claims and the WorldGuard flag |
| `dnp.immune` | nobody | Cannot hit or be hit |
| `dnp.losemoney.<1-100>` | nobody | Percent of money lost on death; the highest one wins |
| `dnp.rank.<name>` | nobody | Applies the rank in `ranks/<name>.yml`; the highest `priority` wins. `dnp.rank.*` applies every rank, so the highest priority wins |

## Placeholders (PlaceholderAPI, identifier `dnp`)

```
%dnp_pvp_status_current_world%    %dnp_pvp_status_world:<world>%
%dnp_phase_current_world%         %dnp_phase_world:<world>%
%dnp_time_left_current_world%     %dnp_time_left_world:<world>%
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
