package dev.dm.spotify;

import com.google.gson.Gson;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.objects.AtlasSprite;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/** NoPo 2.7.0 catalog with first-match alias precedence and DM-owned sprite identifiers. */
final class EmojiCatalog {
    private static final Identifier GUI_ATLAS = Identifier.withDefaultNamespace("gui");
    private record Catalog(List<Emoji> emojis) {}

    record Emoji(String name, List<String> alternatives) {
        String shortcode() { return ":" + name + ":"; }

        Identifier sprite() {
            return Identifier.fromNamespaceAndPath("spotify_dm", "chat_emoji/" + name);
        }

        MutableComponent component() {
            return Component.object(new AtlasSprite(GUI_ATLAS, sprite()));
        }

        boolean matches(String query) {
            return name.toLowerCase(Locale.ROOT).contains(query)
                || alternatives != null && alternatives.stream().anyMatch(alias -> alias.toLowerCase(Locale.ROOT).contains(query));
        }
    }

    private EmojiCatalog() {}

    private static final class Data {
        static final List<Emoji> ENTRIES = load();
        static final Map<String, Emoji> CODES = index(ENTRIES);
    }

    static List<Emoji> all() { return Data.ENTRIES; }
    static Emoji find(String code) { return Data.CODES.get(code); }

    private static List<Emoji> load() {
        try (var stream = Objects.requireNonNull(EmojiCatalog.class.getResourceAsStream("/assets/spotify_dm/dm_data/nopo-emojis.json"));
             var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return List.copyOf(new Gson().fromJson(reader, Catalog.class).emojis());
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static Map<String, Emoji> index(List<Emoji> emojis) {
        Map<String, Emoji> codes = new LinkedHashMap<>();
        for (Emoji emoji : emojis) {
            codes.putIfAbsent(emoji.name(), emoji);
            if (emoji.alternatives() != null) {
                for (String alias : emoji.alternatives()) codes.putIfAbsent(alias, emoji);
            }
        }
        return Map.copyOf(codes);
    }
}
