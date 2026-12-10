package dev.dm.spotify;

import net.fabricmc.loader.api.FabricLoader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashSet;
import java.util.List;

final class GifFavorites {
    private static List<String> entries = List.of();

    private GifFavorites() {}

    static Path directory() {
        return FabricLoader.getInstance().getConfigDir().resolve("dm-gifs");
    }

    static void initialize() {
        try {
            Path file = directory().resolve("favorites.txt");
            if (Files.exists(file)) entries = read(file);
        } catch (IOException ignored) {}
    }

    static List<String> entries() {
        return entries;
    }

    static List<String> read(Path file) throws IOException {
        if (Files.size(file) > GifLinks.MAX_INPUT) throw new IOException("GIF list is too large");
        return GifLinks.parse(Files.readString(file));
    }

    static int merge(List<String> incoming) throws IOException {
        var unique = new LinkedHashSet<>(entries);
        for (String url : incoming) {
            if (unique.size() >= GifLinks.LIMIT) break;
            unique.add(url);
        }
        int added = unique.size() - entries.size();
        if (added > 0) save(List.copyOf(unique));
        return added;
    }

    static void remove(String url) throws IOException {
        save(entries.stream().filter(entry -> !entry.equals(url)).toList());
    }

    private static void save(List<String> next) throws IOException {
        write(directory().resolve("favorites.txt"), next);
        entries = next;
    }

    static void export() throws IOException {
        write(directory().resolve("favorites-export.txt"), entries);
    }

    private static void write(Path file, List<String> urls) throws IOException {
        Files.createDirectories(file.getParent());
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        Files.write(temporary, urls);
        Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
    }
}
