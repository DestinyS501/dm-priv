package dev.dm.spotify;

import com.google.gson.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.Flow;

/** Synthetic lyric fixtures only: timing, seeks, bad matches and bounded HTTP responses. */
final class SpotifyLyricsChecks {
    private static int checks;
    private static void check(boolean value,String what){checks++;if(!value)throw new AssertionError("Lyrics: "+what);}
    private static SpotifyService.Track song(String id,String name,String artist,String album,long duration){return new SpotifyService.Track(name,artist,"",0,duration,true,0,Long.MAX_VALUE,id,album,artist);}
    private static final class Subscription implements Flow.Subscription {
        long requests;boolean cancelled;
        public void request(long n){requests+=n;}
        public void cancel(){cancelled=true;}
    }
    static int run(){
        checks=0;
        var line=LyricsTimeline.parse("[ar:Test artist]\n\uFEFF[00:01.2]First test line\n[00:02.34]Second test line\n[00:03.456][00:05.000]Repeated test line\n[00:04.00]\n[00:06]<00:06.00>Final <00:06.50>test line");
        check(line.lines.size()==6,"metadata ignored, multiple timestamps expanded");
        check(line.lines.get(0).at()==1200&&line.lines.get(1).at()==2340&&line.lines.get(2).at()==3456,"LRC fractional precision");
        check(line.lines.get(3).at()==4000&&line.lines.get(4).at()==5000,"timestamps sorted");
        check(line.lines.get(5).text().equals("Final test line")&&!line.lines.get(5).words().isEmpty(),"enhanced LRC retains clean text and real word timestamps");
        check(line.index(1199)==-1&&line.index(1200)==0&&line.index(2339)==0&&line.index(2340)==1,"exact entry boundaries");
        check(line.index(6000)==5&&line.index(1200)==0,"seek backward never retains a later line");
        check(SpotifyLyrics.select(line,1199,10000,0)==null,"intro is blank");
        check(SpotifyLyrics.select(line,4000,10000,0).text().equals("Repeated test line"),"blank boundary keeps the final syllable briefly");
        check(SpotifyLyrics.select(line,4350,10000,0)==null,"instrumental break clears after bounded tail");
        var gaps=LyricsTimeline.parse("[00:01]<00:01>One<00:02>\n[00:02.2]Two\n[00:03]\n[00:05]Three");
        check(SpotifyLyrics.select(gaps,2100,6000,0).text().equals("One"),"explicit end stamps get a short grace period");
        check(SpotifyLyrics.select(gaps,2200,6000,0).text().equals("Two"),"new lyric wins immediately over previous tail");
        check(SpotifyLyrics.select(gaps,3349,6000,0).text().equals("Two")&&SpotifyLyrics.select(gaps,3350,6000,0)==null,"blank line tail is exactly bounded");
        check(SpotifyLyrics.select(gaps,4000,6000,0)==null&&SpotifyLyrics.select(gaps,900,6000,0)==null,"seeking into a break or intro never retains stale lyrics");
        check(SpotifyLyrics.select(gaps,6000,6000,0)==null,"track end clears the lyric");
        check(SpotifyLyrics.select(gaps,2300,6000,-100).text().equals("Two"),"saved delay is honoured at line transition");
        check(SpotifyLyrics.select(line,6000,10000,0).text().equals("Final test line"),"current line only");
        check(SpotifyLyrics.select(line,1100,10000,100).at()==1200,"positive offset advances lyrics");
        check(SpotifyLyrics.select(line,1200,10000,-100)==null,"negative offset delays lyrics");
        check(SpotifyLyrics.select(line,0,10000,Double.NaN)==null,"invalid offset harmless");
        check(SpotifyLyrics.select(line,0,10000,999999).position()==3000,"offset bounded");
        check(LyricsTimeline.entrance(0,0,true)==0&&LyricsTimeline.entrance(90,0,true)==.5&&LyricsTimeline.entrance(180,0,true)==1,"180ms entrance follows playback position");
        check(LyricsTimeline.entrance(-10,0,true)==0&&LyricsTimeline.entrance(5000,0,true)==1&&LyricsTimeline.entrance(0,0,false)==1,"animation clamps and can be disabled");
        var paused=song("id","Test song","Test artist","Test album",10000);
        var stopped=new SpotifyService.Track("Test song","Test artist","",1400,10000,false,0,Long.MAX_VALUE);
        check(stopped.positionMs(99_000_000_000L)==1400,"paused clock stays frozen");
        check(LyricsTimeline.parse(null)==LyricsTimeline.EMPTY&&LyricsTimeline.parse("x".repeat(262145))==LyricsTimeline.EMPTY,"oversized or absent LRC rejected");
        check(LyricsTimeline.parse("[99:99]Invalid\n[00:01.1234]Invalid\nplain lyrics").lines.isEmpty(),"malformed timestamps ignored");
        check(LyricsTimeline.parse("[00:01]§cA\tB").lines.getFirst().text().equals("A B"),"no game formatting or controls injected");
        var unicode=LyricsTimeline.parse("[00:01]"+"\uD83C\uDFB5".repeat(400)).lines.getFirst().text();
        check(unicode.codePointCount(0,unicode.length())==256&&!Character.isHighSurrogate(unicode.charAt(unicode.length()-1)),"long Unicode line capped without splitting characters");
        check(LyricsTimeline.parse("[00:00]Line\n".repeat(2100)).lines.size()==2000,"line count capped");
        check(LyricsTimeline.parse("[00:01]Earlier\n[00:01]Later").lines.get(1).text().equals("Later"),"equal timestamp order stable");
        var t=song("abc","Test & song","Test artist","Test album",200000);
        var data=new JsonObject();data.addProperty("trackName"," TEST & SONG ");data.addProperty("artistName","Test artist");data.addProperty("duration",200);data.addProperty("instrumental",false);data.addProperty("syncedLyrics","[00:01]First test line");
        check(SpotifyLyrics.response(data,t).lines.size()==1,"matching recording accepted");
        data.addProperty("trackName","Different song");check(SpotifyLyrics.response(data,t).lines.isEmpty(),"wrong title rejected");
        data.addProperty("trackName",t.title());data.addProperty("artistName","Wrong artist");check(SpotifyLyrics.response(data,t).lines.isEmpty(),"wrong artist rejected");
        data.addProperty("artistName",t.lyricArtist());data.addProperty("duration",202.5);check(SpotifyLyrics.response(data,t).lines.isEmpty(),"wrong recording length rejected");
        data.addProperty("duration",201.9);check(SpotifyLyrics.response(data,t).lines.size()==1,"provider rounding within two seconds accepted");
        data.addProperty("instrumental",true);check(SpotifyLyrics.response(data,t).lines.isEmpty(),"instrumental response hidden");
        data.addProperty("instrumental",false);data.add("syncedLyrics",JsonNull.INSTANCE);check(SpotifyLyrics.response(data,t).lines.isEmpty(),"plain-only lyrics not given invented timing");
        check(SpotifyLyrics.response(new JsonObject(),t).lines.isEmpty()&&SpotifyLyrics.response(null,t).lines.isEmpty(),"broken provider payload safe");
        var uri=SpotifyLyrics.uri(t);String query=java.net.URLDecoder.decode(uri.getRawQuery(),StandardCharsets.UTF_8);
        check(uri.getScheme().equals("https")&&uri.getHost().equals("lrclib.net")&&uri.getPath().equals("/api/get"),"only public HTTPS provider used");
        check(uri.getRawQuery().contains("Test+%26+song")&&query.contains("artist_name=Test artist")&&query.contains("duration=200.000"),"metadata parameters encoded");
        check(!uri.toString().contains("abc")&&!uri.toString().toLowerCase().contains("token"),"no Spotify token or song ID sent");
        check(!SpotifyLyrics.key(t).equals(SpotifyLyrics.key(song("def",t.title(),t.artist(),t.album(),200000))),"different recording cannot use a stale lyric snapshot");
        check(SpotifyLyrics.key(SpotifyService.Track.NONE).isEmpty()&&SpotifyLyrics.key(song("x","Ad","","",0)).isEmpty(),"missing metadata does not trigger requests");
        check(SpotifyLyrics.frame(paused,System.nanoTime(),0)==null,"no lookup means no lyric, never a live placeholder");
        var normal=new SpotifyLyrics.BoundedBody();var sub=new Subscription();normal.onSubscribe(sub);
        normal.onNext(List.of(ByteBuffer.wrap("hello ".getBytes(StandardCharsets.UTF_8)),ByteBuffer.wrap("world".getBytes(StandardCharsets.UTF_8))));normal.onComplete();
        check(new String(normal.getBody().toCompletableFuture().join(),StandardCharsets.UTF_8).equals("hello world")&&sub.requests==2&&!sub.cancelled,"bounded HTTP subscriber assembles chunked response");
        var large=new SpotifyLyrics.BoundedBody();var limited=new Subscription();large.onSubscribe(limited);large.onNext(List.of(ByteBuffer.wrap(new byte[262144])));large.onNext(List.of(ByteBuffer.wrap(new byte[1])));
        check(limited.cancelled&&large.getBody().toCompletableFuture().isCompletedExceptionally(),"oversized response cancels upstream immediately");
        var failed=new SpotifyLyrics.BoundedBody();failed.onSubscribe(new Subscription());failed.onError(new IllegalStateException("test"));check(failed.getBody().toCompletableFuture().isCompletedExceptionally(),"network failure propagated to retry cache");
        var old=SpotifyLook.parse("{\"x\":0.8,\"y\":0.03,\"preset\":\"DETAILED\",\"cursive\":false}",null);
        check(!old.lyrics()&&old.lyricAnimation()&&old.lyricOffsetMs()==0,"old configs keep display without new lookup");
        var look=old.lyrics(true).lyricAnimation(false).lyricOffset(450);
        check(SpotifyLook.parse(SpotifyLook.layoutJson(look),SpotifyLook.styleJson(look)).equals(look),"new settings round trip");
        for(var copy:List.of(look.preset(SpotifyLook.Preset.COMPACT),look.cursive(true),look.background(false),look.opacity(.5),look.scale(2),look.position(.4,.2),look.centered(true,true),look.art(false),look.progress(false),look.style(SpotifyLook.Mode.Rainbow,"#ffffff")))
            check(copy.lyrics()&&!copy.lyricAnimation()&&copy.lyricOffsetMs()==450,"appearance edits retain lyric settings");
        check(look.lyricOffset(-9999).lyricOffsetMs()==-3000&&look.lyricOffset(Double.NaN).lyricOffsetMs()==0,"saved offset sanitised");
        return checks;
    }
}
