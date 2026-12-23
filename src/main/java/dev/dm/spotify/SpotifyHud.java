package dev.dm.spotify;

import com.google.gson.Gson;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import dev.dm.spotify.SpotifyLook.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Spotify HUD. Classic is the original "[Spotify] title" line and stays the default for existing
 * users. Compact and Detailed are opt-in cards with square artwork, separate song and artist
 * lines and a slim progress bar. The whole appearance is one immutable {@link Look}, so the
 * editor can draw the saved HUD and the edit side by side. Timed lyrics and artwork
 * use separate bounded workers, so neither can delay Spotify command replies.
 */
final class SpotifyHud {
    private static final Path FILE=FabricLoader.getInstance().getConfigDir().resolve("spotify-dm-hud.json");
    private static final Path STYLE_FILE=FILE.resolveSibling("spotify-dm-tag.json");
    private static final Gson JSON=new Gson();
    private static final String TAG="[Spotify]";
    private static final long START=System.nanoTime();
    private static Look saved=Look.DEFAULT;
    private static SpotifyService service;
    static Look saved(){return saved;}
    static SpotifyService service(){return service;}

    private static boolean legacyEnabled;
    static boolean enabled(){return ModulePreferences.enabled(ModulePreferences.Feature.SPOTIFY_HUD,legacyEnabled);}
    static void toggle(){ModulePreferences.set(ModulePreferences.Feature.SPOTIFY_HUD,!enabled());}
    static void initialize(SpotifyService spotify) {
        service=spotify;
        legacyEnabled=spotify.linked();
        saved=load();
        SpotifyArtwork.initialize();
        SpotifyLyrics.initialize();
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            boolean active=enabled()&&mc.level!=null&&mc.player!=null;
            service.setHudActive(active);
            SpotifyLyrics.update(active&&saved.lyrics(),active?service.track():SpotifyService.Track.NONE);
        });
        service.startHud();
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("spotify_dm","spotify"),(g,delta)-> {
            var mc=Minecraft.getInstance();
            if(!enabled()||mc.player==null||mc.level==null||mc.gui.hud.isHidden()||mc.gui.screen() instanceof DmStudio)return;
            drawLive(g,saved);
        });
    }
    private static Look load(){
        String layout=null,style=null;
        try{if(Files.exists(FILE))layout=Files.readString(FILE);}catch(Exception ignored){}
        try{if(Files.exists(STYLE_FILE))style=Files.readString(STYLE_FILE);}catch(Exception ignored){}
        return SpotifyLook.parse(layout,style);
    }
    /** Saves a look; the tag style file is only rewritten when the style itself changed. */
    static boolean apply(Look look){
        try {
            Files.createDirectories(FILE.getParent());
            Path tmp=FILE.resolveSibling(FILE.getFileName()+".tmp");
            Files.writeString(tmp,SpotifyLook.layoutJson(look));
            Files.move(tmp,FILE,StandardCopyOption.REPLACE_EXISTING);
            if(look.mode()!=saved.mode()||!look.colors().equals(saved.colors())){
                Path styleTmp=STYLE_FILE.resolveSibling(STYLE_FILE.getFileName()+".tmp");
                Files.writeString(styleTmp,SpotifyLook.styleJson(look));
                Files.move(styleTmp,STYLE_FILE,StandardCopyOption.REPLACE_EXISTING);
            }
            saved=look;return true;
        } catch(Exception e) {DmChat.send("Could not save the Spotify HUD.");return false;}
    }
    static void openEditor(){SpotifyStudio.open();}
    /** Saved HUD with the live song (or a sample), for the /dm HUDs preview pane. */
    static void preview(GuiGraphicsExtractor g){draw(g,saved,content(saved,true));}

    // ---- content ----------------------------------------------------------------------------------
    /** What to show: the live track, or a clearly marked sample when nothing is playing. */
    record Content(String title,String artist,String art,long position,long duration,boolean sample,SpotifyLyrics.Frame lyric) {}
    static final Content SAMPLE=new Content("Song title","Artist","",83_000,210_000,true,null);
    static Content content(Look look,boolean allowSample){
        var t=service==null?SpotifyService.Track.NONE:service.track();long now=System.nanoTime();
        if(t.fresh(now)){
            if(look.preset()!=Preset.CLASSIC&&(look.art()||look.preset()==Preset.GLASS&&look.glass().albumColors()))SpotifyArtwork.request(t.artUrl());
            var line=look.lyrics()?SpotifyLyrics.frame(t,now,look.lyricOffsetMs()):null;
            if(line==null&&look.lyrics()&&allowSample)line=SpotifyLyrics.sample(now);
            return new Content(t.title(),t.artist(),t.artUrl(),t.positionMs(now),t.durationMs(),false,line);
        }
        String title=service==null?"":service.hudTitle();
        if(!title.isBlank())return new Content(title,"","",0,0,false,look.lyrics()&&allowSample?SpotifyLyrics.sample(now):null);
        return allowSample?new Content(SAMPLE.title,SAMPLE.artist,SAMPLE.art,SAMPLE.position,SAMPLE.duration,true,look.lyrics()?SpotifyLyrics.sample(now):null):null;
    }
    private static void drawLive(GuiGraphicsExtractor g,Look look){
        var c=content(look,false);
        if(c==null||c.title.isBlank())return;
        draw(g,look,c);
    }

    // ---- geometry ---------------------------------------------------------------------------------
    static Component styled(String text,boolean cursive){
        return Component.literal(text).withStyle(s->s.withFont(cursive
            ?new FontDescription.Resource(Identifier.fromNamespaceAndPath("spotify_dm","chancery"))
            :FontDescription.DEFAULT));
    }
    private static int textWidth(String text,boolean cursive){return Minecraft.getInstance().font.width(styled(text,cursive));}
    private static int textHeight(boolean cursive){return cursive?14:9;}
    private static int guiScale(){return Math.max(1,Minecraft.getInstance().getWindow().getGuiScale());}
    /** Whole-pixel scale steps keep the font crisp, as in the original HUD. */
    private static int pixelStep(Look look){int gui=guiScale();return (int)clamp(Math.round(look.scale()*gui),(gui+1)/2,3*gui);}
    static double renderScale(Look look){if(look.preset()==Preset.GLASS){var window=Minecraft.getInstance().getWindow();return SpotifyGlassLayout.fitScale(look,window.getGuiScaledWidth(),window.getGuiScaledHeight());}return (double)pixelStep(look)/guiScale();}
    private static double clamp(double n,double min,double max){return Math.max(min,Math.min(max,n));}
    static int[] parse(String value){return SpotifyLook.colors(value);}
    /** The saved tag colours/gradient, animated exactly as before. */
    static int color(Look look,double offset){
        double step=(System.nanoTime()-START)/4e9+offset;
        if(look.mode()==Mode.Rainbow)return java.awt.Color.HSBtoRGB((float)((step/3)%1),0.78f,1);
        int[] palette=look.palette();
        if(palette.length==1)return 0xff000000|palette[0];
        int a,b;double t;
        if(look.mode()==Mode.Flow){a=palette[0];b=palette[1];t=(1-Math.cos(step*Math.PI))/2;}
        else{int i=(int)(Math.floor(step)%palette.length);a=palette[i];b=palette[(i+1)%palette.length];t=step-Math.floor(step);}
        int result=0xff000000;
        for(int shift:new int[]{16,8,0}){int lo=(a>>shift)&255,hi=(b>>shift)&255;result|=((int)Math.round(lo+(hi-lo)*t))<<shift;}
        return result;
    }
    private static String fit(String text,int width,boolean cursive){
        if(textWidth(text,cursive)<=width)return text;
        int end=text.length();
        while(end>0&&textWidth(text.substring(0,end)+"…",cursive)>width)end=text.offsetByCodePoints(end,-1);
        return text.substring(0,end)+"…";
    }
    private static String classicTitle(Look look,String title,int screenW){
        int maxWidth=Math.min(220,Math.max(0,(int)((screenW-16)/renderScale(look))-textWidth(TAG+" ",look.cursive())));
        return fit(title,maxWidth,look.cursive());
    }
    /** Unscaled size of the HUD content: {width, height}. */
    static int[] size(Look look,Content c,int screenW){
        if(look.preset()==Preset.GLASS){var plan=SpotifyGlassLayout.plan(look);return new int[]{plan.width(),plan.height()};}
        int[] size=baseSize(look,c,screenW);
        if(look.lyrics())size[1]+=3+(int)Math.ceil(textHeight(look.cursive())*lyricScale(look))+4;
        return size;
    }
    private static double lyricScale(Look look){return Math.max(1,Math.round(pixelStep(look)*.75))/(double)pixelStep(look);}
    private static int[] baseSize(Look look,Content c,int screenW){
        boolean cur=look.cursive();int th=textHeight(cur);
        return switch(look.preset()){
            case GLASS->{var plan=SpotifyGlassLayout.plan(look);yield new int[]{plan.width(),plan.baseHeight()};}
            case CLASSIC->new int[]{textWidth(TAG+" "+classicTitle(look,c.title,screenW),cur),th};
            case COMPACT->{
                int text=Math.max(40,Math.min(140,Math.max(textWidth(c.title,cur),textWidth(c.artist.isEmpty()?" ":c.artist,cur))));
                int content=th*2+2+(look.progress()&&c.duration>0?5:0),art=look.art()?content:0;
                yield new int[]{4+(art>0?art+5:0)+text+4,4+content+4};
            }
            case DETAILED->{
                int text=Math.max(80,Math.min(170,Math.max(textWidth(c.title,cur)+2,textWidth(c.artist.isEmpty()?" ":c.artist,cur))));
                int lines=th*2+4+(look.progress()&&c.duration>0?14:0),art=look.art()?Math.max(lines,cur?44:36):0;
                yield new int[]{6+(art>0?art+7:0)+text+6,6+Math.max(lines,art)+6};
            }
        };
    }
    /** {x, y, width, height} on a screen of this size (scaled). */
    static int[] bounds(Look look,Content c,int screenW,int screenH){
        int[] s=size(look,c,screenW);double k=renderScale(look);
        int w=(int)Math.ceil(s[0]*k),h=(int)Math.ceil(s[1]*k);
        int x=look.centerX()?Math.max(0,(screenW-w)/2):(int)clamp(look.positioned()?look.x()*screenW:8,0,Math.max(0,screenW-w));
        int y=look.centerY()?Math.max(0,(screenH-h)/2):(int)clamp(look.positioned()?look.y()*screenH:screenH-52,0,Math.max(0,screenH-h));
        return new int[]{x,y,w,h};
    }

    // ---- drawing ----------------------------------------------------------------------------------
    static void draw(GuiGraphicsExtractor g,Look look,Content c){
        int[] b=bounds(look,c,g.guiWidth(),g.guiHeight());
        drawAt(g,look,c,b[0],b[1],g.guiWidth());
    }
    /** Draws the HUD with its top-left at (x, y), at the look's crisp pixel scale. */
    static void drawAt(GuiGraphicsExtractor g,Look look,Content c,int x,int y,int screenW){drawAt(g,look,c,x,y,screenW,true);}
    static void drawAt(GuiGraphicsExtractor g,Look look,Content c,int x,int y,int screenW,boolean effects){
        var pose=g.pose();pose.pushMatrix();
        try{
            pose.translate(x,y);float k=(float)renderScale(look);pose.scale(k,k);
            switch(look.preset()){
                case CLASSIC->classic(g,look,classicTitle(look,c.title,screenW));
                case COMPACT->card(g,look,c,false,screenW);
                case DETAILED->card(g,look,c,true,screenW);
                case GLASS->{
                    if(SpotifyGlass.available())try{SpotifyGlass.draw(g,look,c,effects);}catch(RuntimeException|LinkageError failure){SpotifyGlass.failed(failure);card(g,look,c,true,screenW);}
                    else card(g,look,c,true,screenW);
                }
            }
            if(look.lyrics()&&c.lyric!=null&&(look.preset()!=Preset.GLASS||!SpotifyGlass.available()))lyric(g,look,c,screenW);
        }finally{pose.popMatrix();}
    }
    private static void shade(GuiGraphicsExtractor g,Look look,int left,int top,int right,int bottom){
        if(!look.background())return;
        int shade=((int)Math.round(look.opacity()*255)<<24)|0x10141C;
        // Three solid rectangles make a small, crisp corner radius without extra textures.
        g.fill(left+1,top,right-1,bottom,shade);g.fill(left,top+1,left+1,bottom-1,shade);g.fill(right-1,top+1,right,bottom-1,shade);
    }
    /** The original HUD, unchanged. */
    private static void classic(GuiGraphicsExtractor g,Look look,String title){
        var font=Minecraft.getInstance().font;boolean cur=look.cursive();
        if(look.background()){
            int right=textWidth(TAG+" "+title,cur)+4,bottom=textHeight(cur)+3;
            int shade=((int)Math.round(look.opacity()*255)<<24)|0x10141C;
            g.fill(-2,-3,right-2,bottom,shade);g.fill(-3,-2,-2,bottom-1,shade);g.fill(right-2,-2,right-1,bottom-1,shade);
        }
        int left=0;
        for(int i=0;i<TAG.length();i++){
            String letter=TAG.substring(i,i+1);
            g.text(font,styled(letter,cur),left,0,color(look,i*0.07),!cur);
            left+=textWidth(letter,cur);
        }
        g.text(font,styled(title,cur),left+textWidth(" ",cur),0,0xFFFFFFFF,!cur);
    }
    private static void card(GuiGraphicsExtractor g,Look look,Content c,boolean detailed,int screenW){
        var font=Minecraft.getInstance().font;boolean cur=look.cursive();int th=textHeight(cur);
        int[] s=baseSize(look,c,screenW);int pad=detailed?6:4;
        shade(g,look,0,0,s[0],s[1]);
        boolean bar=look.progress()&&c.duration>0;
        int content=s[1]-pad*2,art=look.art()?(detailed?Math.max(content,cur?44:36):content):0;
        if(detailed&&look.art())art=content;
        int tx=pad;
        if(art>0){SpotifyArtwork.draw(g,c.art,pad,pad,art,color(look,0)&0xFFFFFF);tx+=art+(detailed?7:5);}
        int textW=s[0]-tx-pad;
        int ty=pad+(detailed?1:0);
        g.text(font,styled(fit(c.title,textW,cur),cur).copy().withStyle(st->st.withBold(detailed&&!cur)),tx,ty,0xFFFFFFFF,!cur);
        String artist=c.artist.isEmpty()?(c.sample?"Artist":""):c.artist;
        if(!artist.isEmpty())g.text(font,styled(fit(artist,textW,cur),cur),tx,ty+th+(detailed?3:2),0xFFB8BCC8,!cur);
        if(bar){
            double f=Math.max(0,Math.min(1,c.position/(double)c.duration));
            int by=ty+th*2+(detailed?7:4),bh=detailed?3:2,filled=(int)Math.round(textW*f);
            g.fill(tx,by,tx+textW,by+bh,0x55FFFFFF);
            // Fill follows the saved tag colours, in small segments so gradients stay visible.
            for(int i=0;i<filled;i+=4)g.fill(tx+i,by,tx+Math.min(filled,i+4),by+bh,color(look,i/(double)Math.max(1,textW)*0.6));
            if(detailed){
                String a=time(c.position),b=time(c.duration);int ly=by+bh+2;
                var pose=g.pose();pose.pushMatrix();pose.translate(tx,ly);pose.scale(.75f,.75f);
                g.text(font,a,0,0,0xFF9CA0AC,false);g.text(font,b,(int)(textW/.75f)-font.width(b),0,0xFF9CA0AC,false);pose.popMatrix();
            }
        }
    }
    private record LyricText(String text,int width,boolean cursive,boolean estimated,String fitted,String marker,Component component,int[] advances){
        int advance(int rawIndex){
            int index=Math.clamp(rawIndex,0,fitted.length());
            if(advances[index]<0)advances[index]=textWidth(marker+fitted.substring(0,index),cursive);
            return advances[index];
        }
    }
    private static LyricText lyricText;
    private static void lyric(GuiGraphicsExtractor g,Look look,Content c,int screenW){
        var line=c.lyric;int[] base=baseSize(look,c,screenW);double k=lyricScale(look);
        int width=Math.max(1,(int)(base[0]/k)-8);boolean cur=look.cursive();
        var highlight=look.karaoke()?LyricHighlight.at(line,look.estimateWords()):null;
        boolean estimated=highlight!=null&&highlight.estimated();
        if(lyricText==null||!lyricText.text.equals(line.text())||lyricText.width!=width||lyricText.cursive!=cur||lyricText.estimated!=estimated){
            String marker=estimated?"~ ":"",fitted=fit(line.text(),Math.max(1,width-textWidth(marker,cur)),cur);
            int[] advances=new int[fitted.length()+1];java.util.Arrays.fill(advances,-1);
            lyricText=new LyricText(line.text(),width,cur,estimated,fitted,marker,styled(marker+fitted,cur),advances);
        }
        // Karaoke holds one stable line; the accent advances inside it instead of fading it all in.
        double t=LyricsTimeline.entrance(line.position(),line.at(),!look.karaoke()&&look.lyricAnimation()),ease=1-Math.pow(1-t,3);
        int alpha=(int)Math.round(ease*255);if(alpha<4)return;
        var pose=g.pose();pose.pushMatrix();
        try{
            // Snap the final physical-pixel scale, with only a short entrance translation.
            pose.translate(0,base[1]+3+(float)((1-ease)*3));pose.scale((float)k,(float)k);
            shade(g,look,0,0,(int)Math.ceil(base[0]/k),textHeight(cur)+4);
            if(look.karaoke()){
                g.text(Minecraft.getInstance().font,lyricText.component,4,2,0xFFAAB2BF,!cur);
                if(highlight!=null){
                    int from=lyricText.advance(highlight.from()),to=lyricText.advance(highlight.to());
                    int edge=4+(int)Math.round(from+(to-from)*highlight.fraction()),left=4+lyricText.advance(0);
                    if(edge>left){
                        g.enableScissor(left,2,edge,textHeight(cur)+3);
                        try{g.text(Minecraft.getInstance().font,lyricText.component,4,2,color(look,0),!cur);}
                        finally{g.disableScissor();}
                    }
                }
            }else g.text(Minecraft.getInstance().font,lyricText.component,4,2,(alpha<<24)|(color(look,0)&0xFFFFFF),!cur);
        }finally{pose.popMatrix();}
    }
    static String time(long ms){long s=Math.max(0,ms/1000);return (s/60)+":"+String.format(java.util.Locale.ROOT,"%02d",s%60);}
}
