package dev.dm.spotify;

/** Tracks game age from server packets; caps interpolation at one observed packet interval. */
final class RogueClock {
    private long age=-1, sampleNs;
    private double nsPerTick=50_000_000, interval=20, deadline=Double.NaN;
    private boolean waiting;
    private long activatedNs;
    void sample(long tick,long now){
        if(age>=0&&tick<age){clear();}
        if(tick==age)return;
        if(age>=0){
            long delta=tick-age;
            if(delta>0 && delta<=200){
                interval=delta;
                nsPerTick=Math.max(50_000_000d,(now-sampleNs)/(double)delta);
            }
        }
        age=tick;sampleNs=now;
        if(waiting){deadline=tick+Math.max(0,600-(now-activatedNs)/nsPerTick);waiting=false;}
    }
    private double estimated(long now){return age+Math.clamp((now-sampleNs)/nsPerTick,0,interval);}
    void activate(long now){
        activatedNs=now;waiting=age<0||now-sampleNs>5_000_000_000L;
        deadline=waiting?Double.NaN:estimated(now)+600;
    }
    boolean expired(long now){
        // Require server evidence at the boundary; interpolation alone cannot prove a stalled tick occurred.
        return !Double.isNaN(deadline)&&age>=Math.floor(deadline);
    }
    boolean due(long now,boolean recentlyHeardServer){
        if(expired(now))return true;
        if(!recentlyHeardServer||(!waiting&&Double.isNaN(deadline)))return false;
        if(!waiting&&now-sampleNs<5_000_000_000L)return false;
        // Estimate only when time updates are absent but other server traffic is still arriving.
        return waiting ? now-activatedNs>=600*nsPerTick
            : age+(now-sampleNs)/nsPerTick>=deadline;
    }
    void clear(){age=-1;waiting=false;deadline=Double.NaN;interval=20;nsPerTick=50_000_000;}
}
