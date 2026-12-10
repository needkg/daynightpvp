package org.callv2.daynightpvp.time;

import org.bukkit.World;

import java.lang.reflect.Method;

/**
 * The {@code advance_time} game rule through reflection: GameRule is an interface on Paper and a class on Spigot,
 * so any direct call compiled against one breaks on the other (verified on 26.1.2).
 */
final class GameRules {

    private static Object rule;
    private static Method get;
    private static Method set;

    static {
        try {
            Class<?> type = Class.forName("org.bukkit.GameRule");
            rule = type.getMethod("getByName", String.class).invoke(null, "advance_time");
            if (rule != null) {
                get = World.class.getMethod("getGameRuleValue", type);
                set = World.class.getMethod("setGameRule", type, Object.class);
            }
        } catch (ReflectiveOperationException | LinkageError ignored) {
            rule = null;
        }
    }

    private GameRules() {
    }

    static boolean available() {
        return rule != null && get != null && set != null;
    }

    /** Current value, or null when unknown. */
    static Boolean advanceTime(World world) {
        if (!available()) return null;
        try {
            return (Boolean) get.invoke(world, rule);
        } catch (ReflectiveOperationException | ClassCastException e) {
            return null;
        }
    }

    static void setAdvanceTime(World world, boolean value) {
        if (!available()) return;
        try {
            set.invoke(world, rule, value);
        } catch (ReflectiveOperationException ignored) {
            // the world just keeps its previous rule value
        }
    }
}
