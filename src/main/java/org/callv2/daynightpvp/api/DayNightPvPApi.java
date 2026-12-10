package org.callv2.daynightpvp.api;

import org.bukkit.World;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.Optional;

/**
 * Public entry point of DayNightPvP. Fetch it with
 * {@code Bukkit.getServicesManager().load(DayNightPvPApi.class)}; it is null when the plugin is not enabled.
 * Everything outside the {@code api} package is internal and may change without notice.
 */
public interface DayNightPvPApi {

    /** Whether the plugin manages the world, i.e. it has a file in {@code worlds/}. */
    boolean isManaged(World world);

    /** Current phase. For a world that is not managed or has no clock to read this is NIGHT; check {@link #isManaged} first. */
    PvpPhase getPhase(World world);

    /** Whether the world rules allow PvP right now. Zones, protections and other plugins are not considered. True for unmanaged worlds. */
    boolean isPvpAllowed(World world);

    /** Estimated real time until the phase flips; empty when the clock is stopped, the world has none, or it is unmanaged. */
    Optional<Duration> getTimeUntilChange(World world);

    /** Runs the full damage pipeline for a hit from {@code attacker} to {@code victim}, with no messages and no side effects. */
    boolean canDamage(Player attacker, Player victim);
}
