package dev.dm.spotify;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

/** A rolling five-minute pace in real time, measured only from server-confirmed completions. */
final class SlayerRate {
    private static final long WINDOW=300_000_000_000L;
    private record Point(long time,long meter,long kill) {}
    private final Deque<Long> kills=new ArrayDeque<>();
    private final Deque<Point> meters=new ArrayDeque<>();
    private long killId,meterKillId=-1,lastKill;

    void kill(long now){
        if(killId>0&&now<=lastKill)return;
        killId++;lastKill=now;kills.addLast(now);prune(now);
    }
    void meter(long value,long now){
        // Attach one RNG reading to each completion, never a menu or cached profile load.
        if(value<0||killId==0||meterKillId==killId||now<lastKill||now-lastKill>5_000_000_000L)return;
        meterKillId=killId;
        if(!meters.isEmpty()&&value<meters.getLast().meter)meters.clear(); // A drop/reset starts a new baseline.
        meters.addLast(new Point(lastKill,value,killId));prune(now);
    }
    void clear(){kills.clear();meters.clear();killId=0;meterKillId=-1;lastKill=0;}
    private void prune(long now){
        long cutoff=now-WINDOW;
        while(!kills.isEmpty()&&kills.getFirst()<cutoff)kills.removeFirst();
        while(!meters.isEmpty()&&meters.getFirst().time<cutoff)meters.removeFirst();
    }
    boolean paused(long now){return killId>0&&now-lastKill>WINDOW;}
    boolean recentKill(long now){return killId>0&&now>=lastKill&&now-lastKill<5_000_000_000L;}
    double killsPerHour(long now){
        prune(now);
        if(paused(now))return 0;
        if(kills.size()<3||now<=kills.getFirst())return Double.NaN;
        // The first observed kill is a baseline; its preceding quest duration is unknown.
        return (kills.size()-1)*3_600_000_000_000.0/(now-kills.getFirst());
    }
    double etaSeconds(long current,long goal,long now){
        if(current<0||goal<=0)return Double.NaN;
        if(current>=goal)return 0;
        prune(now);
        if(meters.size()<3||now<=meters.getFirst().time)return Double.NaN;
        var first=meters.getFirst();var last=meters.getLast();
        long gained=last.meter-first.meter;
        if(gained<=0)return Double.NaN;
        return ((double)goal-current)*((now-first.time)/1e9)/gained;
    }
    double bossesRemaining(long current,long goal,long now){
        if(current<0||goal<=0)return Double.NaN;if(current>=goal)return 0;
        prune(now);if(paused(now)||meters.size()<3)return Double.NaN;
        long gained=meters.getLast().meter-meters.getFirst().meter;
        long completed=meters.getLast().kill-meters.getFirst().kill;
        return gained>0&&completed>0?Math.ceil((goal-(double)current)*completed/gained):Double.NaN;
    }
    static String duration(double seconds){
        if(!Double.isFinite(seconds)||seconds<0)return "Collecting…";
        long total=(long)Math.ceil(seconds);
        if(total>=86400)return String.format(Locale.US,"%dd %dh",total/86400,(total/3600)%24);
        if(total>=3600)return String.format(Locale.US,"%dh %dm",total/3600,(total/60)%60);
        if(total>=60)return String.format(Locale.US,"%dm %ds",total/60,total%60);
        return total+"s";
    }
}
