package dev.dm.spotify;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.io.IOException;

final class GifPicker extends Screen {
    private final Screen parent;
    private final String draft;
    private int startRow;
    private String hoverUrl;
    private long hoverSince;
    private String status = "Paste GIF links into your clipboard, then use Import.";

    GifPicker(Screen parent, String draft) {
        super(Component.literal("GIF Favorites"));
        this.parent = parent;
        this.draft = draft;
    }

    @Override
    protected void init() {
        int gap = 3;
        int button = Math.max(20, Math.min(78, (width - 20 - gap * 3) / 4));
        int x = (width - button * 4 - gap * 3) / 2;
        addRenderableWidget(new DmUi.Button(x, height - 24, button, 18, "Import", DmUi.Kind.PRIMARY, this::importClipboard));
        addRenderableWidget(new DmUi.Button(x + button + gap, height - 24, button, 18, "Import file", DmUi.Kind.SECONDARY, this::importFile));
        addRenderableWidget(new DmUi.Button(x + (button + gap) * 2, height - 24, button, 18, "Export", DmUi.Kind.SECONDARY, this::export));
        addRenderableWidget(new DmUi.Button(x + (button + gap) * 3, height - 24, button, 18, "Back", DmUi.Kind.GHOST, this::onClose));
        clampScroll();
    }

    private void importClipboard() {
        try { imported(GifFavorites.merge(GifLinks.parse(minecraft.keyboardHandler.getClipboard()))); }
        catch (IOException e) { status = "Could not save Favorites."; }
    }

    private void importFile() {
        try {
            imported(GifFavorites.merge(GifFavorites.read(GifFavorites.directory().resolve("import.txt"))));
        } catch (IOException e) {
            status = "Put a text list in config/dm-gifs/import.txt.";
        }
    }

    private void imported(int count) {
        status = count == 0 ? "No new supported links." : "Added " + count + " to Favorites.";
        clampScroll();
    }

    private void export() {
        try {
            GifFavorites.export();
            minecraft.keyboardHandler.setClipboard(String.join("\n", GifFavorites.entries()));
            status = "Copied and saved to config/dm-gifs/favorites-export.txt.";
        } catch (IOException e) { status = "Could not export Favorites."; }
    }

    private int columns() { return Math.clamp((width - 20) / 82, 2, 8); }
    private int tile() {
        return Math.max(20, Math.min(84, Math.min((width - 20) / columns() - 4, (height - 81) / 2 - 4)));
    }
    private int stride() { return tile() + 4; }
    private int left() { return (width - columns() * stride() + 4) / 2; }
    private int top() { return 38; }
    private int bottom() { return height - 43; }
    private int rows() { return Math.clamp((bottom() - top()) / stride(), 1, 7); }
    private void clampScroll() { startRow = Math.clamp(startRow, 0,
        Math.max(0, (GifFavorites.entries().size() + columns() - 1) / columns() - rows())); }

    private int cellAt(double x, double y) {
        if (x < left() || y < top() || y >= bottom()) return -1;
        int dx = (int) x - left(), dy = (int) y - top();
        int column = dx / stride(), row = dy / stride();
        if (column >= columns() || row >= rows() || dx % stride() >= tile() || dy % stride() >= tile()) return -1;
        return (startRow + row) * columns() + column;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int x, int y, float delta) {
        graphics.fill(0, 0, width, height, DmUi.BG);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        var urls = GifFavorites.entries();
        DmUi.text(graphics, "GIF Favorites  ·  " + urls.size(), 10, 9, DmUi.PINK);
        String help = draft == null ? "Click to copy · Right-click to remove" : "Click to insert · Right-click to remove";
        DmUi.text(graphics, DmUi.fit(help, width - 20), 10, 23, DmUi.MUTED);
        int hovered = cellAt(mouseX, mouseY);
        String url = hovered >= 0 && hovered < urls.size() ? urls.get(hovered) : null;
        if (!java.util.Objects.equals(url, hoverUrl)) {
            hoverUrl = url;
            hoverSince = System.nanoTime();
        }
        if (bottom() > top()) {
            graphics.enableScissor(0, top(), width, bottom());
            int end = Math.min(urls.size(), (startRow + rows()) * columns());
            for (int index = startRow * columns(); index < end; index++) {
                int x = left() + (index % columns()) * stride();
                int y = top() + (index / columns() - startRow) * stride();
                graphics.fill(x, y, x + tile(), y + tile(), index == hovered ? DmUi.PINK : DmUi.LINE);
                graphics.fill(x + 1, y + 1, x + tile() - 1, y + tile() - 1, DmUi.PANEL);
                if (ChatGifs.enabled()) {
                    long play = index == hovered && System.nanoTime() - hoverSince >= 180_000_000 ? hoverSince : 0;
                    GifPreview.draw(graphics, urls.get(index), x + 2, y + 2, tile() - 4, play);
                } else DmUi.text(graphics, "GIF", x + 5, y + 5, DmUi.MUTED);
            }
            graphics.disableScissor();
        }
        DmUi.text(graphics, DmUi.fit(status, width - 20), 10, height - 37, DmUi.TEXT);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (y >= top() && y < bottom() && vertical != 0) {
            startRow += vertical > 0 ? -1 : 1;
            clampScroll();
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int index = cellAt(event.x(), event.y());
        var entries = GifFavorites.entries();
        if (index >= 0 && index < entries.size()) {
            String url = entries.get(index);
            if (event.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT) {
                try {
                    GifFavorites.remove(url);
                    clampScroll();
                    status = "Removed from Favorites.";
                } catch (IOException e) { status = "Could not save Favorites."; }
                return true;
            }
            if (event.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT) {
                if (draft != null && parent instanceof ChatScreen chat) {
                    String separator = draft.isEmpty() || Character.isWhitespace(draft.charAt(draft.length() - 1)) ? "" : " ";
                    String next = draft + separator + url;
                    if (next.length() <= 256) {
                        minecraft.gui.setScreen(chat);
                        chat.insertText(next, true);
                        return true;
                    }
                }
                minecraft.keyboardHandler.setClipboard(url);
                status = draft == null ? "Copied GIF link." : "Link does not fit in this draft. Copied to clipboard.";
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override public void onClose() {
        minecraft.gui.setScreen(parent);
        if (draft != null && parent instanceof ChatScreen chat) chat.insertText(draft, true);
    }

    @Override public boolean isPauseScreen() { return false; }
}
