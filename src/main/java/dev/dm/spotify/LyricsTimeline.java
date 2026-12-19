package dev.dm.spotify;

import java.util.*;
import java.util.regex.Pattern;

/** Bounded LRC parser and seek-safe line lookup, independent of rendering/networking. */
final class LyricsTimeline {
    record Word(int from,int to,long at,long end){}
    record Line(long at,long end,String text,List<Word> words){
        Line{words=List.copyOf(words);}
        Line(long at,String text){this(at,-1,text,List.of());}
    }
    static final LyricsTimeline EMPTY=new LyricsTimeline(List.of());
    private static final Pattern STAMP=Pattern.compile("\\[(\\d{1,3}):([0-5]\\d)(?:[.:](\\d{1,3}))?]");
    private static final Pattern WORD_STAMP=Pattern.compile("<(\\d{1,3}):([0-5]\\d)(?:[.:](\\d{1,3}))?>");
    final List<Line> lines;
    LyricsTimeline(List<Line> lines){this.lines=List.copyOf(lines);}
    boolean wordSynced(){return lines.stream().anyMatch(line->!line.words.isEmpty());}
    long end(int index,long duration){
        var line=lines.get(index);if(line.end>=0)return Math.min(duration,line.end);
        for(int i=index+1;i<lines.size();i++)if(lines.get(i).at>line.at)return Math.min(duration,lines.get(i).at);
        return duration;
    }
    static LyricsTimeline parse(String lrc){
        if(lrc==null||lrc.length()>262_144)return EMPTY;
        var lines=new ArrayList<Line>();
        for(String raw:lrc.replace("\uFEFF","").split("\\R",2002)){
            if(raw.length()>4096)continue;
            var stamps=STAMP.matcher(raw);var times=new ArrayList<Long>();int end=0;
            while(stamps.find()&&stamps.start()==end&&times.size()<8){
                String fraction=stamps.group(3);long ms=fraction==null?0:Integer.parseInt(fraction)*(fraction.length()==1?100:fraction.length()==2?10:1);
                times.add(Long.parseLong(stamps.group(1))*60_000+Long.parseLong(stamps.group(2))*1000+ms);end=stamps.end();
            }
            if(times.isEmpty())continue;
            String source=raw.substring(end).replaceAll("§.","").replaceAll("[\\p{Cntrl}]"," ");
            for(long at:times){if(lines.size()>=2000)break;lines.add(enhanced(source,at,at-times.getFirst()));}
            if(lines.size()>=2000)break;
        }
        lines.sort(Comparator.comparingLong(Line::at));
        return lines.isEmpty()?EMPTY:new LyricsTimeline(lines);
    }
    private static long milliseconds(java.util.regex.Matcher stamp){
        String fraction=stamp.group(3);return Long.parseLong(stamp.group(1))*60000+Long.parseLong(stamp.group(2))*1000+
            (fraction==null?0:Integer.parseInt(fraction)*(fraction.length()==1?100:fraction.length()==2?10:1));
    }
    private static Line enhanced(String source,long at,long shift){
        var matcher=WORD_STAMP.matcher(source);var joined=new StringBuilder();var cuts=new ArrayList<Integer>();var times=new ArrayList<Long>();int previous=0;
        while(matcher.find()){
            joined.append(source,previous,matcher.start());cuts.add(joined.length());times.add(milliseconds(matcher)+shift);previous=matcher.end();
        }
        joined.append(source.substring(previous));String raw=joined.toString(),text=raw.strip();int trim=raw.length()-raw.stripLeading().length();
        var words=new ArrayList<Word>();long end=-1,prior=-1;boolean valid=cuts.isEmpty()||raw.substring(0,cuts.getFirst()).isBlank();
        for(int i=0;i<cuts.size()&&valid;i++){
            long start=times.get(i),finish=i+1<times.size()?times.get(i+1):-1;
            if(start<at||start<prior||finish>=0&&finish<start){valid=false;break;}prior=start;
            int from=Math.clamp(cuts.get(i)-trim,0,text.length()),to=Math.clamp((i+1<cuts.size()?cuts.get(i+1):raw.length())-trim,0,text.length());
            if(to>from)words.add(new Word(from,to,start,finish));
            else if(i==cuts.size()-1&&!words.isEmpty())end=start;
        }
        if(!valid)words.clear();
        if(text.codePointCount(0,text.length())>256){text=text.substring(0,text.offsetByCodePoints(0,256));words.clear();end=-1;}
        return new Line(at,valid?end:-1,text,words);
    }
    int index(long position){
        int low=0,high=lines.size();
        while(low<high){int mid=(low+high)>>>1;if(lines.get(mid).at<=position)low=mid+1;else high=mid;}
        return low-1;
    }
    static double entrance(long position,long lineAt,boolean animate){return animate?Math.clamp((position-lineAt)/180d,0,1):1;}
}
