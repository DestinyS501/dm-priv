package dev.dm.spotify;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

final class EmojiPicker extends Screen {
    private static final int TILE = 31;
    private static final int TOP = 52;
    private final Screen parent;
    private List<EmojiCatalog.Emoji> visible = EmojiCatalog.all();
    private EditBox search;
    private DmUi.Button toggle;
    private String query = "";
    private String status = "Click an emoji to copy its shortcode.";
    private int row;

    EmojiPicker(Screen parent) {
        super(Component.literal("Chat emoji"));
        this.parent = parent;
    }

    @Override protected void init() {
        search = addRenderableWidget(DmUi.field(10, 25, width - 20, "Search emoji", query, 96, this::filter));
        search.setHint(Component.literal("Search names or aliases"));
        addRenderableWidget(new DmUi.Button(width - 58, height - 23, 48, 18, "Back", DmUi.Kind.GHOST, this::onClose));
        if (!ChatEmoji.nopoInstalled()) {
            toggle = addRenderableWidget(new DmUi.Button(10, height - 23, 98, 18,
                toggleLabel(), DmUi.Kind.SECONDARY, () -> {
                    ChatEmoji.toggle();
                    toggle.setMessage(Component.literal(toggleLabel()));
                }));
        }
        clampRow();
        setInitialFocus(search);
    }

    private static String toggleLabel() {
        return ChatEmoji.enabled() ? "Chat emoji: On" : "Chat emoji: Off";
    }

    private void filter(String input) {
        query = input;
        String key = input.toLowerCase(Locale.ROOT).strip().replace(":", "").replace(' ', '_');
        visible = key.isEmpty() ? EmojiCatalog.all() : EmojiCatalog.all().stream().filter(emoji -> emoji.matches(key)).toList();
        row = 0;
    }

    private int columns() { return Math.max(1, (width - 20) / TILE); }
    private int bottom() { return height - 39; }
    private int rows() { return Math.max(0, (bottom() - TOP) / TILE); }
    private int left() { return (width - columns() * TILE) / 2; }
    private void clampRow() { row = Math.clamp(row, 0, Math.max(0, (visible.size() + columns() - 1) / columns() - rows())); }

    private int cell(double x, double y) {
        if (x < left() || y < TOP) return -1;
        int column = (int)(x - left()) / TILE, line = (int)(y - TOP) / TILE;
        if (column >= columns() || line >= rows()) return -1;
        int index = (row + line) * columns() + column;
        return index < visible.size() ? index : -1;
    }

    @Override public void extractBackground(GuiGraphicsExtractor graphics, int x, int y, float delta) {
        graphics.fill(0, 0, width, height, DmUi.BG);
    }

    @Override public void extractRenderState(GuiGraphicsExtractor graphics, int x, int y, float delta) {
        DmUi.text(graphics, "Chat emoji  ·  " + visible.size(), 10, 9, DmUi.PINK);
        DmUi.fieldBackground(graphics, search, true);
        int hovered = cell(x, y);
        int end = Math.min(visible.size(), (row + rows()) * columns());
        for (int index = row * columns(); index < end; index++) {
            int px = left() + index % columns() * TILE, py = TOP + (index / columns() - row) * TILE;
            DmUi.round(graphics, px + 1, py + 1, TILE - 2, TILE - 2, index == hovered ? DmUi.RAISED_HI : DmUi.PANEL);
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, visible.get(index).sprite(), px + 6, py + 6, 19, 19);
        }
        if (visible.isEmpty()) DmUi.text(graphics, "No emoji match your search.", 10, TOP + 6, DmUi.MUTED);
        String hint = hovered >= 0 ? visible.get(hovered).shortcode() : status;
        DmUi.text(graphics, DmUi.fit(hint, width - 20), 10, height - 37, DmUi.TEXT);
        if (ChatEmoji.nopoInstalled()) DmUi.text(graphics, "NoPo handles chat display.", 10, height - 17, DmUi.MUTED);
        super.extractRenderState(graphics, x, y, delta);
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int index = cell(event.x(), event.y());
        if (event.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT && index >= 0) {
            String code = visible.get(index).shortcode();
            minecraft.keyboardHandler.setClipboard(code);
            status = "Copied " + code;
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (y >= TOP && y < bottom() && vertical != 0) {
            row += vertical > 0 ? -1 : 1;
            clampRow();
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
