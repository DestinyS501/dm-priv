package dev.dm.spotify;

import com.google.gson.Gson;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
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
import java.util.Locale;

/** A separate movable title, drawn with the vanilla font rather than replacing Hypixel's titles. */
public final class SlayerSpawnTitle {
    private static final int WHITE=0xFFEAF3F6,CYAN=0xFF69DCEC,GREEN=0xFF91E9B0,MUTED=0xFFB2BFCF;
    private static final Path FILE=FabricLoader.getInstance().getConfigDir().resolve("dm-slayer-title.json");
    private static final Gson JSON=new Gson();
    private static final SlayerSpawnTimeline.Title timeline=new SlayerSpawnTimeline.Title();
    private static final SlayerSpawnCue cue=timeline.cue;
    private static final Component TITLE=title();
    private record Settings(boolean enabled,double x,double y,double scale,boolean centerX,String cocoonColor,double duration) {}
    private static Settings settings=new Settings(false,0.5,0.28,1,true,"#B88CFF",1.5);
    private static Object world;
    private static Component title(){
        String text="BOSS SPAWNED";var result=Component.empty();
        for(int i=0;i<text.length();i++){
            double t=(double)i/(text.length()-1);int color=0;
            for(int shift:new int[]{16,8,0})color|=(int)Math.round(((CYAN>>shift)&255)*(1-t)+((GREEN>>shift)&255)*t)<<shift;
            final int rgb=color;
            result.append(Component.literal(text.substring(i,i+1)).withStyle(s->s.withBold(true).withColor(rgb)));
        }
        return result;
    }
    private static void sync(){
        var level=Minecraft.getInstance().level;
        if(world!=level){world=level;timeline.clear();}
    }
    static void clear(){timeline.clear();SlayerSpawnMarker.clear();}
    // Called only by the existing raw-server chat observer after checking Hypixel SkyBlock.
    static void observe(String text){sync();if(settings.enabled)timeline.chat(text,System.nanoTime());}
    public static void scoreboard(){
        if(!settings.enabled)return;
        sync();var context=SlayerContext.get();
        if(context.skyblock())timeline.sidebar(context.lines(),System.nanoTime());
    }
    private static int color(String hex){return hex!=null&&hex.matches("#?[0-9a-fA-F]{6}")?Integer.parseInt(hex.replace("#",""),16):0xB88CFF;}
    private static String hex(int rgb){return String.format(Locale.ROOT,"#%06X",rgb&0xFFFFFF);}
    private static Component headline(boolean cocoon){return cocoon?Component.literal("COCOON").withStyle(s->s.withBold(true).withColor(color(settings.cocoonColor))):TITLE;}
    static void initialize(){
        try{
            if(Files.exists(FILE)){
                var s=JSON.fromJson(Files.readString(FILE),Settings.class);
                if(s!=null&&Double.isFinite(s.x)&&Double.isFinite(s.y)&&Double.isFinite(s.scale))
                    settings=new Settings(s.enabled,clamp(s.x,0,1),clamp(s.y,0,1),clamp(s.scale,0.5,3),s.centerX,hex(color(s.cocoonColor)),validDuration(s.duration));
            }
        }catch(Exception ignored){}
        cue.duration((long)(settings.duration*1e9));
        ClientTickEvents.END_CLIENT_TICK.register(mc->scoreboard());
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("spotify_dm","slayer_spawn"),(g,delta)->{
            var mc=Minecraft.getInstance();
            if(!settings.enabled||world!=mc.level||mc.level==null||mc.player==null||mc.gui.hud.isHidden()||(mc.gui.screen() instanceof DmStudio))return;
            double opacity=cue.opacity(System.nanoTime());
            if(opacity>0)draw(g,opacity,cue.cocooned());
        });
    }
    /** BOSS SPAWNED (or COCOON) at its saved position, for the DM menu preview. */
    static void preview(GuiGraphicsExtractor g,boolean cocoon){draw(g,1,cocoon);}
    static void openEditor(){HudStudio.open(model(),DmHome.Category.SLAYER);}
    private static void enabled(boolean value){settings=new Settings(value,settings.x,settings.y,settings.scale,settings.centerX,settings.cocoonColor,settings.duration);timeline.clear();save();}
    private static double clamp(double n,double min,double max){return Math.max(min,Math.min(max,n));}
    /** Seconds; a missing or invalid saved value (older settings files) becomes the 1.5s default. */
    static double validDuration(double seconds){return SlayerSpawnCue.validSeconds(seconds);}
    static double duration(){return settings.duration;}
    static void duration(double seconds){
        settings=new Settings(settings.enabled,settings.x,settings.y,settings.scale,settings.centerX,settings.cocoonColor,Math.round(validDuration(seconds)*10)/10.0);
        cue.duration((long)(settings.duration*1e9));save();
    }
    static boolean enabled(){return settings.enabled;}
    static void toggle(){enabled(!settings.enabled);}
    static int cocoonColor(){return color(settings.cocoonColor);}
    private static String percent(){return String.format(Locale.US,"%.1f",settings.scale*100).replaceAll("\\.0$","");}
    private static void save(){
        try{
            Files.createDirectories(FILE.getParent());var tmp=FILE.resolveSibling("dm-slayer-title.json.tmp");
            Files.writeString(tmp,JSON.toJson(settings));Files.move(tmp,FILE,StandardCopyOption.REPLACE_EXISTING);
        }catch(Exception ignored){DmChat.send("Could not save the boss title settings.");}
    }
    private record Bounds(int x,int y,int width,int height,double scale,int baseWidth,int titleWidth) {}
    private static Bounds bounds(int width,int height,boolean cocoon){
        var font=Minecraft.getInstance().font;
        int titleWidth=(int)Math.ceil(font.width(headline(cocoon))*1.5);
        int baseWidth=titleWidth,baseHeight=(int)Math.ceil(font.lineHeight*1.5);
        // Keep the entire title readable even at a large requested size on a small window.
        double scale=Math.min(settings.scale,Math.min(Math.max(1,width-16)/(double)baseWidth,Math.max(1,height-16)/(double)baseHeight));
        int w=(int)Math.ceil(baseWidth*scale),h=(int)Math.ceil(baseHeight*scale);
        int x=settings.centerX?Math.max(0,(width-w)/2):(int)clamp(settings.x*width,0,Math.max(0,width-w));
        int y=(int)clamp(settings.y*height,0,Math.max(0,height-h));
        return new Bounds(x,y,w,h,scale,baseWidth,titleWidth);
    }
    private static void draw(GuiGraphicsExtractor g,double opacity,boolean cocoon){
        int alpha=(int)Math.round(255*opacity);if(alpha<4)return;
        var b=bounds(g.guiWidth(),g.guiHeight(),cocoon);var font=Minecraft.getInstance().font;var pose=g.pose();
        int color=(alpha<<24)|0x00FFFFFF;
        pose.pushMatrix();pose.translate(b.x,b.y);pose.scale((float)b.scale,(float)b.scale);
        pose.pushMatrix();pose.translate((b.baseWidth-b.titleWidth)/2f,0);pose.scale(1.5f,1.5f);
        g.text(font,headline(cocoon),0,0,color,true);pose.popMatrix();
        pose.popMatrix();
    }
    // ---- studio editor ---------------------------------------------------------------------------
    private static boolean previewCocoon;
    static HudStudio.Model model(){
        return new HudStudio.Model(){
            public String title(){return "Boss title";}
            public String subtitle(){return "BOSS SPAWNED and COCOON · drag on the preview · scroll to resize";}
            public int[] bounds(int w,int h){var b=SlayerSpawnTitle.bounds(w,h,previewCocoon);return new int[]{b.x,b.y,b.width,b.height};}
            public void moveTo(double left,double top,int w,int h){
                var b=SlayerSpawnTitle.bounds(w,h,previewCocoon);
                settings=new Settings(settings.enabled,clamp(left,0,Math.max(0,w-b.width))/Math.max(1,w),clamp(top,0,Math.max(0,h-b.height))/Math.max(1,h),settings.scale,settings.centerX,settings.cocoonColor,settings.duration);
            }
            public double scale(){return settings.scale;}
            public void scale(double v){settings=new Settings(settings.enabled,settings.x,settings.y,clamp(v,0.5,3),settings.centerX,settings.cocoonColor,settings.duration);}
            public boolean centerX(){return settings.centerX;}
            public void centerX(boolean on,int w,int h){var b=SlayerSpawnTitle.bounds(w,h,previewCocoon);settings=new Settings(settings.enabled,on?settings.x:(double)b.x/Math.max(1,w),settings.y,settings.scale,on,settings.cocoonColor,settings.duration);}
            public void reset(){settings=new Settings(settings.enabled,0.5,0.28,1,true,settings.cocoonColor,settings.duration);}
            public void draw(GuiGraphicsExtractor g){SlayerSpawnTitle.draw(g,1,previewCocoon);}
            public void save(){SlayerSpawnTitle.save();}
            public java.util.function.BooleanSupplier enabled(){return SlayerSpawnTitle::enabled;}
            public Runnable toggle(){return SlayerSpawnTitle::toggle;}
            public void controls(DmStudio.Form f,HudStudio page){
                f.header("Title");
                f.choice("Preview",java.util.List.of(false,true),()->previewCocoon,v->previewCocoon=v,v->v?"Cocoon":"Boss spawned");
                f.slider("Display time",.5,10,.1,SlayerSpawnTitle::duration,SlayerSpawnTitle::duration,v->String.format(Locale.ROOT,"%.1f s",v));
                f.link("Cocoon colour",null,()->hex(color(settings.cocoonColor)),()->ColorPage.open(page,"Cocoon title colour",color(settings.cocoonColor),"COCOON",
                    rgb->{settings=new Settings(settings.enabled,settings.x,settings.y,settings.scale,settings.centerX,hex(rgb),settings.duration);save();}));
                f.button("Test the title in game",DmUi.Kind.SECONDARY,()->{
                    if(!settings.enabled){DmChat.send("Turn the boss title on first.");return;}
                    Minecraft.getInstance().gui.setScreen(null);long now=System.nanoTime();cue.show("Atoned Horror",now);
                    if(previewCocoon)cue.observe("YOU COCOONED YOUR SLAYER BOSS",now);
                    cue.newEncounter();}); // A test never suppresses the next real boss's title.
            }
            public String note(){return "Minecraft Bold. Each new boss gets the full display time; duplicate messages never restart it.";}
        };
    }
}
