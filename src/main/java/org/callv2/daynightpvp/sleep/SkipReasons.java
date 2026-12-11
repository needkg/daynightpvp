package org.callv2.daynightpvp.sleep;

import java.lang.reflect.Method;
import java.util.Optional;

/**
 * Reads the reason of a TimeSkipEvent by name. The reason enum is TimeSkipEvent.SkipReason on Spigot but
 * ClockTimeSkipEvent.SkipReason on Paper, so a call compiled against one throws NoSuchMethodError on the other.
 */
final class SkipReasons {

    private static final ClassValue<Optional<Method>> REASON = new ClassValue<>() {
        @Override
        protected Optional<Method> computeValue(Class<?> type) {
            try {
                return Optional.of(type.getMethod("getSkipReason"));
            } catch (NoSuchMethodException e) {
                return Optional.empty();
            }
        }
    };

    private SkipReasons() {
    }

    static boolean isNightSkip(Object timeSkipEvent) {
        Optional<Method> reason = REASON.get(timeSkipEvent.getClass());
        if (reason.isEmpty()) return false;
        try {
            return reason.get().invoke(timeSkipEvent) instanceof Enum<?> value && value.name().equals("NIGHT_SKIP");
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }
}
