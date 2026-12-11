package org.callv2.daynightpvp.gui;

import org.bukkit.entity.Player;
import org.callv2.daynightpvp.DayNightPvP;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Asks an administrator in chat for the name of a new profile or rank, and hands over only a name that passed the checks. */
final class NamePrompt {

    private NamePrompt() {
    }

    /**
     * @param existing the names already taken, read again for every typed answer
     * @param accepted receives a name that is free and valid, on the main thread
     * @param cancel   shown when the administrator cancels or the name stops being usable
     */
    static void ask(DayNightPvP plugin, Player who, String message, Supplier<Collection<String>> existing,
                    Consumer<String> accepted, Screen cancel) {
        plugin.gui().prompt().ask(who, new ChatPrompt.Request(List.of(message),
                text -> NameText.check(plugin.lang(), text, existing.get()),
                text -> {
                    Optional<String> refused = NameText.check(plugin.lang(), text, existing.get());
                    if (refused.isEmpty()) {
                        accepted.accept(text);
                    } else {
                        who.sendMessage(refused.get());
                        plugin.gui().open(who, cancel);
                    }
                },
                () -> plugin.gui().open(who, cancel)));
    }
}
