package dev.dm.spotify;

import org.snakeyaml.engine.v2.api.*;
import org.snakeyaml.engine.v2.api.lowlevel.Parse;
import java.util.*;

/** Lyricsfile 1.0 reader. Runs only on the lyrics worker; no custom object construction. */
final class LyricsFile {
    private static final LoadSettings SAFE=LoadSettings.builder().setLabel("Timed lyrics")
        .setAllowDuplicateKeys(false).setAllowRecursiveKeys(false).setAllowNonScalarKeys(false)
        .setMaxAliasesForCollections(0).setCodePointLimit(262144).setUseMarks(false).build();
    private static final long MAX_TIME=3_600_000;
    static LyricsTimeline parse(String yaml,String title,String artist,long duration){
        if(yaml==null||yaml.length()>262144)return LyricsTimeline.EMPTY;
        try{
            // Preflight the event stream before recursive construction, including scalar aliases.
            int depth=0,count=0;
            for(var event:new Parse(SAFE).parseString(yaml)){
                if(++count>60000)return LyricsTimeline.EMPTY;
                switch(event.getEventId()){
                    case Alias->{return LyricsTimeline.EMPTY;}
                    case MappingStart,SequenceStart->{if(++depth>16)return LyricsTimeline.EMPTY;}
                    case MappingEnd,SequenceEnd->depth--;
                    default->{}
                }
            }
            Object root=new Load(SAFE).loadFromString(yaml);
            if(!(root instanceof Map<?,?> doc)||!"1.0".equals(doc.get("version")))return LyricsTimeline.EMPTY;
            if(!(doc.get("metadata") instanceof Map<?,?> meta))return LyricsTimeline.EMPTY;
            if(!same(meta.get("title"),title)||!same(meta.get("artist"),artist)||Boolean.TRUE.equals(meta.get("instrumental")))return LyricsTimeline.EMPTY;
            // The draft does not define a portable meaning for a nonzero global offset.
            if(meta.containsKey("offset_ms")&&time(meta.get("offset_ms"))!=0)return LyricsTimeline.EMPTY;
            if(meta.containsKey("duration_ms")&&Math.abs(time(meta.get("duration_ms"))-duration)>2010)return LyricsTimeline.EMPTY;
            if(!(doc.get("lines") instanceof List<?> source)||source.size()>2000)return LyricsTimeline.EMPTY;
            var result=new ArrayList<LyricsTimeline.Line>();int words=0;
            for(var item:source){
                if(!(item instanceof Map<?,?> line)||!(line.get("text") instanceof String raw)||raw.length()>4096)return LyricsTimeline.EMPTY;
                long at=time(line.get("start_ms")),end=line.containsKey("end_ms")?time(line.get("end_ms")):-1;
                if(end>=0&&end<at)return LyricsTimeline.EMPTY;
                String text=clean(raw);var timed=new ArrayList<LyricsTimeline.Word>();
                if(line.get("words") instanceof List<?> segments&&!segments.isEmpty()){
                    if(segments.size()>256||(words+=segments.size())>10000)return LyricsTimeline.EMPTY;
                    var joined=new StringBuilder();long previous=-1;boolean valid=true;
                    for(var segment:segments){
                        if(!(segment instanceof Map<?,?> word)||!(word.get("text") instanceof String part)){valid=false;break;}
                        long start=time(word.get("start_ms")),finish=word.containsKey("end_ms")?time(word.get("end_ms")):-1;
                        if(start<at||start<previous||end>=0&&(start>end||finish>end)||finish>=0&&finish<start){valid=false;break;}
                        previous=start;int from=joined.length();joined.append(clean(part));
                        if(joined.length()>4096){valid=false;break;}
                        if(joined.length()>from)timed.add(new LyricsTimeline.Word(from,joined.length(),start,finish));
                    }
                    if(!valid||!joined.toString().equals(text))timed.clear();
                }
                if(text.codePointCount(0,text.length())>256){text=text.substring(0,text.offsetByCodePoints(0,256));timed.clear();}
                result.add(new LyricsTimeline.Line(at,end,text,timed));
            }
            result.sort(Comparator.comparingLong(LyricsTimeline.Line::at));
            return result.isEmpty()?LyricsTimeline.EMPTY:new LyricsTimeline(result);
        }catch(RuntimeException ignored){return LyricsTimeline.EMPTY;}
    }
    private static String clean(String text){return text.replaceAll("§.","").replaceAll("[\\p{Cntrl}]"," ");}
    private static boolean same(Object value,String expected){return value instanceof String text&&SpotifyLyrics.normalize(text).equals(SpotifyLyrics.normalize(expected));}
    private static long time(Object value){
        if(!(value instanceof Byte||value instanceof Short||value instanceof Integer||value instanceof Long))throw new IllegalArgumentException("Invalid lyric time");
        long time=((Number)value).longValue();if(time<0||time>MAX_TIME)throw new IllegalArgumentException("Invalid lyric time");return time;
    }
}
