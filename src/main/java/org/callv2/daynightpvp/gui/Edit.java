package org.callv2.daynightpvp.gui;

import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.config.Checks;
import org.callv2.daynightpvp.config.Setting;
import org.callv2.daynightpvp.config.WorldSettings;
import org.callv2.daynightpvp.lang.Lang;
import org.callv2.daynightpvp.time.PhaseService;

import java.io.IOException;
import java.util.Map;
import java.util.logging.Level;

/** Shared steps of the settings screens: saving a change, then showing the screen again from the new configuration. */
public final class Edit {

    public interface ThrowingAction {
        void run() throws IOException;
    }

    public interface ThrowingConsumer<T> {
        void accept(T value) throws IOException;
    }

    /** The edited world, profile or rank disappeared from the configuration before a delayed write. */
    static final class TargetGone extends IOException {
        TargetGone() {
            super("the edited world, profile or rank no longer exists");
        }
    }

    /** The change was refused after the player was told why: no screen opens, so the message is not hidden behind a chest. */
    static final class Refused extends IOException {
        Refused() {
            super("the change was refused");
        }
    }

    private Edit() {
    }

    /**
     * Runs the write, reloads the plugin and opens {@code reopen} again. When the target is gone nothing is written and
     * {@code reopen}, a screen of that same target, reports it; a {@code Refused} change shows nothing more; any other
     * failure is told to the player and logged.
     */
    public static void apply(DayNightPvP plugin, Player who, ThrowingAction write, Screen reopen) {
        apply(plugin, who, write, reopen, reopen);
    }

    /** Like {@link #apply(DayNightPvP, Player, ThrowingAction, Screen)}, but shows {@code done} after a saved change and {@code failed} when nothing was written. */
    public static void apply(DayNightPvP plugin, Player who, ThrowingAction write, Screen done, Screen failed) {
        Screen next = done;
        try {
            write.run();
            plugin.reloadConfig();
        } catch (TargetGone e) {
            // failed finds the target gone and says so
            next = failed;
        } catch (Refused e) {
            return;
        } catch (IOException | IllegalArgumentException e) {
            // ConfigFiles.file refuses a hand-made file name that could point outside its folder
            plugin.getLogger().log(Level.WARNING, "Could not save a change made in the menu", e);
            who.sendMessage(plugin.lang().get("gui.feedback.save-failed"));
            next = failed;
        }
        plugin.gui().open(who, next);
    }

    /** What only the running server knows, for checking text typed for {@code selfWorld} (empty when no world is being edited). */
    public static Checks.Context context(DayNightPvP plugin, String selfWorld) {
        Map<String, WorldSettings> worlds = plugin.config().worlds();
        Registry<Sound> sounds = Bukkit.getRegistry(Sound.class);
        return new Checks.Context(key -> {
            NamespacedKey nk = NamespacedKey.fromString(key);
            return nk != null && sounds.get(nk) != null;
        }, Checks.followable(selfWorld, PhaseService.followMap(worlds), PhaseService.clockMap(worlds)));
    }

    /** The target as it is now, for writes that happen after a delay (a typed answer, a confirmed number). */
    static EditTarget target(DayNightPvP plugin, TargetRef ref) throws TargetGone {
        return ref.resolve(plugin).orElseThrow(TargetGone::new);
    }

    static void saved(DayNightPvP plugin, Player who, Setting s, Object value) {
        Lang lang = plugin.lang();
        who.sendMessage(lang.get("gui.feedback.saved", SettingLore.label(lang, s), SettingLore.value(lang, s, value)));
    }

    static void restored(DayNightPvP plugin, Player who, Setting s, EditTarget.Kind kind) {
        String key = kind == EditTarget.Kind.RANK ? "gui.feedback.restored-rank" : "gui.feedback.restored";
        who.sendMessage(plugin.lang().get(key, SettingLore.label(plugin.lang(), s)));
    }

    /** Gives a setting back its inherited value, when the target sets one of its own, and shows {@code reopen} again. */
    static void restore(DayNightPvP plugin, Player who, EditTarget target, Setting s, Screen reopen) {
        if (target.origin(s.key()).type() != EditTarget.Origin.Type.OWN) return;
        apply(plugin, who, () -> {
            target.restore(s.key());
            restored(plugin, who, s, target.kind());
        }, reopen);
    }

    /** Closes the chest and then sends the message: chat stays hidden behind an open chest. */
    static void tell(Player who, String message) {
        who.closeInventory();
        who.sendMessage(message);
    }
}
