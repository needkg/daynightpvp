package org.callv2.daynightpvp.command;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.callv2.daynightpvp.DayNightPvP;
import org.callv2.daynightpvp.config.ConfigStore;
import org.callv2.daynightpvp.config.Setting;
import org.callv2.daynightpvp.config.Settings;
import org.callv2.daynightpvp.config.WorldFiles;
import org.callv2.daynightpvp.config.WorldSettings;
import org.callv2.daynightpvp.notify.StatusText;
import org.callv2.daynightpvp.time.PhaseService;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

/** /dnp (alias /daynightpvp): status for everyone with dnp.status, the rest needs dnp.admin. */
public final class DnpCommand implements CommandExecutor, TabCompleter {

    private static final List<String> ADMIN = List.of("help", "reload", "addworld", "delworld", "editworld", "lang");

    private final DayNightPvP plugin;

    public DnpCommand(DayNightPvP plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? (sender.hasPermission("dnp.admin") ? "help" : "status") : args[0].toLowerCase(Locale.ROOT);
        boolean admin = ADMIN.contains(sub);
        if (!admin && !sub.equals("status")) {
            say(sender, "feedback-non-existent-command");
            return true;
        }
        if (!sender.hasPermission(admin ? "dnp.admin" : "dnp.status")) {
            say(sender, "feedback-error-no-permission");
            return true;
        }
        try {
            switch (sub) {
                case "help" -> help(sender);
                case "status" -> status(sender, args);
                case "reload" -> {
                    List<String> restored = plugin.restoreDefaults();
                    plugin.reloadAll();
                    if (!restored.isEmpty()) say(sender, "feedback-reload-restored", String.join(", ", restored));
                    say(sender, "feedback-reload-plugin");
                    if (plugin.config().worlds().isEmpty()) {
                        say(sender, "feedback-reload-no-worlds");
                        plugin.getLogger().warning("No world is managed: add one with /dnp addworld <world>");
                    }
                }
                case "addworld" -> addWorld(sender, args);
                case "delworld" -> delWorld(sender, args);
                case "editworld" -> editWorld(sender, args);
                default -> lang(sender, args);
            }
        } catch (IOException e) {
            plugin.getLogger().warning("/dnp " + sub + " failed: " + e.getMessage());
            say(sender, "feedback-command-failed");
        }
        return true;
    }

    private void help(CommandSender sender) {
        say(sender, "feedback-help-title");
        line(sender, "/dnp status [world]", "help-status");
        line(sender, "/dnp reload", "help-reload");
        line(sender, "/dnp addworld <world> [profile]", "help-addworld");
        line(sender, "/dnp delworld <world>", "help-delworld");
        line(sender, "/dnp editworld <world> [setting] [value|default]", "help-editworld");
        line(sender, "/dnp lang <code>", "help-lang");
    }

    private void line(CommandSender sender, String usage, String descKey) {
        say(sender, "feedback-help-line", usage, plugin.lang().get(descKey));
    }

    private void status(CommandSender sender, String[] args) {
        PhaseService phases = plugin.phases();
        List<World> worlds = new ArrayList<>();
        if (args.length > 1) {
            World w = Bukkit.getWorld(args[1]);
            if (w == null || !phases.isManaged(w)) {
                say(sender, "feedback-world-is-not-in-settings", args[1]);
                return;
            }
            worlds.add(w);
        } else {
            for (World w : Bukkit.getWorlds()) if (phases.isManaged(w)) worlds.add(w);
        }
        if (worlds.isEmpty()) {
            say(sender, "feedback-status-none");
            return;
        }
        say(sender, "feedback-status-header");
        for (World w : worlds) {
            say(sender, "feedback-status-world", w.getName(), StatusText.phase(plugin, w), StatusText.pvp(plugin, w), StatusText.timeLeft(plugin, w));
        }
    }

    private void addWorld(CommandSender sender, String[] args) throws IOException {
        if (args.length < 2) {
            say(sender, "feedback-incorrect-command", "/dnp addworld <world> [profile]");
            return;
        }
        World world = Bukkit.getWorld(args[1]);
        if (world == null) {
            say(sender, "feedback-world-does-not-exist", args[1]);
            return;
        }
        File dir = plugin.getDataFolder();
        if (plugin.config().worlds().containsKey(world.getName()) || WorldFiles.find(dir, world.getName()) != null) {
            say(sender, "feedback-world-already-exists", world.getName());
            return;
        }
        String profile = args.length > 2 ? args[2] : ConfigStore.DEFAULT_PROFILE;
        if (!profiles().contains(profile)) {
            say(sender, "feedback-profile-does-not-exist", profile);
            return;
        }
        Map<String, Object> overrides = new LinkedHashMap<>();
        if (!PhaseService.hasClock(world)) {
            // a world without a clock follows the first managed world that has one, else PvP is simply always on
            World leader = Bukkit.getWorlds().stream().filter(w -> PhaseService.hasClock(w) && plugin.phases().isManaged(w)).findFirst().orElse(null);
            if (leader != null) overrides.put("pvp.follow-world", leader.getName());
            else overrides.put("pvp.mode", "always");
        }
        WorldFiles.create(dir, world.getName(), profile, overrides);
        plugin.reloadAll();
        say(sender, "feedback-added-world", world.getName());
    }

    private void delWorld(CommandSender sender, String[] args) throws IOException {
        if (args.length < 2) {
            say(sender, "feedback-incorrect-command", "/dnp delworld <world>");
            return;
        }
        if (WorldFiles.find(plugin.getDataFolder(), args[1]) == null) {
            say(sender, "feedback-world-is-not-in-settings", args[1]);
            return;
        }
        WorldFiles.remove(plugin.getDataFolder(), args[1]);
        plugin.reloadAll();
        say(sender, "feedback-deleted-world", args[1]);
    }

    private void editWorld(CommandSender sender, String[] args) throws IOException {
        if (args.length < 2) {
            say(sender, "feedback-editworld-usage");
            return;
        }
        WorldSettings ws = plugin.config().worlds().get(args[1]);
        if (ws == null) {
            say(sender, "feedback-world-is-not-in-settings", args[1]);
            return;
        }
        if (args.length == 2) {
            say(sender, "feedback-editworld-title");
            say(sender, "feedback-editworld-available-settings", String.join(", ", editableKeys()));
            return;
        }
        Setting setting = Settings.get(args[2]);
        if (setting == null || !setting.isScalar()) {
            say(sender, "feedback-editworld-invalid-setting", args[2]);
            return;
        }
        if (args.length == 3) {
            details(sender, ws, setting);
            return;
        }
        String text = String.join(" ", Arrays.copyOfRange(args, 3, args.length));
        Object value;
        if (text.equalsIgnoreCase("default")) {
            if (ws.source(setting.key()) != WorldSettings.Source.WORLD) {
                say(sender, "feedback-editworld-same-value", setting.key(), ws.get(setting.key()));
                return;
            }
            value = null;
        } else {
            try {
                value = setting.check(text);
            } catch (IllegalArgumentException e) {
                say(sender, "feedback-editworld-invalid-value", text, setting.key());
                return;
            }
            if (value.equals(ws.get(setting.key()))) {
                say(sender, "feedback-editworld-same-value", setting.key(), ws.get(setting.key()));
                return;
            }
        }
        WorldFiles.setOverride(plugin.getDataFolder(), ws.world(), setting.key(), value);
        plugin.reloadAll();
        WorldSettings now = plugin.config().worlds().get(ws.world());
        say(sender, "feedback-editworld-success", setting.key(), now == null ? value : now.get(setting.key()));
    }

    private void details(CommandSender sender, WorldSettings ws, Setting s) {
        say(sender, "feedback-editworld-setting-details-title", s.key());
        say(sender, "feedback-editworld-setting-description", s.description());
        say(sender, "feedback-editworld-setting-type", s.type().name().toLowerCase(Locale.ROOT));
        if (s.min() != null && s.max() != null) say(sender, "feedback-editworld-setting-range", s.min(), s.max());
        List<String> hints = suggestions(s);
        if (!hints.isEmpty()) say(sender, "feedback-editworld-setting-suggestions", String.join(", ", hints));
        say(sender, "feedback-editworld-setting-current-value", ws.get(s.key()));
        say(sender, ws.source(s.key()) == WorldSettings.Source.WORLD
                ? "feedback-editworld-setting-override" : "feedback-editworld-setting-inherited");
    }

    private void lang(CommandSender sender, String[] args) throws IOException {
        if (args.length < 2 || !ConfigStore.isLangCode(args[1])) {
            say(sender, "feedback-incorrect-command", "/dnp lang <code>");
            return;
        }
        File dataDir = plugin.getDataFolder();
        if (!new File(dataDir, "lang/" + args[1] + ".yml").isFile()) {
            say(sender, "feedback-incorrect-command", "/dnp lang " + args[1]);
            return;
        }
        if (args[1].equals(plugin.config().language())) {
            say(sender, "feedback-error-language-in-use");
            return;
        }
        File file = new File(dataDir, "config.yml");
        YamlConfiguration y = new YamlConfiguration();
        try {
            if (file.isFile()) y.load(file);
        } catch (InvalidConfigurationException e) {
            throw new IOException("config.yml is not valid YAML", e);
        }
        y.set("language", args[1]);
        y.save(file);
        plugin.reloadAll();
        say(sender, "feedback-lang-changed", args[1]);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        boolean admin = sender.hasPermission("dnp.admin");
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            if (sender.hasPermission("dnp.status")) options.add("status");
            if (admin) options.addAll(ADMIN);
        } else if (args.length >= 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if (sub.equals("status") && sender.hasPermission("dnp.status") && args.length == 2) {
                options.addAll(plugin.config().worlds().keySet());
            } else if (admin) {
                switch (sub) {
                    case "addworld" -> {
                        if (args.length == 2) {
                            for (World w : Bukkit.getWorlds()) if (!plugin.config().worlds().containsKey(w.getName())) options.add(w.getName());
                        } else if (args.length == 3) options.addAll(profiles());
                    }
                    case "delworld" -> {
                        if (args.length == 2) options.addAll(plugin.config().worlds().keySet());
                    }
                    case "editworld" -> editTab(args, options);
                    case "lang" -> {
                        if (args.length == 2) options.addAll(languages());
                    }
                    default -> {
                    }
                }
            }
        }
        String prefix = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        return options.stream().filter(o -> o.toLowerCase(Locale.ROOT).startsWith(prefix)).toList();
    }

    private void editTab(String[] args, List<String> options) {
        if (args.length == 2) {
            options.addAll(plugin.config().worlds().keySet());
        } else if (args.length == 3) {
            options.addAll(editableKeys());
        } else if (args.length == 4) {
            Setting s = Settings.get(args[2]);
            if (s != null && s.isScalar()) {
                options.addAll(suggestions(s));
                options.add("default");
            }
        }
    }

    private static List<String> editableKeys() {
        return Settings.ALL.stream().filter(Setting::isScalar).map(Setting::key).toList();
    }

    private static List<String> suggestions(Setting s) {
        return switch (s.type()) {
            case BOOL -> List.of("true", "false");
            case ENUM -> s.options();
            default -> List.of();
        };
    }

    private List<String> profiles() {
        TreeSet<String> names = new TreeSet<>(List.of(ConfigStore.DEFAULT_PROFILE));
        for (File f : ConfigStore.yamlFiles(new File(plugin.getDataFolder(), "profiles"))) names.add(ConfigStore.stripExt(f.getName()));
        return new ArrayList<>(names);
    }

    private List<String> languages() {
        return ConfigStore.yamlFiles(new File(plugin.getDataFolder(), "lang")).stream().map(f -> ConfigStore.stripExt(f.getName())).toList();
    }

    private void say(CommandSender sender, String key, Object... args) {
        sender.sendMessage(plugin.lang().get(key, args));
    }
}
