package org.callv2.daynightpvp.ranking;

import java.util.UUID;

/** Kills and deaths to add to one player's row for one world and period. */
public record Delta(UUID uuid, String name, String world, String period, int kills, int deaths) {
}
