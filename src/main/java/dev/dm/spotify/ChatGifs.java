package dev.dm.spotify;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

public final class ChatGifs {
    private ChatGifs() {}

    static void initialize() {
        GifFavorites.initialize();
        GifPreview.initialize();
        ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) ->
            enabled() && !overlay ? decorate(message) : message);
    }

    public static boolean enabled() {
        return ModulePreferences.enabled(ModulePreferences.Feature.CHAT_GIFS);
    }

    static void toggle() {
        ModulePreferences.set(ModulePreferences.Feature.CHAT_GIFS, !enabled());
    }

    static Component decorate(Component message) {
        String text = message.getString();
        if (!text.contains("https")) return message;
        var urls = GifLinks.parse(text);
        if (urls.isEmpty()) return message;
        var result = message.copy();
        for (String url : urls.stream().limit(3).toList()) {
            result.append(Component.literal(" [GIF]").withStyle(Style.EMPTY.withColor(DmUi.PINK & 0xFFFFFF)
                .withClickEvent(new ClickEvent.OpenUrl(java.net.URI.create(url)))));
        }
        return result;
    }

    public static String hoverUrl(Style style) {
        if (style != null && style.getClickEvent() instanceof ClickEvent.OpenUrl link) {
            String url = link.uri().toString();
            if (GifLinks.supported(url) != null) return url;
        }
        return null;
    }

    public static void drawHover(GuiGraphicsExtractor graphics, String url, int mouseX, int mouseY, long since) {
        int size = Math.min(128, Math.min(graphics.guiWidth(), graphics.guiHeight()) - 12);
        if (size < 24) return;
        int x = Math.clamp(mouseX + 10, 4, graphics.guiWidth() - size - 4);
        int y = mouseY >= size + 10 ? mouseY - size - 7 : Math.min(mouseY + 13, graphics.guiHeight() - size - 4);
        graphics.nextStratum();
        graphics.fill(x - 2, y - 2, x + size + 2, y + size + 2, DmUi.PINK);
        graphics.fill(x, y, x + size, y + size, DmUi.BG);
        GifPreview.draw(graphics, url, x, y, size, since);
    }

    static void open() {
        var mc = Minecraft.getInstance();
        mc.gui.setScreen(new GifPicker(mc.gui.screen(), null));
    }

    public static void openFromChat(ChatScreen chat, String draft) {
        Minecraft.getInstance().gui.setScreen(new GifPicker(chat, draft));
    }
}
