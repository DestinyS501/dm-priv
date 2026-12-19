package dev.dm.spotify;

/** Overlay addressing and inverse-alpha blend math, independent of the renderer. */
final class HurtFlashStyle {
    static final int HOT_PINK=0xFF2EB2;
    static final int CUSTOM_ROW=1;
    private HurtFlashStyle(){}
    static double strength(double value){return Double.isFinite(value)?Math.clamp(value,0,1):.5;}
    static int pixel(int rgb,double strength){
        // Vanilla's entity shader mixes overlay RGB -> texture RGB by overlay alpha.
        int alpha=(int)Math.round((1-strength(strength))*255);
        return alpha<<24|rgb&0xFFFFFF;
    }
    static int coordinates(int original,boolean enabled,boolean mob){
        // Redirect only vanilla's hurt/death row. White flashes and no-overlay stay untouched.
        return enabled&&mob&&(original>>>16)==3?(original&0xFFFF)|(CUSTOM_ROW<<16):original;
    }
}
