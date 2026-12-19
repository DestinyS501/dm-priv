package dev.dm.spotify;

import com.google.gson.*;
import com.sun.net.httpserver.*;
import java.io.IOException;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

final class SpotifyService {
    static final String REDIRECT = "http://127.0.0.1:43821/callback";
    private final Path file;
    private final Consumer<String> notice;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "spotify-dm"); t.setDaemon(true); return t;
    });
    private volatile String clientId = "";
    private String refreshToken = "", accessToken = "";
    private long expires, retryAfter;
    private HttpServer callback;
    private ScheduledFuture<?> timeout, hudPoll;
    private volatile boolean hudActive;
    private long nextHudAttempt;
    private record HudSong(String title,long validUntil) {}
    private volatile HudSong hudSong=new HudSong("",0);
    /** HUD metadata from the same currently-playing response; nothing extra is requested. */
    record Track(String title,String artist,String artUrl,long progressMs,long durationMs,boolean playing,long fetchedNanos,long validUntil,String id,String album,String lyricArtist) {
        Track(String title,String artist,String artUrl,long progressMs,long durationMs,boolean playing,long fetchedNanos,long validUntil){this(title,artist,artUrl,progressMs,durationMs,playing,fetchedNanos,validUntil,"","",artist);}
        static final Track NONE=new Track("","","",0,0,false,0,0);
        boolean fresh(long now){return !title.isEmpty()&&now<validUntil;}
        /** Estimated position: the reported progress plus elapsed time while playing, clamped to the track. */
        long positionMs(long now){
            long p=progressMs+(playing?Math.max(0,(now-fetchedNanos)/1_000_000L):0);
            return durationMs>0?Math.max(0,Math.min(durationMs,p)):Math.max(0,p);
        }
    }
    private volatile Track track=Track.NONE;
    Track track(){var t=track;return t.fresh(System.nanoTime())?t:Track.NONE;}
    private record Reply(String text,long until) {}
    private volatile Reply reply;
    String cachedSong(){var cached=reply;return cached!=null&&System.nanoTime()<cached.until?cached.text:null;}
    String commandSong() throws Exception {String cached=cachedSong();return cached!=null?cached:currentSong();}
    void request(Consumer<String> action){String cached=cachedSong();if(cached!=null)action.accept(cached);else run(()->action.accept(null));}
    private void cache(String text,long lifetime){reply=new Reply(text,System.nanoTime()+lifetime);}
    private String state, verifier;

    SpotifyService(Path file, Consumer<String> notice) {
        this.file = file; this.notice = notice;
        if (Files.exists(file)) {
            try {
                JsonObject saved = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                clientId = saved.get("clientId").getAsString();
                refreshToken = saved.get("refreshToken").getAsString();
            } catch (Exception e) { notice.accept("Could not read Spotify settings. Open /dm and select Spotify → Link to reconnect."); }
        }
    }

    boolean linked(){return !refreshToken.isBlank();}
    void setHudActive(boolean active) { hudActive=active; }
    String hudTitle() { var song=hudSong;return System.nanoTime()<song.validUntil()?song.title():""; }
    void startHud() {
        hudPoll=worker.scheduleWithFixedDelay(()-> {
            if(!hudActive||refreshToken.isBlank()) { hudSong=new HudSong("",0);track=Track.NONE;reply=null;return; }
            if(System.currentTimeMillis()<nextHudAttempt)return;
            try { currentSong(); }
            catch(Exception ignored) { reply=null;hudSong=new HudSong("",0);track=Track.NONE;nextHudAttempt=System.currentTimeMillis()+30_000; } // Poll failures never spam chat.
        },0,5,TimeUnit.SECONDS);
    }

    void run(Runnable action) { worker.execute(action); }

    void link(String id, Consumer<URI> open) {
        try {
            if (!id.matches("[a-fA-F0-9]{32}")) { notice.accept("Enter the 32-character Client ID from your Spotify app."); return; }
            stopLogin();reply=null;
            if (!clientId.equals(id)) { accessToken = ""; refreshToken = ""; expires = 0; }
            clientId = id;
            save();
            state = random(); verifier = random();
            String challenge = Base64.getUrlEncoder().withoutPadding().encodeToString(
                MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII)));
            callback = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 43821), 0);
            callback.createContext("/callback", this::onCallback);
            callback.setExecutor(worker);
            callback.start();
            timeout = worker.schedule(() -> { stopLogin(); notice.accept("Spotify login timed out. Open /dm and select Spotify → Link again."); }, 5, TimeUnit.MINUTES);
            open.accept(URI.create("https://accounts.spotify.com/authorize?" + form(Map.of(
                "client_id", clientId, "response_type", "code", "redirect_uri", REDIRECT,
                "scope", "user-read-currently-playing user-modify-playback-state", "state", state,
                "code_challenge_method", "S256", "code_challenge", challenge))));
        } catch (Exception e) { stopLogin(); notice.accept("Could not start Spotify login. Check that port 43821 is free and the config folder is writable."); }
    }

    String savedClientId(){return clientId;}

    private void onCallback(HttpExchange exchange) throws IOException {
        boolean valid = false;
        String message = "Invalid login callback. Return to Minecraft and try linking again.";
        int status = 400;
        try {
            Map<String, String> query = parseQuery(exchange.getRequestURI().getRawQuery());
            valid = "GET".equals(exchange.getRequestMethod()) && "/callback".equals(exchange.getRequestURI().getPath())
                && state != null && state.equals(query.get("state"));
            if (valid) {
                if (query.containsKey("error")) { message = "Spotify permission was declined. You can close this tab."; notice.accept("Spotify permission was declined."); }
                else if (query.containsKey("code")) {
                    tokens(Map.of("grant_type", "authorization_code", "code", query.get("code"),
                        "redirect_uri", REDIRECT, "client_id", clientId, "code_verifier", verifier));
                    status = 200; message = "Spotify linked. Return to Minecraft and use /currentsong. You can close this tab.";
                    notice.accept("Spotify linked! Use /currentsong or type !cl in Hypixel party chat.");
                }
            }
        } catch (Exception e) { message = "Spotify linking failed. Return to Minecraft and try again."; notice.accept("Spotify linking failed. Check your app settings and account access, then open /dm and select Spotify → Link."); }
        byte[] body = message.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, body.length);
        try (var output = exchange.getResponseBody()) { output.write(body); }
        finally { exchange.close(); if (valid) stopLogin(); }
    }

    void unlink() {
        stopLogin(); reply=null;hudSong=new HudSong("",0);track=Track.NONE; refreshToken = ""; accessToken = ""; expires = 0;
        try { save(); notice.accept("Spotify unlinked from this mod."); }
        catch (IOException e) { notice.accept("Unlinked for this session, but could not clear the saved token. Remove config/spotify-dm.json manually."); }
    }

    void status() { notice.accept(refreshToken.isBlank() ? "Spotify is not linked. Open /dm and select Spotify → Link." : "Spotify is linked. Use /currentsong."); }

    String currentSong() throws Exception {
        if (System.currentTimeMillis() < retryAfter) throw new IOException("Spotify is rate limiting requests. Try again shortly.");
        if (refreshToken.isBlank()) throw new IOException("Spotify is not linked. Open /dm and select Spotify → Link.");
        if (accessToken.isBlank() || System.currentTimeMillis() >= expires) refresh();
        HttpResponse<String> response = getSong();
        if (response.statusCode() == 401) { refresh(); response = getSong(); }
        if (response.statusCode() == 204) { hudSong=new HudSong("",0);track=Track.NONE;cache("Nothing is playing on Spotify.",2_000_000_000L);return "Nothing is playing on Spotify."; }
        check(response);
        var data=JsonParser.parseString(response.body()).getAsJsonObject();
        hudSong=new HudSong(ChatLogic.songTitle(data),System.nanoTime()+20_000_000_000L);
        track=ChatLogic.track(data,System.nanoTime(),20_000_000_000L);
        String result=ChatLogic.song(data);
        long freshness=5_000_000_000L;
        // Do not reuse a playing track past its reported end.
        try {
            if(!ChatLogic.songTitle(data).isBlank()){
                var item=data.getAsJsonObject("item");
                long remaining=item.get("duration_ms").getAsLong()-data.get("progress_ms").getAsLong()-500;
                freshness=Math.min(freshness,Math.max(0,remaining)*1_000_000L);
            } else freshness=2_000_000_000L;
        } catch(RuntimeException ignored){freshness=1_000_000_000L;}
        cache(result,freshness);
        return result;
    }

    void nextSong() throws Exception {
        if (!linked()) throw new IOException("Spotify is not linked. Open /dm and select Spotify → Link.");
        if (System.currentTimeMillis() < retryAfter) throw new IOException("Spotify is rate limiting requests. Try again shortly.");
        if (accessToken.isBlank() || System.currentTimeMillis() >= expires) refresh();
        var response = skipTrack();
        // A rejected token cannot have advanced playback. Retry only after explicit rejection.
        if (response.statusCode() == 401) {
            refresh();
            response = skipTrack();
        }
        String problem = skipProblem(response.statusCode());
        if (problem != null) throw new IOException(problem);
        check(response);
        reply = null;
        hudSong = new HudSong("", 0);
        track = Track.NONE;
        nextHudAttempt = 0;
    }

    static String skipProblem(int status) {
        return switch (status) {
            case 403 -> "Spotify denied playback control. Reconnect in /dm → Spotify to grant permission. Playback control requires Spotify Premium.";
            case 404 -> "Spotify has no active playback device. Start a song on Spotify and try again.";
            default -> null;
        };
    }

    private HttpResponse<Void> skipTrack() throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(URI.create("https://api.spotify.com/v1/me/player/next"))
            .timeout(Duration.ofSeconds(12))
            .header("Authorization", "Bearer " + accessToken)
            .POST(HttpRequest.BodyPublishers.noBody())
            .build();
        return http.send(request, HttpResponse.BodyHandlers.discarding());
    }

    private HttpResponse<String> getSong() throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create("https://api.spotify.com/v1/me/player/currently-playing"))
            .timeout(Duration.ofSeconds(12)).header("Authorization", "Bearer " + accessToken).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private void refresh() throws Exception {
        tokens(Map.of("grant_type", "refresh_token", "refresh_token", refreshToken, "client_id", clientId));
    }

    private void tokens(Map<String, String> fields) throws Exception {
        HttpResponse<String> response = http.send(HttpRequest.newBuilder(URI.create("https://accounts.spotify.com/api/token"))
            .timeout(Duration.ofSeconds(12)).header("Content-Type", "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(form(fields))).build(), HttpResponse.BodyHandlers.ofString());
        check(response);
        JsonObject data = JsonParser.parseString(response.body()).getAsJsonObject();
        accessToken = data.get("access_token").getAsString();
        expires = System.currentTimeMillis() + Math.max(1, data.get("expires_in").getAsLong() - 60) * 1000;
        if (data.has("refresh_token")) refreshToken = data.get("refresh_token").getAsString();
        save();
    }

    private void check(HttpResponse<?> response) throws IOException {
        int status = response.statusCode();
        if (status >= 200 && status < 300) return;
        if (status == 429) {
            long seconds = 30;
            try { seconds = Long.parseLong(response.headers().firstValue("Retry-After").orElse("30")); } catch (NumberFormatException ignored) {}
            retryAfter = System.currentTimeMillis() + Math.min(86400, Math.max(1, seconds)) * 1000;
            throw new IOException("Spotify is rate limiting requests. Try again later.");
        }
        if (status == 400 || status == 401) throw new IOException("Spotify authorization expired or was rejected. Reconnect through the Spotify page in /dm.");
        if (status == 403) throw new IOException("Spotify denied access. Check your developer app's account access and permissions.");
        throw new IOException("Spotify is unavailable (HTTP " + status + "). Try again later.");
    }

    private void save() throws IOException {
        Files.createDirectories(file.getParent());
        Path tmp = Files.createTempFile(file.getParent(), "spotify-dm-", ".tmp");
        try {
            try { Files.setPosixFilePermissions(tmp, PosixFilePermissions.fromString("rw-------")); } catch (UnsupportedOperationException ignored) {}
            JsonObject data = new JsonObject(); data.addProperty("clientId", clientId); data.addProperty("refreshToken", refreshToken);
            Files.writeString(tmp, new GsonBuilder().setPrettyPrinting().create().toJson(data));
            try { Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException e) { Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING); }
        } finally { Files.deleteIfExists(tmp); }
    }

    private void stopLogin() {
        if (timeout != null) { timeout.cancel(false); timeout = null; }
        if (callback != null) { callback.stop(0); callback = null; }
        state = null; verifier = null;
    }
    void close() { if(hudPoll!=null)hudPoll.cancel(false);run(() -> { stopLogin(); worker.shutdown(); }); }
    private static String random() { byte[] bytes = new byte[32]; new SecureRandom().nextBytes(bytes); return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes); }
    static String form(Map<String, String> values) {
        return values.entrySet().stream().map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8) + "="
            + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8)).collect(java.util.stream.Collectors.joining("&"));
    }
    static Map<String, String> parseQuery(String query) {
        Map<String, String> values = new HashMap<>();
        if (query != null) for (String part : query.split("&")) {
            String[] pair = part.split("=", 2);
            if (pair.length == 2) values.put(URLDecoder.decode(pair[0], StandardCharsets.UTF_8), URLDecoder.decode(pair[1], StandardCharsets.UTF_8));
        }
        return values;
    }
}
