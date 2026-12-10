package dev.dm.spotify;

/** Small affine transforms and eight solid rectangles; no image filters or particles. */
final class FocusLockMotion {
    static final double MAX_ZOOM=1.12,MAX_PAD=9;
    private static double ease(double t){t=Math.clamp(t,0,1);return 1-Math.pow(1-t,3);}
    static double zoom(double seconds){return 1+0.12*(1-ease(seconds/0.3));}
    static double bracketOpacity(double seconds){
        if(seconds<0||seconds>=0.7)return 0;
        return ease(seconds/0.25)*(1-Math.clamp((seconds-0.36)/0.34,0,1));
    }
    static double pad(double seconds){return (16+38*(1-ease(seconds/0.25)))/6;}
    static double lift(double seconds){return ease((seconds-1.7)/0.3);}
    static float fit(double savedScale,int width,int height,int textWidth,int lineHeight){
        return (float)Math.min(savedScale*2.4,Math.min(Math.max(1,width-16)/(textWidth*MAX_ZOOM+2*MAX_PAD),
            Math.max(1,height-16)/(lineHeight*MAX_ZOOM+2*MAX_PAD)));
    }
    static int margin(float scale,int span){return (int)Math.ceil(scale*(MAX_PAD+span*(MAX_ZOOM-1)/2));}
}
