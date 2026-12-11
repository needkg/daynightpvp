package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.config.Setting;
import org.callv2.daynightpvp.lang.Lang;

import java.util.ArrayList;
import java.util.List;

/** The text of a setting item and of the number editor, built from the lang file; no Bukkit, so it is tested directly. */
final class SettingLore {

    private static final String YELLOW = "§e";
    private static final String GREEN = "§a";
    private static final String RED = "§c";
    private static final String WHITE = "§f";
    private static final int LIST_LINES = 8;

    private SettingLore() {
    }

    static String label(Lang lang, Setting s) {
        return lang.get("gui.settings." + s.key() + ".label");
    }

    /** Green or red for a switch that is on or off, white otherwise; the color also keeps the name from rendering in italics. */
    static String name(Lang lang, Setting s, Object value) {
        String color = value instanceof Boolean on ? (on ? GREEN : RED) : WHITE;
        return color + label(lang, s);
    }

    /** The value for people, colored: green on, red off, yellow numbers and technical names, white for the rest. */
    static String value(Lang lang, Setting s, Object v) {
        if (v == null) return WHITE + lang.get("gui.lore.uses-world-value");
        return switch (s.type()) {
            case BOOL -> (Boolean) v ? GREEN + lang.get("gui.lore.value-on") : RED + lang.get("gui.lore.value-off");
            case ENUM -> WHITE + lang.get("gui.options." + s.key() + "." + v);
            case INT -> YELLOW + NumberStep.format(false, (Number) v);
            case DOUBLE -> YELLOW + NumberStep.format(true, (Number) v);
            case STRING -> ((String) v).isEmpty() ? WHITE + lang.get("gui.lore.none") : YELLOW + v;
            default -> throw new IllegalArgumentException(s.key() + " has no single value to show");
        };
    }

    /** The lang key of the "Source:" line, by what is being edited and where the value comes from. */
    static String sourceKey(EditTarget.Kind kind, EditTarget.Origin.Type type) {
        return switch (type) {
            case OWN -> switch (kind) {
                case WORLD -> "gui.lore.source-own-world";
                case PROFILE -> "gui.lore.source-own-profile";
                case TIER -> "gui.lore.source-own-tier";
            };
            case INHERITED -> "gui.lore.source-inherited";
            case DEFAULT -> "gui.lore.source-default";
            case WORLD_VALUE -> "gui.lore.source-world-value";
        };
    }

    /** What the setting means at 0 (such as "Off"), or null when 0 is just a number. */
    static String zeroText(Lang lang, Setting s) {
        String key = "gui.settings." + s.key() + ".zero";
        String text = lang.get(key);
        return text.equals(key) ? null : text;
    }

    /** Description, details, the options of a choice setting and the click hints, separated by {@link Lore#SEPARATOR}. */
    static List<String> lore(Lang lang, Setting s, EditTarget t) {
        return lore(lang, s, t, null);
    }

    /** As {@link #lore(Lang, Setting, EditTarget)}; a non-null {@code affected} adds how many worlds a change to a shared profile reaches. */
    static List<String> lore(Lang lang, Setting s, EditTarget t, Integer affected) {
        Object v = t.value(s.key());
        EditTarget.Origin origin = t.origin(s.key());

        List<String> details = new ArrayList<>();
        if (s.format() == Setting.Format.SOUND_NAME) {
            // the volume and pitch of a sound sit next to its name: notify.sound.day.name, .volume and .pitch
            String base = s.key().substring(0, s.key().length() - "name".length());
            details.add(lang.get("gui.lore.sound-name", v));
            details.add(lang.get("gui.lore.sound-volume", NumberStep.format(true, (Number) t.value(base + "volume"))));
            details.add(lang.get("gui.lore.sound-pitch", NumberStep.format(true, (Number) t.value(base + "pitch"))));
        } else if (s.type() == Setting.Type.INT_LIST) {
            details.addAll(entries(lang, v));
        } else {
            details.add(lang.get("gui.lore.current-value", value(lang, s, v)));
        }
        details.add(origin.from() == null
                ? lang.get(sourceKey(t.kind(), origin.type()))
                : lang.get(sourceKey(t.kind(), origin.type()), origin.from()));
        if (affected != null) details.add(lang.get("gui.lore.affects-worlds", affected));
        boolean decimal = s.type() == Setting.Type.DOUBLE;
        if (s.type() == Setting.Type.INT || decimal) {
            if (s.min() != null) details.add(lang.get("gui.lore.minimum", NumberStep.format(decimal, s.min())));
            if (s.max() != null) details.add(lang.get("gui.lore.maximum", NumberStep.format(decimal, s.max())));
            String zero = zeroText(lang, s);
            if (zero != null) details.add(lang.get("gui.lore.when-zero", zero));
        }
        details.add(lang.get("gui.lore.file-name", s.key()));

        List<String> options = new ArrayList<>();
        if (s.type() == Setting.Type.ENUM) {
            for (String option : s.options()) {
                options.add(lang.get(option.equals(v) ? "gui.lore.option-selected" : "gui.lore.option-other",
                        lang.get("gui.options." + s.key() + "." + option)));
            }
        }

        List<String> actions = new ArrayList<>();
        actions.add(lang.get("gui.lore.click-change"));
        // a tier has no default of its own: removing its value hands the decision back to the world
        if (origin.type() == EditTarget.Origin.Type.OWN) {
            actions.add(lang.get(t.kind() == EditTarget.Kind.TIER ? "gui.lore.click-restore-tier" : "gui.lore.click-restore"));
        }

        return Lore.of(List.of(Lore.wrapped(lang, "gui.settings." + s.key() + ".description"), details, options, actions));
    }

    /** The center item of the number editor. {@code zeroText} and the limits may be null. */
    static List<String> numberLines(Lang lang, boolean decimal, Number current, Number pending, Number min, Number max, String zeroText) {
        List<String> out = new ArrayList<>();
        out.add(lang.get("gui.lore.current-value", YELLOW + NumberStep.format(decimal, current)));
        out.add(lang.get("gui.lore.new-value", NumberStep.format(decimal, pending)));
        if (min != null) out.add(lang.get("gui.lore.minimum", NumberStep.format(decimal, min)));
        if (max != null) out.add(lang.get("gui.lore.maximum", NumberStep.format(decimal, max)));
        if (zeroText != null) out.add(lang.get("gui.lore.when-zero", zeroText));
        return out;
    }

    /** The numbers of a list setting, one per line under a heading; the long ones end in "and N more". */
    private static List<String> entries(Lang lang, Object value) {
        List<Integer> list = IntLists.parse(value);
        List<String> out = new ArrayList<>();
        out.add(lang.get("gui.lore.list-entries"));
        if (list.isEmpty()) out.add(WHITE + lang.get("gui.lore.none"));
        list.stream().limit(LIST_LINES).forEach(n -> out.add(YELLOW + n));
        if (list.size() > LIST_LINES) out.add(lang.get("gui.lore.list-more", list.size() - LIST_LINES));
        return out;
    }
}
