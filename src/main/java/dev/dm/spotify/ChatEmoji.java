package dev.dm.spotify;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.PlainTextContents;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Map;
import java.util.regex.Pattern;

/** Local shortcode display for game chat. Outgoing and signed player messages are untouched. */
final class ChatEmoji {
    private static final Pattern SHORTCODE = Pattern.compile("(?<![\\p{L}\\p{N}_/]):([a-zA-Z0-9_+\\-]{1,96}):(?![\\p{L}\\p{N}_/])");
    private static final Map<String, String> LEGACY = Map.ofEntries(
        Map.entry("heart", "♥"), Map.entry("smile", "☺"), Map.entry("sad", "☹"),
        Map.entry("star", "★"), Map.entry("sparkles", "✦"), Map.entry("check", "✔"),
        Map.entry("cross", "✖"), Map.entry("warning", "⚠"), Map.entry("skull", "☠"),
        Map.entry("music", "♫"), Map.entry("sun", "☀"), Map.entry("snowflake", "❄"),
        Map.entry("umbrella", "☂"), Map.entry("lightning", "⚡"), Map.entry("peace", "☮"),
        Map.entry("coffee", "☕"));
    private static boolean enabled;
    private static boolean nopoInstalled;

    private ChatEmoji() {}

    private static java.nio.file.Path settingsFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("dm-chat-emoji.txt");
    }

    static void initialize() {
        nopoInstalled = FabricLoader.getInstance().isModLoaded("nopo");
        try {
            var file = settingsFile();
            enabled = Files.exists(file) && Files.readString(file).strip().equals("on");
        } catch (IOException ignored) {
            enabled = false;
        }
        ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) ->
            enabled && !overlay && !nopoInstalled ? render(message) : message);
    }

    static Component render(Component source) {
        return render(source, 0);
    }

    private static Component render(Component source, int depth) {
        if (depth >= 32) return source;
        MutableComponent result = null;
        if (source.getContents() instanceof PlainTextContents literal && literal.text().indexOf(':') >= 0) {
            var matches = SHORTCODE.matcher(literal.text());
            int start = 0;
            while (matches.find()) {
                var emoji = EmojiCatalog.find(matches.group(1));
                var legacy = LEGACY.get(matches.group(1));
                if (emoji == null && legacy == null) continue;
                if (result == null) result = Component.empty().setStyle(source.getStyle());
                result.append(literal.text().substring(start, matches.start()));
                if (emoji != null) {
                    result.append(emoji.component().withColor(0xFFFFFF));
                } else {
                    result.append(legacy);
                }
                start = matches.end();
            }
            if (result != null) result.append(literal.text().substring(start));
        }
        var siblings = source.getSiblings();
        for (int i = 0; i < siblings.size(); i++) {
            Component original = siblings.get(i);
            Component updated = render(original, depth + 1);
            if (result == null && updated != original) {
                result = source.plainCopy().setStyle(source.getStyle());
                for (int j = 0; j < i; j++) result.append(siblings.get(j));
            }
            if (result != null) result.append(updated);
        }
        return result == null ? source : result;
    }

    static void open() {
        var client = Minecraft.getInstance();
        client.gui.setScreen(new EmojiPicker(client.gui.screen()));
    }

    static boolean enabled() { return enabled; }
    static boolean nopoInstalled() { return nopoInstalled; }

    static void toggle() {
        boolean next = !enabled;
        try {
            Files.writeString(settingsFile(), next ? "on\n" : "off\n");
            enabled = next;
        } catch (IOException e) {
            DmChat.send("Could not save chat emoji settings.");
        }
    }
}
