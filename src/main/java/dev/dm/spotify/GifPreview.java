package dev.dm.spotify;

import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import javax.imageio.ImageIO;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.awt.AlphaComposite;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

/** Bounded, credential-free preview downloads and off-thread image decoding. */
final class GifPreview {
    static final int SIZE = 128;
    private static final int MAX_BYTES = 8_000_000;
    private static final int MAX_CANVAS_PIXELS = 2_000_000;
    private static final int MAX_FRAMES = 60;
    private static final int CACHE_SIZE = 64;
    private static final int ANIMATION_CACHE_SIZE = 4;
    private static final ThreadPoolExecutor WORKER = new ThreadPoolExecutor(2, 2, 0, TimeUnit.MILLISECONDS,
        new ArrayBlockingQueue<>(16), action -> {
            var thread = new Thread(action, "DM GIF preview");
            thread.setDaemon(true);
            return thread;
        });
    private static final Pattern META = Pattern.compile("<meta\\s[^>]{1,4000}>", Pattern.CASE_INSENSITIVE);
    private static final Pattern PROPERTY = Pattern.compile("(?:property|name)\\s*=\\s*[\"'](?:og:image(?::secure_url)?|twitter:image)[\"']", Pattern.CASE_INSENSITIVE);
    private static final Pattern CONTENT = Pattern.compile("\\bcontent\\s*=\\s*([\"'])(.*?)\\1", Pattern.CASE_INSENSITIVE);

    record Frame(int[] pixels, int duration) {}
    private static final class Entry {
        final Identifier texture;
        List<Frame> frames = List.of();
        boolean loading, animated, registered;
        long failedUntil;
        int displayed = -1;
        DynamicTexture gpu;
        Entry(long id) { texture = Identifier.fromNamespaceAndPath("spotify_dm", "gif/" + id); }
    }
    private static final LinkedHashMap<String, Entry> CACHE = new LinkedHashMap<>(32, .75f, true);
    private static long nextId;
    private static boolean stopping;

    private GifPreview() {}

    static void initialize() {
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
            stopping = true;
            WORKER.shutdownNow();
            CACHE.values().forEach(GifPreview::release);
            CACHE.clear();
        });
    }

    static void draw(GuiGraphicsExtractor graphics, String url, int x, int y, int size, long hoverSince) {
        boolean animate = hoverSince > 0;
        var entry = CACHE.get(url);
        if (entry == null) {
            entry = new Entry(++nextId);
            CACHE.put(url, entry);
            if (CACHE.size() > CACHE_SIZE) release(CACHE.pollFirstEntry().getValue());
        }
        if (!entry.loading && (entry.frames.isEmpty() || animate && !entry.animated)
            && System.nanoTime() >= entry.failedUntil && (animate || WORKER.getQueue().size() < 10)) {
            request(url, entry, animate);
        }
        if (entry.frames.isEmpty()) {
            graphics.fill(x, y, x + size, y + size, DmUi.PANEL);
            var status = entry.failedUntil == 0 ? "Loading…" : "Preview unavailable";
            DmUi.text(graphics, DmUi.fit(status, size - 8), x + 4, y + size / 2, DmUi.MUTED);
            return;
        }
        int frame = animate ? animationFrame(entry.frames, hoverSince) : 0;
        if (entry.displayed != frame) upload(entry, frame);
        graphics.blit(RenderPipelines.GUI_TEXTURED, entry.texture, x, y, 0, 0, size, size, SIZE, SIZE, SIZE, SIZE);
    }

    private static void request(String url, Entry entry, boolean animate) {
        entry.loading = true;
        try {
            WORKER.execute(() -> {
                List<Frame> frames = List.of();
                try {
                    URI link = GifLinks.supported(url);
                    if (link != null) frames = decode(download(resolve(link), MAX_BYTES), animate);
                } catch (IOException | RuntimeException ignored) {}
                var result = frames;
                Minecraft.getInstance().execute(() -> {
                    if (stopping || CACHE.get(url) != entry) return;
                    entry.loading = false;
                    if (result.isEmpty()) {
                        entry.failedUntil = System.nanoTime() + TimeUnit.MINUTES.toNanos(2);
                    } else {
                        entry.frames = result;
                        entry.animated = animate;
                        entry.displayed = -1;
                        if (animate) trimAnimations();
                    }
                });
            });
        } catch (java.util.concurrent.RejectedExecutionException ignored) {
            entry.loading = false;
        }
    }

    private static void trimAnimations() {
        int animations = 0;
        for (var entry : CACHE.reversed().values()) {
            if (entry.frames.size() < 2 || ++animations <= ANIMATION_CACHE_SIZE) continue;
            entry.frames = List.of(entry.frames.getFirst());
            entry.animated = false;
            entry.displayed = -1;
        }
    }

    private static URI resolve(URI link) throws IOException {
        if (!GifLinks.page(link)) return link;
        String page = new String(download(link, 1_500_000), StandardCharsets.UTF_8);
        var tags = META.matcher(page);
        while (tags.find()) {
            String tag = tags.group();
            if (!PROPERTY.matcher(tag).find()) continue;
            var content = CONTENT.matcher(tag);
            if (!content.find()) continue;
            URI image = GifLinks.https(content.group(2).replace("&amp;", "&"));
            if (image != null && GifLinks.mediaHost(image)) return image;
        }
        throw new IOException("No supported preview");
    }

    private static byte[] download(URI uri, int limit) throws IOException {
        for (int redirects = 0; redirects <= 2; redirects++) {
            var connection = (HttpURLConnection) uri.toURL().openConnection(java.net.Proxy.NO_PROXY);
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(3500);
            connection.setReadTimeout(3500);
            connection.setRequestProperty("Accept", "image/gif,image/*,text/html");
            try {
                int status = connection.getResponseCode();
                if (status >= 300 && status < 400) {
                    String location = connection.getHeaderField("Location");
                    URI target = location == null ? null : GifLinks.https(uri.resolve(location).toString());
                    if (target == null || !(GifLinks.mediaHost(target) || GifLinks.page(target))) {
                        throw new IOException("Unsupported preview redirect");
                    }
                    uri = target;
                    continue;
                }
                if (status != 200 || connection.getContentLengthLong() > limit) throw new IOException("Preview unavailable");
                try (var input = connection.getInputStream(); var bytes = new java.io.ByteArrayOutputStream()) {
                    byte[] buffer = new byte[8192];
                    long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
                    for (int count; (count = input.read(buffer)) != -1;) {
                        if (bytes.size() + count > limit || System.nanoTime() > deadline) throw new IOException("Preview limit reached");
                        bytes.write(buffer, 0, count);
                    }
                    return bytes.toByteArray();
                }
            } finally { connection.disconnect(); }
        }
        throw new IOException("Too many preview redirects");
    }

    static List<Frame> decode(byte[] data, boolean animate) throws IOException {
        try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(data))) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) return List.of();
            var reader = readers.next();
            try {
                reader.setInput(input);
                boolean gif = reader.getFormatName().toLowerCase(Locale.ROOT).equals("gif");
                Element logical = gif ? node(reader.getStreamMetadata(), "LogicalScreenDescriptor") : null;
                int width = attr(logical, "logicalScreenWidth", reader.getWidth(0));
                int height = attr(logical, "logicalScreenHeight", reader.getHeight(0));
                checkDimensions(width, height);
                var canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
                var frames = new ArrayList<Frame>();
                int count = gif && animate ? MAX_FRAMES : 1;
                for (int i = 0; i < count; i++) {
                    try { checkDimensions(reader.getWidth(i), reader.getHeight(i)); }
                    catch (IndexOutOfBoundsException end) { break; }
                    Element bounds = gif ? node(reader.getImageMetadata(i), "ImageDescriptor") : null;
                    Element control = gif ? node(reader.getImageMetadata(i), "GraphicControlExtension") : null;
                    int left = attr(bounds, "imageLeftPosition", 0), top = attr(bounds, "imageTopPosition", 0);
                    String disposal = control == null ? "" : control.getAttribute("disposalMethod");
                    var image = reader.read(i);
                    var saved = disposal.equals("restoreToPrevious") ? canvas.copyData(null) : null;
                    var paint = canvas.createGraphics();
                    try {
                        paint.drawImage(image, left, top, null);
                        int delay = Math.clamp(attr(control, "delayTime", 10) * 10, 30, 10_000);
                        frames.add(new Frame(thumbnail(canvas), delay));
                        if (disposal.equals("restoreToBackgroundColor")) {
                            paint.setComposite(AlphaComposite.Clear);
                            paint.fillRect(left, top, image.getWidth(), image.getHeight());
                        } else if (saved != null) canvas.setData(saved);
                    } finally { paint.dispose(); }
                }
                return List.copyOf(frames);
            } finally { reader.dispose(); }
        }
    }

    private static void checkDimensions(int width, int height) throws IOException {
        if (width <= 0 || height <= 0 || (long) width * height > MAX_CANVAS_PIXELS) throw new IOException("Image is too large");
    }

    private static Element node(IIOMetadata metadata, String name) {
        if (metadata == null || metadata.getNativeMetadataFormatName() == null) return null;
        Node root = metadata.getAsTree(metadata.getNativeMetadataFormatName());
        for (Node child = root.getFirstChild(); child != null; child = child.getNextSibling()) {
            if (child instanceof Element element && name.equals(child.getNodeName())) return element;
        }
        return null;
    }

    private static int attr(Element element, String name, int fallback) {
        if (element == null || !element.hasAttribute(name)) return fallback;
        return Integer.parseInt(element.getAttribute(name));
    }

    private static int[] thumbnail(BufferedImage image) {
        double scale = SIZE / (double) Math.max(image.getWidth(), image.getHeight());
        int width = Math.max(1, (int) Math.round(image.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(image.getHeight() * scale));
        var tile = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        var paint = tile.createGraphics();
        try {
            paint.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            paint.drawImage(image, (SIZE - width) / 2, (SIZE - height) / 2, width, height, null);
        } finally { paint.dispose(); }
        return tile.getRGB(0, 0, SIZE, SIZE, null, 0, SIZE);
    }

    private static int animationFrame(List<Frame> frames, long since) {
        if (frames.size() < 2) return 0;
        int duration = frames.stream().mapToInt(Frame::duration).sum();
        long position = Math.max(0, (System.nanoTime() - since) / 1_000_000) % duration;
        for (int i = 0; i < frames.size(); i++) {
            position -= frames.get(i).duration();
            if (position < 0) return i;
        }
        return 0;
    }

    private static void upload(Entry entry, int frame) {
        int[] colors = entry.frames.get(frame).pixels();
        var image = entry.gpu == null ? new NativeImage(SIZE, SIZE, false) : entry.gpu.getPixels();
        for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) image.setPixel(x, y, colors[y * SIZE + x]);
        if (entry.gpu == null) {
            entry.gpu = new DynamicTexture(() -> "DM GIF", image);
            Minecraft.getInstance().getTextureManager().register(entry.texture, entry.gpu);
            entry.registered = true;
        } else entry.gpu.upload();
        entry.displayed = frame;
    }

    private static void release(Entry entry) {
        if (entry.registered) Minecraft.getInstance().getTextureManager().release(entry.texture);
    }
}
