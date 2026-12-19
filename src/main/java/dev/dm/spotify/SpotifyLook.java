package dev.dm.spotify;

import com.google.gson.Gson;

/**
 * Spotify HUD appearance as plain data, with the existing file formats. Pure (no Minecraft
 * classes), so migration of saved files is covered by the behaviour checks.
 *
 * spotify-dm-hud.json keeps its original fields; preset, showArt and showProgress are optional
 * additions, so a file written before 0.22.0 loads as the Classic preset with every saved value.
 * spotify-dm-tag.json (mode + colours) is unchanged.
 */
final class SpotifyLook {
    private SpotifyLook(){}
    private static final Gson JSON=new Gson();
    enum Preset { CLASSIC("Classic"),COMPACT("Compact"),DETAILED("Detailed"); final String label;Preset(String label){this.label=label;} }
    enum Mode { Palette, Rainbow, Flow }
    /** The fonts DM actually ships or uses: its bundled Apple Chancery-style font and Minecraft's. */
    enum Typeface { CHANCERY("Apple Chancery"),MINECRAFT("Minecraft"); final String label;Typeface(String label){this.label=label;} }

    /** Everything that decides how the HUD looks and where it sits. */
    record Look(Preset preset,boolean cursive,boolean background,double opacity,double scale,Double x,Double y,boolean centerX,boolean centerY,
                boolean art,boolean progress,Mode mode,String colors,boolean lyrics,boolean lyricAnimation,double lyricOffsetMs,boolean karaoke,boolean estimateWords) {
        static final Look DEFAULT=new Look(Preset.CLASSIC,true,true,.75,1,null,null,false,false,true,true,Mode.Palette,"#1DB954",false,true,0,true,true);
        Look preset(Preset v){return new Look(v,cursive,background,opacity,scale,x,y,centerX,centerY,art,progress,mode,colors,lyrics,lyricAnimation,lyricOffsetMs,karaoke,estimateWords);}
        Look cursive(boolean v){return new Look(preset,v,background,opacity,scale,x,y,centerX,centerY,art,progress,mode,colors,lyrics,lyricAnimation,lyricOffsetMs,karaoke,estimateWords);}
        Look background(boolean v){return new Look(preset,cursive,v,opacity,scale,x,y,centerX,centerY,art,progress,mode,colors,lyrics,lyricAnimation,lyricOffsetMs,karaoke,estimateWords);}
        Look opacity(double v){return new Look(preset,cursive,background,clamp(v,0,1),scale,x,y,centerX,centerY,art,progress,mode,colors,lyrics,lyricAnimation,lyricOffsetMs,karaoke,estimateWords);}
        Look scale(double v){return new Look(preset,cursive,background,opacity,clamp(v,.5,3),x,y,centerX,centerY,art,progress,mode,colors,lyrics,lyricAnimation,lyricOffsetMs,karaoke,estimateWords);}
        Look position(Double nx,Double ny){return new Look(preset,cursive,background,opacity,scale,nx,ny,centerX,centerY,art,progress,mode,colors,lyrics,lyricAnimation,lyricOffsetMs,karaoke,estimateWords);}
        Look centered(boolean cx,boolean cy){return new Look(preset,cursive,background,opacity,scale,x,y,cx,cy,art,progress,mode,colors,lyrics,lyricAnimation,lyricOffsetMs,karaoke,estimateWords);}
        Look art(boolean v){return new Look(preset,cursive,background,opacity,scale,x,y,centerX,centerY,v,progress,mode,colors,lyrics,lyricAnimation,lyricOffsetMs,karaoke,estimateWords);}
        Look progress(boolean v){return new Look(preset,cursive,background,opacity,scale,x,y,centerX,centerY,art,v,mode,colors,lyrics,lyricAnimation,lyricOffsetMs,karaoke,estimateWords);}
        Look style(Mode m,String c){return new Look(preset,cursive,background,opacity,scale,x,y,centerX,centerY,art,progress,m,c,lyrics,lyricAnimation,lyricOffsetMs,karaoke,estimateWords);}
        Look lyrics(boolean v){return new Look(preset,cursive,background,opacity,scale,x,y,centerX,centerY,art,progress,mode,colors,v,lyricAnimation,lyricOffsetMs,karaoke,estimateWords);}
        Look lyricAnimation(boolean v){return new Look(preset,cursive,background,opacity,scale,x,y,centerX,centerY,art,progress,mode,colors,lyrics,v,lyricOffsetMs,karaoke,estimateWords);}
        Look lyricOffset(double v){return new Look(preset,cursive,background,opacity,scale,x,y,centerX,centerY,art,progress,mode,colors,lyrics,lyricAnimation,Double.isFinite(v)?clamp(v,-3000,3000):0,karaoke,estimateWords);}
        Look karaoke(boolean v){return new Look(preset,cursive,background,opacity,scale,x,y,centerX,centerY,art,progress,mode,colors,lyrics,lyricAnimation,lyricOffsetMs,v,estimateWords);}
        Look estimateWords(boolean v){return new Look(preset,cursive,background,opacity,scale,x,y,centerX,centerY,art,progress,mode,colors,lyrics,lyricAnimation,lyricOffsetMs,karaoke,v);}
        boolean positioned(){return x!=null&&y!=null;}
        int[] palette(){try{return SpotifyLook.colors(colors);}catch(IllegalArgumentException e){return new int[]{0x1DB954};}}
    }
    private record Layout(Double x,Double y,Double scale,boolean centerX,boolean centerY,Boolean cursive,Boolean background,Double backgroundOpacity,
                          String preset,Boolean showArt,Boolean showProgress,Boolean showLyrics,Boolean animateLyrics,Double lyricOffsetMs,Boolean karaokeLyrics,Boolean estimateWordTiming) {}
    private record Style(Mode mode,String colors) {}

    static double clamp(double n,double min,double max){return Math.max(min,Math.min(max,n));}
    static int[] colors(String value){
        if(value==null)throw new IllegalArgumentException();
        String[] list=value.trim().split("[,\\s]+");
        if(list.length==0||list[0].isEmpty())throw new IllegalArgumentException();
        int[] colors=new int[list.length];
        for(int i=0;i<colors.length;i++){
            if(!list[i].matches("#?[0-9a-fA-F]{6}"))throw new IllegalArgumentException();
            colors[i]=Integer.parseInt(list[i].replace("#",""),16);
        }
        return colors;
    }
    /** Reads the two saved files (either may be null/missing/invalid) exactly as earlier versions did. */
    static Look parse(String layoutJson,String styleJson){
        Look look=Look.DEFAULT;
        try{
            Layout s=layoutJson==null?null:JSON.fromJson(layoutJson,Layout.class);
            if(s!=null){
                Preset preset=Preset.CLASSIC;
                if(s.preset!=null)for(var p:Preset.values())if(p.name().equalsIgnoreCase(s.preset))preset=p;
                Double x=null,y=null;
                if(s.x!=null&&s.y!=null&&Double.isFinite(s.x)&&Double.isFinite(s.y)){x=clamp(s.x,0,1);y=clamp(s.y,0,1);}
                look=new Look(preset,s.cursive==null||s.cursive,s.background==null||s.background,
                    s.backgroundOpacity!=null&&Double.isFinite(s.backgroundOpacity)?clamp(s.backgroundOpacity,0,1):.75,
                    s.scale!=null&&Double.isFinite(s.scale)?clamp(s.scale,0.5,3):1,x,y,s.centerX,s.centerY,
                    s.showArt==null||s.showArt,s.showProgress==null||s.showProgress,look.mode,look.colors,Boolean.TRUE.equals(s.showLyrics),s.animateLyrics==null||s.animateLyrics,
                    s.lyricOffsetMs!=null&&Double.isFinite(s.lyricOffsetMs)?clamp(s.lyricOffsetMs,-3000,3000):0,s.karaokeLyrics==null||s.karaokeLyrics,s.estimateWordTiming==null||s.estimateWordTiming);
            }
        }catch(RuntimeException ignored){/* Invalid layout falls back to the default, as before. */}
        try{
            Style loaded=styleJson==null?null:JSON.fromJson(styleJson,Style.class);
            if(loaded!=null){
                int[] colors=colors(loaded.colors);
                if(loaded.mode!=null&&(loaded.mode!=Mode.Flow||colors.length==2))look=look.style(loaded.mode,loaded.colors);
            }
        }catch(RuntimeException ignored){}
        return look;
    }
    static String layoutJson(Look look){
        return JSON.toJson(new Layout(look.x,look.y,look.scale,look.centerX,look.centerY,look.cursive,look.background,look.opacity,look.preset.name(),look.art,look.progress,look.lyrics,look.lyricAnimation,look.lyricOffsetMs,look.karaoke,look.estimateWords));
    }
    static String styleJson(Look look){return JSON.toJson(new Style(look.mode,look.colors));}
}
