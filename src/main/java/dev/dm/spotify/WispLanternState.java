package dev.dm.spotify;

import java.util.*;
import java.util.regex.Pattern;

/** Server countdown evidence, independent of rendering and other mods. */
final class WispLanternState {
    private static final Pattern LABEL=Pattern.compile("(?i)^Will-o['’]?[- ]wisp\\s+(\\d{1,3})s$");
    private static final long SETTLE_NS=750_000_000L;
    private static final class Entry {
        int seconds;
        boolean positive,notified;
        long deadline=Long.MAX_VALUE;
    }
    private final Map<Integer,Entry> entries=new LinkedHashMap<>();
    private long age=-1,pendingSince=-1;
    static int seconds(String text){
        var m=LABEL.matcher(SlayerData.clean(text));if(!m.matches())return -1;
        int seconds=Integer.parseInt(m.group(1));return seconds<=300?seconds:-1;
    }
    void clear(){entries.clear();age=-1;pendingSince=-1;}
    void time(long next){
        if(age>=0&&next<age)clear();age=next;
        for(var e:entries.values())if(e.positive&&e.deadline==Long.MAX_VALUE)e.deadline=age+(e.seconds+1)*20L;
    }
    void observe(int id,int seconds){
        if(seconds<0||seconds>300||(!entries.containsKey(id)&&entries.size()>=16))return;
        var e=entries.computeIfAbsent(id,k->new Entry());
        if(seconds>0){
            if(e.seconds==0||seconds>e.seconds+2)e.notified=false;
            e.positive=true;
            // Labels are quantised to seconds, and the latest server age may be up to a second old.
            // The extra second avoids an early title if the final zero label isn't delivered.
            e.deadline=age<0?Long.MAX_VALUE:age+(seconds+1)*20L;
        }
        e.seconds=seconds;
    }
    int lastSeconds(int id){var e=entries.get(id);return e==null?-1:e.seconds;}
    boolean settled(int id){var e=entries.get(id);return e==null||!e.positive||e.notified;}
    void forget(int id){entries.remove(id);}
    private boolean expired(Entry e){return e.seconds==0||age>=e.deadline&&e.deadline!=Long.MAX_VALUE;}
    boolean poll(Set<Integer> nearby,long now){
        boolean candidate=false;
        for(var entry:entries.entrySet()){
            var e=entry.getValue();if(!nearby.contains(entry.getKey())||!e.positive)continue;
            if(!expired(e)){pendingSince=-1;return false;}
            if(!e.notified)candidate=true;
        }
        if(!candidate){pendingSince=-1;return false;}
        if(pendingSince<0){pendingSince=now;return false;}
        if(now-pendingSince<SETTLE_NS)return false;
        for(var entry:entries.entrySet())if(nearby.contains(entry.getKey())&&expired(entry.getValue()))entry.getValue().notified=true;
        pendingSince=-1;return true;
    }
}
