package org.callv2.daynightpvp.gui;

import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.scheduler.BukkitTask;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.Permissions;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;

/** Asks an administrator to type a value in chat; at most one request per player, answered on the main thread. */
public final class ChatPrompt implements Listener {

    public static final int TIMEOUT_SECONDS = 60;
    private static final String CANCEL_COMMAND = "/dnp cancel";

    /**
     * @param messages one message per subject, already colored
     * @param validate the error message to show (already colored), or empty when the text is acceptable
     * @param accept   receives the accepted text without edge spaces
     * @param onCancel runs when the administrator cancels; it is not run on timeout, leaving, or a newer request
     */
    public record Request(List<String> messages, Function<String, Optional<String>> validate, Consumer<String> accept, Runnable onCancel) {
    }

    private static final class Pending {
        final Request request;
        BukkitTask timeout;

        Pending(Request request) {
            this.request = request;
        }
    }

    private final DayNightPvP plugin;
    // the chat event reads this off the main thread
    private final Map<UUID, Pending> pending = new ConcurrentHashMap<>();

    ChatPrompt(DayNightPvP plugin) {
        this.plugin = plugin;
    }

    /** Closes the player's inventory and explains what to type; replaces any earlier request without running its onCancel. */
    public void ask(Player p, Request r) {
        clear(p);
        p.closeInventory();
        Pending pd = new Pending(r);
        pending.put(p.getUniqueId(), pd);
        explain(p, pd);
    }

    /** Ends the player's request as if they cancelled it; false when none was pending. */
    public boolean cancel(Player p) {
        Pending pd = pending.get(p.getUniqueId());
        if (pd == null) return false;
        cancelled(p, pd);
        return true;
    }

    /** Drops the player's request quietly. */
    public void clear(Player p) {
        Pending pd = pending.remove(p.getUniqueId());
        if (pd != null) pd.timeout.cancel();
    }

    void clearAll() {
        pending.values().forEach(pd -> pd.timeout.cancel());
        pending.clear();
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent e) {
        Player p = e.getPlayer();
        Pending pd = pending.get(p.getUniqueId());
        if (pd == null) return;
        // lowest priority: the answer stays out of public chat and the default log; plugins that ignore cancellation may still see it
        e.setCancelled(true);
        String text = e.getMessage();
        Bukkit.getScheduler().runTask(plugin, () -> typed(p, pd, text));
    }

    private void typed(Player p, Pending pd, String text) {
        if (pending.get(p.getUniqueId()) != pd) return;
        if (!p.hasPermission(Permissions.ADMIN)) {
            end(p, pd);
            p.sendMessage(plugin.lang().get("gui.feedback.permission-lost"));
            return;
        }
        switch (PromptFlow.decide(text, cancelWords(), pd.request.validate())) {
            case PromptFlow.Cancel _ -> cancelled(p, pd);
            case PromptFlow.Invalid invalid -> {
                p.sendMessage(invalid.message());
                explain(p, pd);
            }
            case PromptFlow.Accept accept -> {
                end(p, pd);
                pd.request.accept().accept(accept.text());
            }
        }
    }

    private void explain(Player p, Pending pd) {
        // the timeout comes first so a failure while sending can never leave a pending request without one
        if (pd.timeout != null) pd.timeout.cancel();
        pd.timeout = Bukkit.getScheduler().runTaskLater(plugin, () -> expire(p, pd), TIMEOUT_SECONDS * 20L);
        pd.request.messages().forEach(p::sendMessage);
        p.sendMessage(plugin.lang().get("gui.input.cancel-line", cancelWords().getFirst(), TIMEOUT_SECONDS));
        BaseComponent button = TextComponent.fromLegacy(plugin.lang().get("gui.input.cancel-button"));
        button.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, CANCEL_COMMAND));
        p.spigot().sendMessage(button);
    }

    private void expire(Player p, Pending pd) {
        if (!pending.remove(p.getUniqueId(), pd)) return;
        p.sendMessage(plugin.lang().get("gui.input.timeout"));
    }

    private void cancelled(Player p, Pending pd) {
        end(p, pd);
        p.sendMessage(plugin.lang().get("gui.input.cancelled"));
        pd.request.onCancel().run();
    }

    private void end(Player p, Pending pd) {
        pending.remove(p.getUniqueId(), pd);
        pd.timeout.cancel();
    }

    /** The cancel word of the active language first, then the English one. */
    private List<String> cancelWords() {
        return List.of(plugin.lang().get("gui.input.cancel-word"), "cancel");
    }
}
