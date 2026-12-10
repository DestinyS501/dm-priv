package dev.dm.spotify;

import java.net.URI;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

final class GifLinks {
    static final int LIMIT = 500;
    static final int MAX_INPUT = 512_000;
    static final int MAX_URL = 2048;
    private static final Pattern BOUNDARY = Pattern.compile("https://|[\\s<>\\[\\]()\\\"\\\\]");

    private GifLinks() {}

    static List<String> parse(String text) {
        if (text == null || text.length() > MAX_INPUT) return List.of();
        String clean = text.replaceAll("\\\\([:&_])", "$1");
        var matcher = BOUNDARY.matcher(clean);
        var urls = new LinkedHashSet<String>();
        int start = -1;
        while (matcher.find() && urls.size() < LIMIT) {
            add(clean, start, matcher.start(), urls);
            start = matcher.group().equals("https://") ? matcher.start() : -1;
        }
        if (urls.size() < LIMIT) add(clean, start, clean.length(), urls);
        return List.copyOf(urls);
    }

    private static void add(String text, int start, int end, LinkedHashSet<String> urls) {
        if (start < 0 || end - start > MAX_URL) return;
        URI uri = supported(text.substring(start, end));
        if (uri != null) urls.add(uri.toASCIIString());
    }

    static URI supported(String url) {
        URI uri = https(url);
        if (uri == null) return null;
        String host = host(uri);
        String path = uri.getPath().toLowerCase(Locale.ROOT);
        boolean page = (host.equals("tenor.com") || host.equals("www.tenor.com")) && path.startsWith("/view/")
            || (host.equals("klipy.com") || host.equals("www.klipy.com")) && path.startsWith("/gifs/")
            || (host.equals("imgur.com") || host.equals("www.imgur.com")) && path.startsWith("/a/");
        return page || mediaHost(uri) && (path.endsWith(".gif") || path.endsWith(".webp")) ? uri : null;
    }

    static URI https(String url) {
        if (url == null || url.length() > MAX_URL) return null;
        try {
            URI uri = URI.create(url);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null
                && uri.getRawUserInfo() == null && (uri.getPort() == -1 || uri.getPort() == 443)
                && uri.getRawFragment() == null ? uri : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    static boolean mediaHost(URI uri) {
        String host = host(uri);
        return switch (host) {
            case "cdn.discordapp.com", "media.discordapp.net", "media.tenor.com", "c.tenor.com",
                "files.catbox.moe", "i.imgur.com", "media.klipy.com", "cdn.klipy.com" -> true;
            default -> host.endsWith(".klipy.com") || host.endsWith(".tenor.com");
        };
    }

    static boolean page(URI uri) {
        String host = host(uri);
        return host.equals("tenor.com") || host.equals("www.tenor.com") || host.equals("klipy.com")
            || host.equals("www.klipy.com") || host.equals("imgur.com") || host.equals("www.imgur.com");
    }

    private static String host(URI uri) {
        return uri.getHost().toLowerCase(Locale.ROOT);
    }
}
