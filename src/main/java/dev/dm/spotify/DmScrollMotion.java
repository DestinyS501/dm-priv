package dev.dm.spotify;

/** Small time-based UI scroll interpolator; fractional trackpad input is retained. */
final class DmScrollMotion {
    private double position,target,limit;
    private long last;
    double position(){return position;}
    double target(){return target;}
    void limit(double value){limit=Math.max(0,Double.isFinite(value)?value:0);position=Math.clamp(position,0,limit);target=Math.clamp(target,0,limit);}
    void jump(double value){position=target=Math.clamp(Double.isFinite(value)?value:0,0,limit);last=0;}
    void wheel(double amount){if(Double.isFinite(amount))target=Math.clamp(target-amount*32,0,limit);}
    void advance(long now){
        if(last==0){last=now;return;}
        double dt=Math.clamp((now-last)/1e9,0,.1);last=now;
        if(Math.abs(target-position)<.05){position=target;return;}
        position+=(target-position)*(1-Math.exp(-dt/.055));
    }
    static double reveal(double position,int top,int height,int viewport){
        int visibleHeight=Math.min(height,viewport);
        return top<position?top:top+visibleHeight>position+viewport?top+visibleHeight-viewport:position;
    }
}
