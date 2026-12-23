package dev.dm.spotify;

import com.google.gson.*;
import java.util.List;

final class KaraokeChecks {
    private static int checks;
    private static void check(boolean v,String why){checks++;if(!v)throw new AssertionError("Karaoke: "+why);}
    private static final String FILE="""
        version: "1.0"
        metadata:
          title: Test song
          artist: Test artist
          duration_ms: 12000
        lines:
          - text: 'Hello world'
            start_ms: 1000
            end_ms: 5000
            words:
              - text: 'Hello '
                start_ms: 1000
                end_ms: 2000
              - text: world
                start_ms: 3000
                end_ms: 4000
          - text: Second line
            start_ms: 7000
            end_ms: 10000
        """;
    private static LyricsTimeline parse(String value){return LyricsFile.parse(value,"Test song","Test artist",12000);}
    private static LyricHighlight highlight(LyricsTimeline timeline,long now,boolean estimate){return LyricHighlight.at(SpotifyLyrics.select(timeline,now,12000,0),estimate);}
    static int run(){
        checks=0;
        var timeline=parse(FILE);
        check(timeline.lines.size()==2&&timeline.wordSynced(),"structured word timings loaded");
        check(timeline.lines.getFirst().text().equals("Hello world")&&timeline.lines.getFirst().words().size()==2,"spaces and exact word boundaries retained");
        var a=highlight(timeline,1500,false);
        check(a.from()==0&&a.to()==6&&a.fraction()==.5&&!a.estimated(),"halfway through first word uses actual word duration");
        var gap=highlight(timeline,2500,false);
        check(gap.from()==0&&gap.to()==6&&gap.fraction()==1,"explicit gap holds completed words, no invented advance");
        var b=highlight(timeline,3500,false);
        check(b.from()==6&&b.to()==11&&b.fraction()==.5,"second word starts at its timestamp");
        check(SpotifyLyrics.select(timeline,5000,12000,0)!=null&&highlight(timeline,5349,false).fraction()==1,"end grace retains the completed last word without changing word timestamps");
        check(SpotifyLyrics.select(timeline,5350,12000,0)==null&&SpotifyLyrics.select(timeline,6999,12000,0)==null,"explicit line end clears after a short grace, not across the instrumental gap");
        check(highlight(timeline,1500,false).equals(a),"seeking back restores the matching word immediately");
        check(LyricHighlight.at(SpotifyLyrics.select(timeline,1400,12000,100),false).equals(a),"manual offset also applies to karaoke");
        var noEnd=parse(FILE.replaceAll("(?m)^[ ]+end_ms: (2000|4000)\\R",""));
        check(highlight(noEnd,2000,false).fraction()==.5,"missing word end uses next word start");
        check(highlight(noEnd,4000,false).fraction()==.5,"last missing word end uses line end");
        var delayed=parse(FILE.replaceAll("(?m)([ ]+)start_ms: 1000(\\R[ ]+end_ms: 2000)","$1start_ms: 1500$2"));
        check(highlight(delayed,1200,false).to()==0,"line visible before its first sung word stays neutral");
        var noWords=SpotifyLyrics.select(timeline,7500,12000,0);
        check(LyricHighlight.at(noWords,false)==null,"line-only lyrics stay neutral if estimation is off");
        check(LyricHighlight.at(noWords,true).estimated(),"approximate sweep is explicitly identified");
        check(parse(FILE.replace("version: \"1.0\"","version: \"2.0\"")).lines.isEmpty(),"unknown draft version rejected");
        check(parse(FILE.replace("artist: Test artist","artist: Wrong artist")).lines.isEmpty(),"mismatched YAML metadata rejected");
        check(parse(FILE.replace("duration_ms: 12000","duration_ms: 19000")).lines.isEmpty(),"different YAML recording length rejected");
        check(parse(FILE.replace("duration_ms: 12000","offset_ms: 300\n  duration_ms: 12000")).lines.isEmpty(),"undefined nonzero file offset rejected");
        check(parse(FILE.replace("start_ms: 1000","start_ms: -10")).lines.isEmpty(),"negative timestamps rejected");
        check(parse(FILE.replace("start_ms: 1000","start_ms: 1000.5")).lines.isEmpty(),"fractional millisecond fields rejected");
        check(parse(FILE.replace("end_ms: 5000","end_ms: 500")).lines.isEmpty(),"line ends before start rejected");
        check(!parse(FILE.replace("text: world","text: mismatch")).wordSynced(),"word text must reconstruct complete line");
        check(!parse(FILE.replace("start_ms: 3000","start_ms: 500")).wordSynced(),"invalid word sequence cannot be advertised as true sync");
        check(parse(FILE.replace("title: Test song","title: Test song\n  title: Duplicate")).lines.isEmpty(),"duplicate YAML keys rejected");
        check(parse(FILE+"alias: &test [a, b]\ncopy: *test\n").lines.isEmpty(),"aliases rejected before construction");
        check(parse(FILE+"scalar: &test hello\ncopy: *test\n").lines.isEmpty(),"scalar aliases also rejected");
        check(parse(FILE+"nested: "+"[".repeat(30)+"1"+"]".repeat(30)).lines.isEmpty(),"depth guard stops nested payloads");
        check(parse(FILE+"object: !!java/object:java.lang.ProcessBuilder {}\n").lines.isEmpty(),"custom object tags rejected");
        check(parse(FILE+"padding: "+"a".repeat(262144)).lines.isEmpty(),"YAML size bounded");
        var enhanced=LyricsTimeline.parse("[00:01]<00:01>Hello <00:02>world<00:03>\n[00:04][00:08]<00:04>Once <00:05>again<00:06>");
        check(enhanced.wordSynced()&&enhanced.lines.getFirst().words().size()==2&&enhanced.lines.getFirst().end()==3000,"enhanced LRC preserves word timings and terminal end tag");
        check(SpotifyLyrics.select(enhanced,3349,12000,0)!=null&&SpotifyLyrics.select(enhanced,3350,12000,0)==null,"enhanced LRC terminal timestamp has the same bounded grace as structured lyrics");
        check(enhanced.lines.get(2).words().getFirst().at()==8000&&enhanced.lines.get(2).end()==10000,"repeated enhanced line offsets all word times");
        check(!LyricsTimeline.parse("[00:01]<00:02>A <00:01>B").wordSynced(),"decreasing enhanced times fall back to neutral/estimated");
        var emoji=LyricsTimeline.parse("[00:00]\uD83C\uDFB5 x\n[00:04]");
        var unicode=highlight(emoji,500,true);
        check(unicode.from()==0&&unicode.to()==2&&unicode.estimated(),"estimated sweep respects Unicode character boundaries");
        var t=new SpotifyService.Track("Test song","Test artist","",0,12000,true,0,Long.MAX_VALUE,"test","Test album","Test artist");
        var payload=new JsonObject();payload.addProperty("trackName",t.title());payload.addProperty("artistName",t.artist());payload.addProperty("duration",12);
        payload.addProperty("syncedLyrics","[00:01]Fallback test line");payload.addProperty("lyricsfile",FILE);
        check(SpotifyLyrics.response(payload,t).wordSynced(),"provider response prefers genuine structured words");
        payload.addProperty("lyricsfile",FILE.replace("version: \"1.0\"","version: \"3.0\""));
        check(SpotifyLyrics.response(payload,t).lines.getFirst().text().equals("Fallback test line"),"unusable structured data falls back to valid LRC");
        payload.addProperty("lyricsfile",FILE.replace("text: world","text: mismatch"));payload.addProperty("syncedLyrics","[00:01]<00:01>Real <00:02>word times<00:03>");
        check(SpotifyLyrics.response(payload,t).wordSynced(),"enhanced LRC words preferred to line-only structured data");
        var look=SpotifyLook.parse("{\"showLyrics\":true,\"animateLyrics\":true,\"lyricOffsetMs\":250}",null);
        check(look.karaoke()&&look.estimateWords()&&look.lyrics()&&look.lyricOffsetMs()==250,"existing lyric config migrates to karaoke without losing offset");
        var edited=look.karaoke(false).estimateWords(false);
        check(SpotifyLook.parse(SpotifyLook.layoutJson(edited),SpotifyLook.styleJson(edited)).equals(edited),"karaoke controls persist");
        for(var copy:List.of(edited.cursive(false),edited.scale(2),edited.lyrics(false),edited.lyricAnimation(false),edited.lyricOffset(0),edited.style(SpotifyLook.Mode.Rainbow,"#ffffff")))
            check(!copy.karaoke()&&!copy.estimateWords(),"other appearance changes preserve karaoke choices");
        return checks;
    }
}
