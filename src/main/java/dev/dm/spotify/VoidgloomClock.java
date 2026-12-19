package dev.dm.spotify;

/** Server game-time clock with bounded interpolation. A stalled server cannot advance katana cooldowns indefinitely. */
final class VoidgloomClock {
    private long age=-1,sampleNs;
    private double ticks,shown,interval=20,nsPerTick=50_000_000;
    boolean sample(long tick,long now){
        boolean reset=age>=0&&tick<age;
        if(reset)clear();
        if(tick==age)return reset;
        if(age>=0){
            long delta=tick-age;
            if(delta>200){clear();reset=true;}
            else {ticks+=delta;interval=Math.min(20,delta);nsPerTick=Math.max(50_000_000d,(now-sampleNs)/(double)delta);}
        }
        age=tick;sampleNs=now;
        return reset;
    }
    double at(long now){
        if(age<0)return 0;
        shown=Math.max(shown,ticks+Math.clamp((now-sampleNs)/nsPerTick,0,interval));
        return shown/20;
    }
    boolean stale(long now){return age<0||now-sampleNs>2_500_000_000L;}
    boolean ready(){return age>=0;}
    void clear(){age=-1;sampleNs=0;ticks=shown=0;interval=20;nsPerTick=50_000_000;}
}
