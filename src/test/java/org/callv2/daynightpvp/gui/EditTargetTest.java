package org.callv2.daynightpvp.gui;

import org.callv2.daynightpvp.config.ConfigFiles;
import org.callv2.daynightpvp.config.ConfigStore;
import org.callv2.daynightpvp.config.Setting;
import org.callv2.daynightpvp.config.Settings;
import org.callv2.daynightpvp.config.WorldFiles;
import org.callv2.daynightpvp.gui.EditTarget.Kind;
import org.callv2.daynightpvp.gui.EditTarget.Origin;
import org.callv2.daynightpvp.gui.EditTarget.Origin.Type;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EditTargetTest {

    @TempDir
    Path dir;

    private File data() {
        return dir.toFile();
    }

    private void write(String relative, String text) throws IOException {
        Path file = dir.resolve(relative);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    /** Reloads from disk on every call, the way the menu does after each change. */
    private EditTarget target(Kind kind, String name) {
        return EditTarget.find(data(), ConfigStore.load(data()), kind, name).orElseThrow();
    }

    @Test
    void worldValueAndOriginFollowTheLayers() throws IOException {
        write("profiles/default.yml", "pvp:\n  mode: never\n");
        WorldFiles.create(data(), "world", "default", Map.of());

        EditTarget t = target(Kind.WORLD, "world");
        assertEquals(Kind.WORLD, t.kind());
        assertEquals("world", t.name());
        assertEquals(Settings.ALL, t.settings());
        assertEquals("never", t.value("pvp.mode"));
        assertEquals(new Origin(Type.INHERITED, "default"), t.origin("pvp.mode"));
        assertEquals(new Origin(Type.DEFAULT, null), t.origin("pvp.keep.hotbar"));

        t.set("pvp.mode", "always");
        t = target(Kind.WORLD, "world");
        assertEquals("always", t.value("pvp.mode"));
        assertEquals(new Origin(Type.OWN, null), t.origin("pvp.mode"));

        t.restore("pvp.mode");
        t = target(Kind.WORLD, "world");
        assertEquals("never", t.value("pvp.mode"));
        assertEquals(new Origin(Type.INHERITED, "default"), t.origin("pvp.mode"));
    }

    @Test
    void profileTargetHidesWorldOnlyKeys() throws IOException {
        write("profiles/extra.yml", "");

        EditTarget t = target(Kind.PROFILE, "extra");
        assertEquals(Kind.PROFILE, t.kind());
        assertEquals("extra", t.name());
        assertFalse(t.settings().stream().anyMatch(s -> s.key().equals("time.follow-world")));
        assertEquals(Settings.ALL.size() - Settings.WORLD_ONLY.size(), t.settings().size());
        assertEquals(new Origin(Type.DEFAULT, null), t.origin("pvp.mode"));
        assertEquals("cycle", t.value("pvp.mode"));

        t.set("pvp.mode", "never");
        assertTrue(Files.readString(dir.resolve("profiles/extra.yml")).contains("never"));
        t = target(Kind.PROFILE, "extra");
        assertEquals("never", t.value("pvp.mode"));
        assertEquals(new Origin(Type.OWN, null), t.origin("pvp.mode"));

        t.restore("pvp.mode");
        t = target(Kind.PROFILE, "extra");
        assertEquals("cycle", t.value("pvp.mode"));
        assertEquals(new Origin(Type.DEFAULT, null), t.origin("pvp.mode"));
    }

    @Test
    void rankTargetOnlyEditsPerPlayerKeysAndUsesTheWorldValueByDefault() throws IOException {
        ConfigFiles.createRank(data(), "vip");

        RankTarget t = (RankTarget) target(Kind.RANK, "vip");
        assertEquals(Kind.RANK, t.kind());
        assertEquals("vip", t.name());
        assertEquals(Settings.PER_PLAYER, t.settings().stream().map(Setting::key).collect(Collectors.toSet()));
        assertEquals(Settings.ALL.stream().filter(s -> Settings.PER_PLAYER.contains(s.key())).toList(), t.settings());
        assertNull(t.value("pvp.keep.hotbar"));
        assertEquals(new Origin(Type.WORLD_VALUE, null), t.origin("pvp.keep.hotbar"));

        t.set("pvp.keep.hotbar", 50);
        t = (RankTarget) target(Kind.RANK, "vip");
        assertEquals(50, ((Number) t.value("pvp.keep.hotbar")).intValue());
        assertEquals(new Origin(Type.OWN, null), t.origin("pvp.keep.hotbar"));

        t.restore("pvp.keep.hotbar");
        t = (RankTarget) target(Kind.RANK, "vip");
        assertNull(t.value("pvp.keep.hotbar"));

        assertEquals(0, t.priority());
        t.setPriority(40);
        t = (RankTarget) target(Kind.RANK, "vip");
        assertEquals(40, t.priority());
    }

    @Test
    void anUnreadableWorldFileCannotBeEditedEvenWhenItsLastSettingsAreKept() throws IOException {
        WorldFiles.create(data(), "dim/sub", "default", Map.of());
        ConfigStore.Loaded before = ConfigStore.load(data());
        write("worlds/dim%2Fsub.yml", "pvp: [unclosed\n");
        ConfigStore.Loaded after = ConfigStore.load(data(), before);
        assertTrue(after.worlds().containsKey("dim/sub"));
        assertTrue(after.brokenWorlds().contains("dim/sub"));
        assertTrue(EditTarget.find(data(), after, Kind.WORLD, "dim/sub").isEmpty());
        assertTrue(EditTarget.find(data(), before, Kind.WORLD, "dim/sub").isPresent());
    }

    @Test
    void findIsEmptyWhenTheFileIsGone() throws IOException {
        ConfigFiles.createProfile(data(), "extra");
        assertTrue(EditTarget.find(data(), ConfigStore.load(data()), Kind.PROFILE, "extra").isPresent());
        assertTrue(Files.deleteIfExists(dir.resolve("profiles/extra.yml")));
        ConfigStore.Loaded reloaded = ConfigStore.load(data());
        assertTrue(EditTarget.find(data(), reloaded, Kind.PROFILE, "extra").isEmpty());
        assertTrue(EditTarget.find(data(), reloaded, Kind.RANK, "nope").isEmpty());
        assertTrue(EditTarget.find(data(), reloaded, Kind.WORLD, "nope").isEmpty());

        WorldFiles.create(data(), "dim/sub", "default", Map.of());
        EditTarget t = target(Kind.WORLD, "dim/sub");
        t.set("pvp.mode", "never");
        assertEquals("never", target(Kind.WORLD, "dim/sub").value("pvp.mode"));
    }

    @Test
    void listValuesRoundTripThroughTheFile() throws IOException {
        WorldFiles.create(data(), "world", "default", Map.of());
        target(Kind.WORLD, "world").set("notify.countdown.seconds", List.of(30, 10));
        assertEquals(List.of(30, 10), target(Kind.WORLD, "world").value("notify.countdown.seconds"));
    }

    private void assertRejected(EditTarget t, String key) {
        assertThrows(IllegalArgumentException.class, () -> t.set(key, "x"), key);
        assertThrows(IllegalArgumentException.class, () -> t.restore(key), key);
        assertThrows(IllegalArgumentException.class, () -> t.value(key), key);
        assertThrows(IllegalArgumentException.class, () -> t.origin(key), key);
    }

    @Test
    void keysOutsideTheTargetAreRejectedAndTheFileStaysUntouched() throws IOException {
        write("profiles/extra.yml", "pvp:\n  mode: always\n");
        ConfigFiles.createRank(data(), "vip");
        WorldFiles.create(data(), "world", "default", Map.of());
        List<Path> files = List.of(dir.resolve("profiles/extra.yml"), dir.resolve("ranks/vip.yml"), dir.resolve("worlds/world.yml"));
        List<String> before = new ArrayList<>();
        for (Path f : files) before.add(Files.readString(f));

        EditTarget profile = target(Kind.PROFILE, "extra");
        assertRejected(profile, "time.follow-world");
        assertRejected(profile, "foo.bar");
        EditTarget rank = target(Kind.RANK, "vip");
        assertRejected(rank, "pvp.mode");
        assertRejected(rank, "priority");
        assertRejected(rank, "foo.bar");
        assertRejected(target(Kind.WORLD, "world"), "foo.bar");

        for (int i = 0; i < files.size(); i++) assertEquals(before.get(i), Files.readString(files.get(i)), files.get(i).toString());
    }
}
