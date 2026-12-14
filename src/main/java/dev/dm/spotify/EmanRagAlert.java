package dev.dm.spotify;

/** One brief notification, independent of screens and the next phase's title. */
final class EmanRagAlert {
    record Layout(int x,int y,int width,int height,double scale){}
    private boolean active;
    private long started;
    void trigger(long now){active=true;started=now;}
    void clear(){active=false;started=0;}
    double alpha(long now,double seconds){
        if(!active||now<started)return 0;
        double t=(now-started)/1e9,d=EmanSkipState.finite(seconds,1.35,.5,3);
        return t>=d?0:Math.min(1,Math.min(t/.04,(d-t)/.25));
    }
    static Layout layout(int width,int height,double size){
        double scale=Math.max(.05,Math.min(EmanSkipState.finite(size,1.6,.5,4)*1.15,Math.min(Math.max(1,width-16)/190d,Math.max(1,height-16)/40d)));
        int w=(int)Math.ceil(190*scale),h=(int)Math.ceil(40*scale);
        return new Layout(Math.max(0,(width-w)/2),(int)Math.clamp(height*.06,0,Math.max(0,height-h)),w,h,scale);
    }
}
