package org.callv2.daynightpvp.api;

import org.bukkit.World;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** Fired (main thread) when the phase of a managed world changes. Not cancellable. */
public final class PvpPhaseChangeEvent extends Event {

    public enum Cause {
        /** The world was just loaded, reloaded or started following another clock; {@code from == to}. */
        LOAD,
        /** The clock advanced normally. */
        NATURAL,
        /** The time jumped (/time, sleeping, another plugin). */
        TIME_CHANGE
    }

    private static final HandlerList HANDLERS = new HandlerList();

    private final World world;
    private final PvpPhase from;
    private final PvpPhase to;
    private final Cause cause;

    public PvpPhaseChangeEvent(World world, PvpPhase from, PvpPhase to, Cause cause) {
        this.world = world;
        this.from = from;
        this.to = to;
        this.cause = cause;
    }

    public World getWorld() {
        return world;
    }

    public PvpPhase getFrom() {
        return from;
    }

    public PvpPhase getTo() {
        return to;
    }

    public Cause getCause() {
        return cause;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
