package org.callv2.daynightpvp.api;

import org.bukkit.World;
import org.bukkit.entity.Player;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.pvp.PvpGate;

import java.time.Duration;
import java.util.Optional;

public final class ApiImpl implements DayNightPvPApi {

    private final DayNightPvP plugin;
    private final PvpGate gate;

    public ApiImpl(DayNightPvP plugin, PvpGate gate) {
        this.plugin = plugin;
        this.gate = gate;
    }

    @Override
    public boolean isManaged(World world) {
        return plugin.phases().isManaged(world);
    }

    @Override
    public PvpPhase getPhase(World world) {
        return plugin.phases().phase(world);
    }

    @Override
    public boolean isPvpAllowed(World world) {
        return plugin.phases().pvpAllowed(world);
    }

    @Override
    public Optional<Duration> getTimeUntilChange(World world) {
        return isManaged(world) ? plugin.phases().timeUntilChange(world) : Optional.empty();
    }

    @Override
    public boolean canDamage(Player attacker, Player victim) {
        return !attacker.equals(victim) && gate.check(attacker, victim).allowed();
    }
}
