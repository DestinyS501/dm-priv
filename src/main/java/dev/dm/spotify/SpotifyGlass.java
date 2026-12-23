package dev.dm.spotify;

import foo.starred.cascade.graphics.font.CascadeFonts;
import foo.starred.cascade.graphics.geometry.CascadeGeometricColor;
import foo.starred.cascade.graphics.geometry.CascadeGeometricOffset;
import foo.starred.cascade.graphics.geometry.CascadeGeometricRadius;
import foo.starred.cascade.graphics.extensions.blur.BlurExtensionsKt;
import foo.starred.cascade.graphics.extensions.circle.CircleExtensionsKt;
import foo.starred.cascade.graphics.extensions.image.ImageExtensionsKt;
import foo.starred.cascade.graphics.extensions.rectangle.rounded.RoundedRectangleExtensionKt;
import foo.starred.cascade.graphics.extensions.shadow.DropShadowExtensionsKt;
import foo.starred.cascade.graphics.states.impl.image.data.CascadeImageFilter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import java.util.LinkedHashMap;
import java.util.Map;

/** DM's own music-card layout, using Cascade's licensed renderer. No playback or network work here. */
final class SpotifyGlass {
    private SpotifyGlass() {}
    private record Prepared(CascadeGeometricRadius radius,int[] gradient,int[] text,int progress) {}
    private record TextKey(String text,int width,float size,boolean clean,boolean cursive) {}
    private static <K,V> Map<K,V> bounded(int maximum){return new LinkedHashMap<>(16,.75f,true){@Override protected boolean removeEldestEntry(Map.Entry<K,V> eldest){return size()>maximum;}};}
    private static final Map<SpotifyGlassStyle,Prepared> MATERIALS=bounded(32);
    private static final Map<TextKey,String> FITTED=bounded(96);
    private static final Map<Long,String> CLOCKS=bounded(128);
    private static boolean failed;
    static boolean available(){return !failed;}
    static void failed(Throwable failure){
        if(!failed)org.slf4j.LoggerFactory.getLogger("DM").warn("Music glass renderer unavailable; using the basic card",failure);
        failed=true;
    }
    private static Prepared material(SpotifyGlassStyle s){return MATERIALS.computeIfAbsent(s,v->new Prepared(new CascadeGeometricRadius((float)v.corners()),SpotifyLook.colors(v.gradient()),SpotifyLook.colors(v.textColors()),SpotifyLook.colors(v.progressColor())[0]));}
    private static int alpha(int rgb,double opacity){return ((int)Math.round(Math.clamp(opacity,0,1)*255)<<24)|(rgb&0xFFFFFF);}
    private static CascadeGeometricColor solid(int c){return new CascadeGeometricColor(c);}
    private static void round(GuiGraphicsExtractor g,float x,float y,float w,float h,int color,float radius){round(g,x,y,w,h,solid(color),new CascadeGeometricRadius(radius),false);}
    private static void round(GuiGraphicsExtractor g,float x,float y,float w,float h,CascadeGeometricColor color,CascadeGeometricRadius radius,boolean outlined){RoundedRectangleExtensionKt.roundedRectangle(g,x,y,w,h,color,radius,outlined,null,null,null);}
    private static void circle(GuiGraphicsExtractor g,float x,float y,float radius,int color){CircleExtensionsKt.circle(g,x,y,radius,color,null,null);}

    static void draw(GuiGraphicsExtractor g,SpotifyLook.Look look,SpotifyHud.Content content,boolean effects){
        var s=look.glass();var m=material(s);var p=SpotifyGlassLayout.plan(look);int w=p.width(),h=p.height();
        if(look.background()){
            if(effects&&s.shadow())DropShadowExtensionsKt.dropShadow(g,0,0,w,h,new CascadeGeometricOffset(0,3),10,0,0x50000000,m.radius,null,null,null);
            if(effects&&s.blur()>0)BlurExtensionsKt.blur(g,0,0,w,h,0,m.radius,(float)s.blur(),null,null,null);
            int[] colors=s.albumColors()?SpotifyArtwork.palette(content.art()):m.gradient;
            int a=SpotifyArtworkPalette.darkTint(colors[0],s.tint()),b=SpotifyArtworkPalette.darkTint(colors[1],s.tint());
            var gradient=new CascadeGeometricColor(alpha(a,look.opacity()),alpha(SpotifyArtworkPalette.blend(a,b,.25),look.opacity()),alpha(b,look.opacity()),alpha(b,look.opacity()));
            round(g,0,0,w,h,gradient,m.radius,false);
            if(s.border()>0)round(g,.5f,.5f,w-1,h-1,new CascadeGeometricColor(alpha(0xFFFFFF,s.border()),alpha(0xFFFFFF,s.border()*.35)),m.radius,true);
        }
        if(p.artSize()>0){
            float ar=Math.min((float)s.corners()*.72f,12),ay=(p.baseHeight()-p.artSize())/2f;
            if(SpotifyArtwork.ready(content.art()))ImageExtensionsKt.image(g,SpotifyArtwork.texture(),12,ay,p.artSize(),p.artSize(),0,0,1,1,solid(0xFFFFFFFF),new CascadeGeometricRadius(ar),CascadeImageFilter.LINEAR,null,null,null);
            else{
                round(g,12,ay,p.artSize(),p.artSize(),0xCC334352,ar);
                text(g,"♪",12+p.artSize()/2f-8,ay+p.artSize()/2f-12,24,0xFFE2EDF0,look);
            }
            if(s.statusDot()){
                float dx=12+p.artSize()-1,dy=ay+1;double breathe=.75+.2*Math.sin(System.nanoTime()/9e8);
                circle(g,dx,dy,6,alpha(0x94C9CD,.16));circle(g,dx,dy,4.5f,alpha(0xA9DDE0,breathe));
            }
        }
        float size=(float)s.textSize();
        String title=fit(content.title(),p.textWidth(),size,look);
        text(g,title,p.textX(),p.titleY(),size,0xFF000000|m.text[0],look);
        if(s.artist()&&!content.artist().isBlank())text(g,fit(content.artist(),p.textWidth(),size*.85f,look),p.textX(),p.artistY(),size*.85f,alpha(m.text[1],.9),look);
        if(look.progress()&&content.duration()>0){
            float by=p.barY(),fill=(float)(p.textWidth()*SpotifyGlassLayout.progress(content.position(),content.duration()));
            round(g,p.textX(),by,p.textWidth(),3.2f,alpha(m.progress,.22),1.6f);
            if(fill>0)round(g,p.textX(),by,Math.max(1,fill),3.2f,alpha(m.progress,.85),Math.min(1.6f,fill/2));
            float dot=p.textX()+fill;circle(g,dot,by+1.6f,5.2f,alpha(m.progress,.12));circle(g,dot,by+1.6f,3.3f,alpha(m.progress,1));
        }
        if(s.timestamps()&&content.duration()>0){
                String elapsed=clock(content.position()),total=clock(content.duration());float ts=Math.max(10,size*.72f);
                text(g,elapsed,p.textX(),p.timeY(),ts,alpha(m.text[1],.87),look);
                text(g,total,p.textX()+p.textWidth()-width(total,ts,look),p.timeY(),ts,alpha(m.text[1],.87),look);
        }
        if(look.lyrics()&&content.lyric()!=null)lyrics(g,look,content,p,m);
    }
    private static String clock(long ms){return CLOCKS.computeIfAbsent(Math.max(0,ms/1000),n->SpotifyHud.time(n*1000));}
    private static float width(String value,float size,SpotifyLook.Look look){
        if(look.glass().cleanFont())return CascadeFonts.INSTANCE.getSans().width(value,size,true);
        float scale=size/(look.cursive()?14:9);return Minecraft.getInstance().font.width(SpotifyHud.styled(value,look.cursive()))*scale;
    }
    private static void text(GuiGraphicsExtractor g,String value,float x,float y,float size,int color,SpotifyLook.Look look){
        if(look.glass().cleanFont()){CascadeFonts.INSTANCE.getSans().extract(g,value,x,y,color,false,size,true);return;}
        var pose=g.pose();pose.pushMatrix();try{pose.translate(x,y);float scale=size/(look.cursive()?14:9);pose.scale(scale,scale);g.text(Minecraft.getInstance().font,SpotifyHud.styled(value,look.cursive()),0,0,color,false);}finally{pose.popMatrix();}
    }
    private static String fit(String value,int max,float size,SpotifyLook.Look look){
        var key=new TextKey(value,max,size,look.glass().cleanFont(),look.cursive());
        return FITTED.computeIfAbsent(key,k->{
            if(width(value,size,look)<=max)return value;
            int end=value.length();while(end>0&&width(value.substring(0,end)+"…",size,look)>max)end=value.offsetByCodePoints(end,-1);
            return value.substring(0,end)+"…";
        });
    }
    private record LyricKey(String raw,String fitted,float size,boolean clean,boolean cursive) {}
    private static LyricKey lyricKey;
    private static float[] lyricAdvances;
    private static float advance(int index,SpotifyLook.Look look){
        int n=Math.clamp(index,0,lyricKey.fitted.length());if(lyricAdvances[n]<0)lyricAdvances[n]=width(lyricKey.fitted.substring(0,n),lyricKey.size,look);return lyricAdvances[n];
    }
    private static void lyrics(GuiGraphicsExtractor g,SpotifyLook.Look look,SpotifyHud.Content c,SpotifyGlassLayout.Plan p,Prepared m){
        var line=c.lyric();var highlight=look.karaoke()?LyricHighlight.at(line,look.estimateWords()):null;
        String marker=highlight!=null&&highlight.estimated()?"~ ":"";float size=Math.max(10,(float)look.glass().textSize()*.85f);
        String fitted=fit(marker+line.text(),p.width()-32,size,look);
        var key=new LyricKey(line.text(),fitted,size,look.glass().cleanFont(),look.cursive());
        if(!key.equals(lyricKey)){lyricKey=key;lyricAdvances=new float[fitted.length()+1];java.util.Arrays.fill(lyricAdvances,-1);}
        double t=LyricsTimeline.entrance(line.position(),line.at(),!look.karaoke()&&look.lyricAnimation());double ease=1-Math.pow(1-t,3);
        float y=p.lyricY()+(float)((1-ease)*3);int neutral=look.karaoke()?alpha(m.text[1],.58):alpha(SpotifyHud.color(look,0),ease*.9);
        text(g,fitted,16,y,size,neutral,look);
        if(highlight==null||!look.karaoke())return;
        int markerLength=marker.length(),from=markerLength+highlight.from(),to=markerLength+highlight.to();
        float done=advance(from,look)+(advance(to,look)-advance(from,look))*(float)highlight.fraction();
        int right=(int)Math.ceil(Math.min(p.width()-16,16+done));
        if(right<=16)return;
        g.enableScissor(16,(int)Math.floor(y),right,(int)Math.ceil(y+size+4));
        try{text(g,fitted,16,y,size,SpotifyHud.color(look,0),look);}finally{g.disableScissor();}
    }
}
