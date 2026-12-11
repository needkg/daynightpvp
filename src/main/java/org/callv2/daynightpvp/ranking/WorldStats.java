package org.callv2.daynightpvp.ranking;

/** A player's all-time kills and deaths in one world. */
public record WorldStats(String world, int kills, int deaths) {
}
