package org.callv2.daynightpvp.update;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.Permissions;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/** Asks Modrinth for the newest release at start and every 12 h, and tells admins on join when it is newer. */
public final class UpdateChecker implements Listener {

    private static final String API = "https://api.modrinth.com/v2/project/daynightpvp/version";
    private static final String PAGE = "https://modrinth.com/plugin/daynightpvp";
    private static final long PERIOD_TICKS = 12L * 60 * 60 * 20;
    private static final long JOIN_DELAY_TICKS = 5L * 20;

    private final DayNightPvP plugin;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private volatile String latest;
    private int taskId = -1;

    public UpdateChecker(DayNightPvP plugin) {
        this.plugin = plugin;
    }

    public void start() {
        taskId = plugin.getServer().getScheduler().runTaskTimerAsynchronously(plugin, this::check, 100L, PERIOD_TICKS).getTaskId();
    }

    public void stop() {
        if (taskId != -1) plugin.getServer().getScheduler().cancelTask(taskId);
        http.close();
    }

    private void check() {
        if (!plugin.config().updateChecker()) {
            latest = null;
            return;
        }
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(API)).timeout(Duration.ofSeconds(15))
                    .header("User-Agent", "DayNightPvP/" + plugin.getDescription().getVersion()).GET().build();
            HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) return;
            String found = newestRelease(JsonParser.parseString(res.body()).getAsJsonArray());
            String current = plugin.getDescription().getVersion();
            if (found != null && Semver.isNewer(found, current)) {
                if (!found.equals(latest)) plugin.getLogger().info("A new version is available: " + found + " (current " + current + ") " + PAGE);
                latest = found;
            } else {
                latest = null;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            plugin.getLogger().fine("Update check failed: " + e); // silent by design: offline servers are common
        }
    }

    /** Modrinth lists versions newest first; pre-releases are skipped so stable servers are not nagged about an rc. */
    static String newestRelease(JsonArray versions) {
        for (JsonElement e : versions) {
            var v = e.getAsJsonObject();
            if ("release".equals(v.get("version_type").getAsString())) return v.get("version_number").getAsString();
        }
        return null;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        String found = latest;
        Player p = e.getPlayer();
        if (found == null || !p.hasPermission(Permissions.ADMIN)) return;
        // Delayed so the notice is not buried under the other join messages.
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (p.isOnline()) sendNotice(p, found);
        }, JOIN_DELAY_TICKS);
    }

    private void sendNotice(Player p, String found) {
        var lang = plugin.lang();
        p.sendMessage(lang.get("update.available"));
        p.sendMessage(lang.get("update.current-version", plugin.getDescription().getVersion()));
        p.sendMessage(lang.get("update.latest-version", found));
        TextComponent link = new TextComponent(TextComponent.fromLegacyText(lang.get("update.click")));
        link.setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, PAGE));
        p.spigot().sendMessage(link);
    }
}
