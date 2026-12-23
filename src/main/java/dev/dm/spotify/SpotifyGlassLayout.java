package dev.dm.spotify;

/** Stable card geometry independent of song-name length; testable without Minecraft. */
final class SpotifyGlassLayout {
    private SpotifyGlassLayout() {}
    record Plan(int width,int baseHeight,int height,int artSize,int textX,int textWidth,int titleY,int artistY,int barY,int timeY,int lyricY) {}
    static Plan plan(SpotifyLook.Look look) {
        var style=look.glass();int w=(int)Math.round(style.width()),h=Math.max(92,(int)Math.ceil(style.textSize()*2+58));
        int art=look.art()?h-24:0,tx=art>0?12+art+14:16;
        int bar=h-(style.timestamps()?31:18);
        return new Plan(w,h,h+(look.lyrics()?Math.max(24,(int)Math.ceil(style.textSize()*.85+10)):0),art,tx,w-tx-16,style.artist()?14:24,
            (int)Math.ceil(16+style.textSize()*1.5),bar,bar+8,h+2);
    }
    static double fitScale(SpotifyLook.Look look,int screenW,int screenH) {
        var p=plan(look);double fit=Math.min(Math.max(1,screenW-12)/(double)p.width,Math.max(1,screenH-12)/(double)p.height);
        return Math.max(.01,Math.min(look.scale(),fit));
    }
    static double progress(long position,long duration) {return duration<=0?0:Math.clamp(position/(double)duration,0,1);}
}
