package dev.dm.spotify;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

/** Persistent switches for modules that previously had no on/off setting. */
final class ModulePreferences {
    enum Feature { ROGUE_SWORD, M7_ARROWS, SPOTIFY_HUD, SPOTIFY_PARTY, CHAT_GIFS }

    private static final Properties values = new Properties();

    private ModulePreferences() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("dm-module-preferences.properties");
    }

    static void initialize() {
        try {
            if (Files.exists(file())) {
                var loaded = new Properties();
                try (var reader = Files.newBufferedReader(file())) {
                    loaded.load(reader);
                }
                values.putAll(loaded);
            }
        } catch (IOException | IllegalArgumentException ignored) {
            // Missing or unreadable switches use the module's default.
        }
    }

    static boolean enabled(Feature feature) {
        return enabled(feature, false);
    }

    static boolean enabled(Feature feature, boolean legacyDefault) {
        return Boolean.parseBoolean(values.getProperty(feature.name(), Boolean.toString(legacyDefault)));
    }

    static boolean saveDefault(Feature feature, boolean fallback) {
        return values.containsKey(feature.name()) || set(feature, fallback);
    }

    static boolean set(Feature feature, boolean next) {
        var updated = new Properties();
        updated.putAll(values);
        updated.setProperty(feature.name(), Boolean.toString(next));
        try {
            var path = file();
            Files.createDirectories(path.getParent());
            var temporary = path.resolveSibling(path.getFileName() + ".tmp");
            try (var writer = Files.newBufferedWriter(temporary)) {
                updated.store(writer, "DM module preferences");
            }
            Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            values.setProperty(feature.name(), Boolean.toString(next));
            return true;
        } catch (IOException e) {
            DmChat.send("Could not save module preferences.");
            return false;
        }
    }
}
