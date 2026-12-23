package dev.dm.spotify;

import com.google.gson.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import java.net.*;
import java.net.http.*;
import java.nio.ByteBuffer;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.text.Normalizer;
import java.util.*;
import java.util.concurrent.*;

/** Optional LRCLIB lookup. No Spotify credentials, audio, or per-frame requests leave this worker. */
final class SpotifyLyrics {
    record Frame(LyricsTimeline.Line line,long end,long position){String text(){return line.text();}long at(){return line.at();}}
    private record Snapshot(String key,LyricsTimeline timeline,String status){}
    private record Entry(Snapshot data,long until){}
    private record TrackKey(SpotifyService.Track track,String value){}
    private static final Snapshot EMPTY=new Snapshot("",LyricsTimeline.EMPTY,"No active song.");
    private static final int MAX_BYTES=262_144;
    private static final Map<String,Entry> CACHE=new LinkedHashMap<>(32,.75f,true);
    private static final ThreadPoolExecutor WORKER=new ThreadPoolExecutor(1,1,0,TimeUnit.MILLISECONDS,new ArrayBlockingQueue<>(1),r->{var t=new Thread(r,"DM timed lyrics");t.setDaemon(true);return t;},new ThreadPoolExecutor.DiscardOldestPolicy());
    private static final HttpClient HTTP=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).followRedirects(HttpClient.Redirect.NEVER).build();
    private static volatile String requested="",inFlight="";
    private static volatile Snapshot loaded=EMPTY;
    private static volatile TrackKey lastKey;
    private static volatile long retryAt;
    private static long nextNetwork;
    static void initialize(){ClientLifecycleEvents.CLIENT_STOPPING.register(mc->{requested="";loaded=EMPTY;WORKER.shutdownNow();});}
    static String key(SpotifyService.Track t){
        var previous=lastKey;if(previous!=null&&previous.track==t)return previous.value;
        String value=t.title().isBlank()||t.lyricArtist().isBlank()||t.durationMs()<1000||t.durationMs()>3_600_000?"":t.id()+"\n"+t.title()+"\n"+t.lyricArtist()+"\n"+t.album()+"\n"+t.durationMs();
        lastKey=new TrackKey(t,value);return value;
    }
    private static Entry cached(String key,long now){synchronized(CACHE){var e=CACHE.get(key);return e!=null&&e.until>now?e:null;}}
    static void update(boolean active,SpotifyService.Track track){
        String key=active?key(track):"";
        if(key.isEmpty()){requested="";loaded=EMPTY;return;}
        if(!key.equals(requested)){requested=key;loaded=new Snapshot(key,LyricsTimeline.EMPTY,"Looking for timed lyrics…");}
        long now=System.nanoTime();var cached=cached(key,now);
        if(cached!=null){loaded=cached.data;return;}
        if(WORKER.isShutdown()||now<retryAt||key.equals(inFlight))return;
        inFlight=key;
        try{WORKER.execute(()->load(key,track));}catch(RejectedExecutionException ignored){if(key.equals(inFlight))inFlight="";}
    }
    static String status(){return loaded.status;}
    static Frame frame(SpotifyService.Track t,long now,double offset){
        var snapshot=loaded;if(!t.fresh(now)||!t.playing()||!snapshot.key.equals(key(t)))return null;
        return select(snapshot.timeline,t.positionMs(now),t.durationMs(),offset);
    }
    static Frame select(LyricsTimeline timeline,long progress,long duration,double offset){
        long position=Math.clamp(progress+(Double.isFinite(offset)?(long)Math.clamp(offset,-3000,3000):0),0,Math.max(0,duration));int index=timeline.index(position);
        if(index<0||position>=duration)return null;
        // Tiny provider gaps/end stamps can clip the last sung syllable. Keep a bounded,
        // seek-safe tail; a real next lyric always takes over at its own timestamp.
        if(timeline.lines.get(index).text().isBlank()){
            if(index==0||timeline.lines.get(index-1).text().isBlank())return null;
            index--;
        }
        var line=timeline.lines.get(index);long end=timeline.end(index,duration);
        long tailEnd=Math.min(duration,end+350);
        return position>=tailEnd?null:new Frame(line,end,position);
    }
    private static final LyricsTimeline SAMPLE=LyricsTimeline.parse("[00:00]<00:00>A <00:00.30>lyric <00:00.90>line <00:01.50>follows <00:02.30>your <00:02.90>song<00:04>\n[00:04]");
    static Frame sample(long now){return select(SAMPLE,(now/1_000_000)%4000,4000,0);}
    static String normalize(String s){return Normalizer.normalize(s==null?"":s,Normalizer.Form.NFKC).strip().toLowerCase(Locale.ROOT).replaceAll("\\s+"," ");}
    static LyricsTimeline response(JsonObject data,SpotifyService.Track t){
        try{
            if(!normalize(data.get("trackName").getAsString()).equals(normalize(t.title()))||!normalize(data.get("artistName").getAsString()).equals(normalize(t.lyricArtist())))return LyricsTimeline.EMPTY;
            if(!Double.isFinite(data.get("duration").getAsDouble())||Math.abs(data.get("duration").getAsDouble()-t.durationMs()/1000d)>2.01)return LyricsTimeline.EMPTY;
            if(data.has("instrumental")&&data.get("instrumental").getAsBoolean())return LyricsTimeline.EMPTY;
            LyricsTimeline structured=LyricsTimeline.EMPTY;
            if(data.has("lyricsfile")&&!data.get("lyricsfile").isJsonNull()){
                structured=LyricsFile.parse(data.get("lyricsfile").getAsString(),t.title(),t.lyricArtist(),t.durationMs());
                if(structured.wordSynced())return structured;
            }
            var legacy=data.has("syncedLyrics")&&!data.get("syncedLyrics").isJsonNull()?LyricsTimeline.parse(data.get("syncedLyrics").getAsString()):LyricsTimeline.EMPTY;
            return legacy.wordSynced()||structured.lines.isEmpty()?legacy:structured;
        }catch(RuntimeException ignored){return LyricsTimeline.EMPTY;}
    }
    static URI uri(SpotifyService.Track t){
        var fields=new LinkedHashMap<String,String>();fields.put("track_name",t.title());fields.put("artist_name",t.lyricArtist());
        if(!t.album().isBlank())fields.put("album_name",t.album());fields.put("duration",String.format(Locale.ROOT,"%.3f",t.durationMs()/1000d));
        return URI.create("https://lrclib.net/api/get?"+fields.entrySet().stream().map(e->e.getKey()+"="+URLEncoder.encode(e.getValue(),StandardCharsets.UTF_8)).collect(java.util.stream.Collectors.joining("&")));
    }
    private static void publish(String key,LyricsTimeline timeline,String status,long ttl){
        var data=new Snapshot(key,timeline,status);
        synchronized(CACHE){CACHE.put(key,new Entry(data,System.nanoTime()+ttl));while(CACHE.size()>32)CACHE.remove(CACHE.keySet().iterator().next());}
        if(key.equals(requested))loaded=data;
    }
    private static void load(String key,SpotifyService.Track track){
        try{
            if(!key.equals(requested)||System.nanoTime()<retryAt)return;
            var cached=cached(key,System.nanoTime());if(cached!=null){if(key.equals(requested))loaded=cached.data;return;}
            long delay=nextNetwork-System.nanoTime();if(delay>0)TimeUnit.NANOSECONDS.sleep(delay);
            if(!key.equals(requested)||System.nanoTime()<retryAt)return;
            nextNetwork=System.nanoTime()+500_000_000L;
            var request=HttpRequest.newBuilder(uri(track)).timeout(Duration.ofSeconds(10)).header("User-Agent","DM/0.32.7 (https://github.com/DestinyS501/dm-priv)").GET().build();
            var result=HTTP.send(request,info->new BoundedBody());
                if(result.statusCode()==429||result.statusCode()==503){
                    long seconds=60;try{seconds=Long.parseLong(result.headers().firstValue("Retry-After").orElse("60"));}catch(NumberFormatException ignored){}
                    seconds=Math.clamp(seconds,1,86400);retryAt=System.nanoTime()+(long)(seconds*1e9*(1+ThreadLocalRandom.current().nextDouble(.05,.3)));
                    publish(key,LyricsTimeline.EMPTY,"Lyrics provider is busy; retrying later.",retryAt-System.nanoTime());return;
                }
                if(result.statusCode()==404){publish(key,LyricsTimeline.EMPTY,"No timed lyrics found for this recording.",1_800_000_000_000L);return;}
                if(result.statusCode()!=200)throw new java.io.IOException("Lyrics unavailable");
                var timeline=response(JsonParser.parseString(new String(result.body(),StandardCharsets.UTF_8)).getAsJsonObject(),track);
                publish(key,timeline,timeline.lines.isEmpty()?"No timed lyrics found for this recording.":timeline.wordSynced()?"Word timings ready · LRCLIB":"Line timings only · ~ marks an estimated sweep",3_600_000_000_000L);
        }catch(InterruptedException ignored){Thread.currentThread().interrupt();}
        catch(Exception ignored){publish(key,LyricsTimeline.EMPTY,"Timed lyrics temporarily unavailable.",90_000_000_000L);}
        finally{if(key.equals(inFlight))inFlight="";}
    }
    /** Retain at most 256 KiB and keep the request timeout active through the complete body. */
    static final class BoundedBody implements HttpResponse.BodySubscriber<byte[]> {
        private final CompletableFuture<byte[]> result=new CompletableFuture<>();
        private final ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        private Flow.Subscription subscription;
        public CompletionStage<byte[]> getBody(){return result;}
        public void onSubscribe(Flow.Subscription s){if(subscription!=null){s.cancel();return;}subscription=s;s.request(1);}
        public void onNext(List<ByteBuffer> chunks){
            if(result.isDone())return;
            for(var chunk:chunks){
                if(chunk.remaining()>MAX_BYTES-bytes.size()){subscription.cancel();result.completeExceptionally(new java.io.IOException("Lyrics response too large"));return;}
                byte[] data=new byte[chunk.remaining()];chunk.get(data);bytes.writeBytes(data);
            }
            subscription.request(1);
        }
        public void onError(Throwable t){result.completeExceptionally(t);}
        public void onComplete(){result.complete(bytes.toByteArray());}
    }
}
