package dev.dm.spotify;

import java.util.*;
import java.util.regex.Pattern;

/**
 * Boss kill timing per boss tier ("Voidgloom Seraph IV"): quest start from chat, boss spawn from the
 * sidebar's "Slay the boss!", kill from "SLAYER QUEST COMPLETE!". Also reads magic find from the
 * tab list's Stats widget for drop luck.
 */
final class SlayerTimer {
    private SlayerTimer(){}
    static final int RECENT=20;
    static final class Times {
        long lastKill=-1,lastQuest=-1,best=-1;int kills;
        final ArrayDeque<Long> kills20=new ArrayDeque<>(),quests20=new ArrayDeque<>();
        double avgKill(){return kills20.stream().mapToLong(Long::longValue).average().orElse(-1);}
        double avgQuest(){return quests20.stream().mapToLong(Long::longValue).average().orElse(-1);}
    }
    private static final Map<String,Times> TIMES=new LinkedHashMap<>();
    private static String bucket="";
    private static long started,spawned,completedAt;
    static final Pattern MAGIC_FIND=Pattern.compile("^Magic Find: ✯?\\s*([\\d,.]+)");

    static synchronized Times times(String bucket){return TIMES.computeIfAbsent(bucket,b->new Times());}
    static synchronized Times peek(String bucket){return TIMES.get(bucket);}
    static String bucket(){return bucket;}
    static long spawnedAt(){return spawned;}

    static synchronized void started(long now){started=now;spawned=0;}
    static synchronized void failed(){started=0;spawned=0;}
    /** Sidebar lines each tick while a quest is shown. */
    static synchronized void sidebar(String currentBucket,List<String> lines,long now){
        if(!currentBucket.isEmpty())bucket=currentBucket;
        if(spawned==0&&now-completedAt>3000&&lines.contains("Slay the boss!"))spawned=now;
    }
    static synchronized void completed(String b,long now){
        if(b.isEmpty())return;
        var t=times(b);t.kills++;
        if(spawned>0&&now>spawned){long k=now-spawned;t.lastKill=k;push(t.kills20,k);if(t.best<0||k<t.best)t.best=k;}
        if(started>0&&now>started){long q=now-started;t.lastQuest=q;push(t.quests20,q);}
        started=0;spawned=0;completedAt=now;bucket=b;
    }
    private static void push(ArrayDeque<Long> d,long v){d.addLast(v);while(d.size()>RECENT)d.removeFirst();}
    /** Best kill time saved across restarts. */
    static synchronized void restoreBest(String b,long best){if(best>0){var t=times(b);if(t.best<0||best<t.best)t.best=best;}}

    static String seconds(double ms){
        if(ms<0||!Double.isFinite(ms))return "—";
        double s=ms/1000;
        if(s<60)return String.format(Locale.ROOT,"%.1fs",s);
        long whole=Math.round(s);return whole/60+"m "+String.format(Locale.ROOT,"%02d",whole%60)+"s";
    }

    /** Tab list "Magic Find: ✯123" → settings, when auto is on. */
    static void readMagicFind(List<String> tabLines){
        var s=ProfitTrackers.settings();if(!s.magicFindAuto)return;
        for(String raw:tabLines){
            var m=MAGIC_FIND.matcher(SkyText.clean(raw).trim());
            if(m.find()){try{double v=Double.parseDouble(m.group(1).replace(",",""));if(v!=s.magicFind){s.magicFind=v;ProfitTrackers.save();}}catch(NumberFormatException ignored){}return;}
        }
    }
    /** For tests. */
    static synchronized void reset(){TIMES.clear();bucket="";started=spawned=completedAt=0;}
}
