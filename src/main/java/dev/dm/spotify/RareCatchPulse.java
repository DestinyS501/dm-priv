package dev.dm.spotify;

/** One smooth, monotonic-time pulse. No ticking, world queries or title ownership. */
final class RareCatchPulse {
    enum Liquid { WATER, LAVA }
    private long start, length;
    private Liquid liquid=Liquid.WATER;
    void start(long now,double seconds,Liquid liquid){
        this.start=now;this.length=(long)(finite(seconds,1,.4,2.5)*1e9);
        this.liquid=liquid==null?Liquid.WATER:liquid;
    }
    void clear(){length=0;}
    Liquid liquid(){return liquid;}
    double opacity(long now){
        if(length==0||now<start||now-start>=length)return 0;
        return Math.pow(Math.max(0,Math.sin(Math.PI*(now-start)/(double)length)),.65);
    }
    boolean active(long now){return length>0&&now>=start&&now-start<length;}
    static double finite(double value,double fallback,double min,double max){return Double.isFinite(value)?Math.clamp(value,min,max):fallback;}
    static int sideDepth(int width,double scale){return Math.min(width/2,(int)Math.round(Math.clamp(width*.07,24,48)*scale));}
    static int verticalDepth(int height,double scale){return Math.min(height/2,(int)Math.round(Math.clamp(height*.065,18,25)*scale));}
    /** Keep the accent RGB through the transparent end to avoid a dark filtering fringe. */
    static int pixel(double t,Liquid liquid){
        int accent=liquid==Liquid.LAVA?0xFF7C24:0x17EDFF,core=liquid==Liquid.LAVA?0xFFF1CF:0xCAFFFF;
        double[] stops={0,.055,.32,.68,1};int[] alpha={255,255,206,85,0};
        int i=0;while(i<3&&t>stops[i+1])i++;
        double f=Math.clamp((t-stops[i])/(stops[i+1]-stops[i]),0,1);
        int a=(int)Math.round(alpha[i]+(alpha[i+1]-alpha[i])*f);
        int from=i==0?core:accent,to=accent;
        int rgb=0;for(int shift:new int[]{16,8,0})rgb|=(int)Math.round(((from>>shift)&255)*(1-f)+((to>>shift)&255)*f)<<shift;
        return a<<24|rgb;
    }
}
