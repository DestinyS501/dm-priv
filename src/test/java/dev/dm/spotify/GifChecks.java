package dev.dm.spotify;

import net.minecraft.network.chat.Component;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

final class GifChecks {
    static final String FIRST = "https://cdn.discordapp.com/attachments/1/2/first.gif";
    static final String SECOND = "https://media.discordapp.net/attachments/1/3/second.gif?width=64&height=80";

    private GifChecks() {}

    static int run() throws IOException {
        String concatenated = "[" + FIRST + SECOND + "](" + FIRST + SECOND.replace("&", "\\&") + ")";
        check(GifLinks.parse(concatenated).equals(List.of(FIRST, SECOND)), "joins, Markdown and duplicates");
        check(GifLinks.parse(FIRST.replace(":", "\\:")).equals(List.of(FIRST)), "escaped scheme");
        check(GifLinks.parse("https://cdn.discordapp.com.evil.example/a.gif").isEmpty(), "lookalike host");
        check(GifLinks.parse("https://name@cdn.discordapp.com/a.gif https://127.0.0.1/a.gif").isEmpty(), "private hosts and credentials");
        check(GifLinks.parse("https://cdn.discordapp.com/" + "a".repeat(100_000) + " " + SECOND).equals(List.of(SECOND)), "long invalid input");
        check(GifLinks.parse(GifLinks.parse(concatenated).getFirst()).equals(List.of(FIRST)), "export round trip");
        var original = Component.literal("Player: " + FIRST).withColor(0x887766);
        var decorated = ChatGifs.decorate(original);
        check(decorated.getString().equals(original.getString() + " [GIF]"), "chat chip");
        check(decorated.getStyle().equals(original.getStyle()) && original.getSiblings().isEmpty(), "chat style and original preserved");
        check(FIRST.equals(ChatGifs.hoverUrl(decorated.getSiblings().getFirst().getStyle())), "hover URL");
        var unknown = Component.literal("https://example.com/other.gif");
        check(ChatGifs.decorate(unknown) == unknown, "ordinary message unchanged");
        var fixture = animation();
        var still = GifPreview.decode(fixture, false);
        var animated = GifPreview.decode(fixture, true);
        check(still.size() == 1 && animated.size() == 2, "still versus animated decoding");
        int center = GifPreview.SIZE / 2 * GifPreview.SIZE + GifPreview.SIZE / 2;
        check(animated.getFirst().pixels()[center] == 0xFFFF0000, "red first frame");
        check(animated.getLast().pixels()[center] == 0xFF00FF00, "green second frame");
        return 13;
    }

    private static void check(boolean passed, String description) {
        if (!passed) throw new AssertionError("GIF check: " + description);
    }

    private static byte[] animation() throws IOException {
        var output = new ByteArrayOutputStream();
        try (var stream = new MemoryCacheImageOutputStream(output)) {
            var writer = ImageIO.getImageWritersByFormatName("gif").next();
            try {
                writer.setOutput(stream);
                writer.prepareWriteSequence(null);
                for (int color : new int[] {0xFFFF0000, 0xFF00FF00}) {
                    var image = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);
                    for (int y = 0; y < 4; y++) for (int x = 0; x < 4; x++) image.setRGB(x, y, color);
                    writer.writeToSequence(new javax.imageio.IIOImage(image, null, null), writer.getDefaultWriteParam());
                }
                writer.endWriteSequence();
            } finally { writer.dispose(); }
        }
        return output.toByteArray();
    }
}
