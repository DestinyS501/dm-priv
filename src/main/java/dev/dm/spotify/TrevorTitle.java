package dev.dm.spotify;

import com.google.gson.Gson;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import java.nio.file.*;

/** Event-driven personal Trevor title. No world scanning or extra Spotify polling. */
public final class TrevorTitle {
    private static final int WHITE=0xFFEAF3F6,CYAN=0xFF69DCEC,MUTED=0xFFB2BFCF;
    private static final Path FILE=FabricLoader.getInstance().getConfigDir().resolve("dm-trevor.json");
    private static final Gson JSON=new Gson();
    private record Settings(boolean enabled,double x,double y,double scale,boolean centerX) {}
    private static Settings settings=new Settings(false,0.5,0.32,1,true);
    private static final TrevorRarity.Result[] SAMPLES={new TrevorRarity.Result("TRACKABLE",0xFFFFFF,"Glowing Mushroom Cave",0x55FFFF),
        new TrevorRarity.Result("UNTRACKABLE",0x55FF55,"Desert Mountain",0xFFFF55),new TrevorRarity.Result("UNDETECTED",0x5555FF,"Glowing Mushroom Cave",0x55FFFF),
        new TrevorRarity.Result("ENDANGERED",0xAA00AA,"Overgrown Mushroom Cave",0x00AA00),new TrevorRarity.Result("ELUSIVE",0xFFAA00,"Overgrown Mushroom Cave",0x00AA00)};
    private static Component title;
    private static Component subtitle=Component.empty();
    private static long shownAt;
    private static Object world;

    static void initialize(){
        try{
            if(Files.exists(FILE)){
                var s=JSON.fromJson(Files.readString(FILE),Settings.class);
                if(s!=null&&Double.isFinite(s.x)&&Double.isFinite(s.y)&&Double.isFinite(s.scale))
                    settings=new Settings(s.enabled,clamp(s.x,0,1),clamp(s.y,0,1),clamp(s.scale,0.5,3),s.centerX);
            }
        }catch(Exception ignored){}
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("spotify_dm","trevor_rarity"),(g,d)->{
            if(title==null)return;
            var mc=Minecraft.getInstance();long now=System.nanoTime();double opacity=TrevorRarity.opacity(shownAt,now);
            if(mc.level==null||world!=mc.level||opacity<=0){clear();return;}
            if(settings.enabled&&mc.player!=null&&!mc.gui.hud.isHidden()&&!(mc.gui.screen() instanceof DmStudio))draw(g,title,subtitle,opacity,(now-shownAt)/1e9);
        });
    }
    static void observe(Component message){
        if(!settings.enabled)return;
        var mc=Minecraft.getInstance();var server=mc.getCurrentServer();
        if(mc.level==null||mc.player==null||server==null||!ChatLogic.hypixel(server.ip))return;
        var rarity=TrevorRarity.parse(message);if(rarity!=null)show(rarity);
    }
    private static void show(TrevorRarity.Result rarity){title=rarity.title();subtitle=rarity.subtitle();world=Minecraft.getInstance().level;shownAt=System.nanoTime();}
    private static void clear(){title=null;subtitle=Component.empty();world=null;shownAt=0;}
    static void open(){HudStudio.open(model(),DmHome.Category.MINING);}
    static boolean enabled(){return settings.enabled;}
    static void toggle(){enabled(!settings.enabled);}
    /** Settled sample at its saved screen position, for the DM menu's miniature preview. */
    static void preview(GuiGraphicsExtractor g){draw(g,SAMPLES[0].title(),SAMPLES[0].subtitle(),1,1);}
    private static void enabled(boolean value){settings=new Settings(value,settings.x,settings.y,settings.scale,settings.centerX);clear();save();}
    private static double clamp(double n,double min,double max){return Math.max(min,Math.min(max,n));}
    private static void save(){
        try{
            Files.createDirectories(FILE.getParent());Path tmp=FILE.resolveSibling("dm-trevor.json.tmp");
            Files.writeString(tmp,JSON.toJson(settings));Files.move(tmp,FILE,StandardCopyOption.REPLACE_EXISTING);
        }catch(Exception ignored){DmChat.send("Could not save Trevor title settings.");}
    }
    private record Bounds(int x,int y,int width,int height,float scale) {}
    private static int textHeight(Component location){return location.getString().isBlank()?Minecraft.getInstance().font.lineHeight:(int)Math.ceil(Minecraft.getInstance().font.lineHeight*1.5+1);}
    private static Bounds bounds(int width,int height,Component label,Component location){
        var font=Minecraft.getInstance().font;int rawWidth=Math.max(1,Math.max(font.width(label),(int)Math.ceil(font.width(location)*0.5))),rawHeight=textHeight(location);
        float size=FocusLockMotion.fit(settings.scale,width,height,rawWidth,rawHeight);
        int w=(int)Math.ceil(rawWidth*size),h=(int)Math.ceil(rawHeight*size);
        int mx=FocusLockMotion.margin(size,rawWidth),my=FocusLockMotion.margin(size,rawHeight);
        return new Bounds(settings.centerX?Math.max(0,(width-w)/2):(int)clamp(settings.x*width,mx,Math.max(mx,width-mx-w)),
            (int)clamp(settings.y*height,my,Math.max(my,height-my-h)),w,h,size);
    }
    private static void draw(GuiGraphicsExtractor g,Component label,Component location,double opacity,double age){
        var b=bounds(g.guiWidth(),g.guiHeight(),label,location);var font=Minecraft.getInstance().font;
        float zoom=(float)FocusLockMotion.zoom(age),lift=(float)(FocusLockMotion.lift(age)*b.scale);
        float cx=b.x+b.width/2f,cy=b.y+b.height/2f-lift;
        var pose=g.pose();pose.pushMatrix();pose.translate(cx,cy);pose.scale(b.scale*zoom,b.scale*zoom);
        pose.translate(0,-textHeight(location)/2f);
        int textColor=((int)Math.round(255*opacity)<<24)|0xFFFFFF;
        g.text(font,label,-font.width(label)/2,0,textColor,true);
        if(!location.getString().isBlank()){
            pose.pushMatrix();pose.translate(0,font.lineHeight+1);pose.scale(0.5f,0.5f);
            g.text(font,location,-font.width(location)/2,0,textColor,true);pose.popMatrix();
        }
        pose.popMatrix();
        double bracketAlpha=opacity*FocusLockMotion.bracketOpacity(age);
        if(bracketAlpha<=0)return;
        int rgb=label.getStyle().getColor()==null?0xFFFFFF:label.getStyle().getColor().getValue();
        int color=((int)Math.round(255*bracketAlpha)<<24)|rgb;
        float pad=(float)(FocusLockMotion.pad(age)*b.scale);
        int left=Math.round(cx-b.width*zoom/2-pad),right=Math.round(cx+b.width*zoom/2+pad);
        int top=Math.round(cy-b.height*zoom/2-pad),bottom=Math.round(cy+b.height*zoom/2+pad);
        int length=Math.max(3,Math.round(b.scale*16/6f)),thick=Math.max(1,Math.round(b.scale/3));
        g.fill(left,top,left+length,top+thick,color);g.fill(left,top,left+thick,top+length,color);
        g.fill(right-length,top,right,top+thick,color);g.fill(right-thick,top,right,top+length,color);
        g.fill(left,bottom-thick,left+length,bottom,color);g.fill(left,bottom-length,left+thick,bottom,color);
        g.fill(right-length,bottom-thick,right,bottom,color);g.fill(right-thick,bottom-length,right,bottom,color);
    }
    // ---- studio editor ---------------------------------------------------------------------------
    private static int sample;
    private static long replayAt;
    static HudStudio.Model model(){
        return new HudStudio.Model(){
            Component label(){return SAMPLES[sample].title();}
            Component location(){return SAMPLES[sample].subtitle();}
            public String title(){return "Trevor title";}
            public String subtitle(){return "Rarity in Trevor's colour · drag on the preview · scroll to resize";}
            public int[] bounds(int w,int h){var b=TrevorTitle.bounds(w,h,label(),location());return new int[]{b.x,b.y,b.width,b.height};}
            public void moveTo(double left,double top,int w,int h){
                var b=TrevorTitle.bounds(w,h,label(),location());
                settings=new Settings(settings.enabled,clamp(left,0,Math.max(0,w-b.width))/Math.max(1,w),clamp(top,0,Math.max(0,h-b.height))/Math.max(1,h),settings.scale,settings.centerX);
            }
            public double scale(){return settings.scale;}
            public void scale(double v){settings=new Settings(settings.enabled,settings.x,settings.y,clamp(v,0.5,3),settings.centerX);}
            public boolean centerX(){return settings.centerX;}
            public void centerX(boolean on,int w,int h){var b=TrevorTitle.bounds(w,h,label(),location());settings=new Settings(settings.enabled,on?settings.x:b.x/(double)Math.max(1,w),settings.y,settings.scale,on);}
            public void reset(){settings=new Settings(settings.enabled,0.5,0.32,1,true);}
            public void draw(GuiGraphicsExtractor g){
                long now=System.nanoTime();double age=replayAt==0?0.3:(now-replayAt)/1e9;
                if(age>=2){replayAt=0;age=0.3;}
                TrevorTitle.draw(g,label(),location(),replayAt==0?1:TrevorRarity.opacity(replayAt,now),age);
            }
            public void save(){TrevorTitle.save();}
            public java.util.function.BooleanSupplier enabled(){return ()->settings.enabled;}
            public Runnable toggle(){return TrevorTitle::toggle;}
            public void controls(DmStudio.Form f,HudStudio page){
                f.header("Preview");
                f.choice("Sample rarity",java.util.List.of(0,1,2,3,4),()->sample,v->{sample=v;replayAt=System.nanoTime();},v->SAMPLES[v].text());
                f.button("Replay Focus lock",DmUi.Kind.PRIMARY,()->replayAt=System.nanoTime());
            }
            public String note(){return "The title uses Trevor's own rarity colour for 2 seconds; only position and size are yours.";}
        };
    }
}
