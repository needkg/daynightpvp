package org.callv2.daynightpvp.ranking;

import java.util.UUID;

/** One line of a leaderboard. */
public record Row(UUID uuid, String name, int kills, int deaths) {
}
