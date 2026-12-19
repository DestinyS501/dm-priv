package dev.dm.spotify;

import com.google.gson.GsonBuilder;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import java.nio.file.*;
import java.util.Locale;

/** Event-driven loadout confirmation, drawn over menus without replacing server titles. */
public final class LoadoutTitle {
    static final class Settings {
        boolean enabled=true,centered=true;
        double x=.5,y=.34,scale=2.8,duration=1.2;
        int color=0xFF3333;
        void sanitize(){x=finite(x,.5,0,1);y=finite(y,.34,0,1);scale=finite(scale,2.8,.5,4);duration=LoadoutNotice.seconds(duration);color&=0xFFFFFF;}
    }
    private static final com.google.gson.Gson JSON=new GsonBuilder().setPrettyPrinting().create();
    private static final LoadoutNotice notice=new LoadoutNotice();
    private static Settings settings=new Settings();
    private static Object world;
    private static Path file(){return FabricLoader.getInstance().getConfigDir().resolve("dm-loadout-title.json");}
    private static double finite(double n,double fallback,double lo,double hi){return Math.clamp(Double.isFinite(n)?n:fallback,lo,hi);}
    static boolean enabled(){return settings.enabled;}
    static void toggle(){settings.enabled=!settings.enabled;notice.clear();save();}
    static void initialize(){
        try{if(Files.isRegularFile(file())){var value=JSON.fromJson(Files.readString(file()),Settings.class);if(value!=null)settings=value;}}catch(Exception ignored){}
        settings.sanitize();
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("spotify_dm","loadout_title"),(g,d)->{
            if(Minecraft.getInstance().gui.screen()==null)drawActive(g);
        });
        ScreenEvents.AFTER_INIT.register((mc,screen,w,h)->ScreenEvents.afterExtract(screen).register((s,g,mx,my,delta)->{
            if(!(s instanceof DmStudio)){g.nextStratum();drawActive(g);}
        }));
        ClientPlayConnectionEvents.DISCONNECT.register((handler,mc)->{world=null;notice.clear();});
    }
    /** Called only by DM's pre-filter system-chat packet observer, never outgoing/player chat. */
    static void observe(String text){
        if(!settings.enabled)return;
        var mc=Minecraft.getInstance();var server=mc.getCurrentServer();
        if(!mc.isSameThread()||mc.player==null||mc.level==null||server==null||!ChatLogic.hypixel(server.ip)||!SlayerContext.get().skyblock())return;
        if(world!=mc.level){world=mc.level;notice.clear();}
        notice.observe(text,System.nanoTime());
    }
    private static void drawActive(GuiGraphicsExtractor g){
        var mc=Minecraft.getInstance();
        if(world!=mc.level){world=mc.level;notice.clear();}
        if(!settings.enabled||mc.level==null||mc.player==null||mc.gui.hud.isHidden())return;
        double alpha=notice.alpha(System.nanoTime(),settings.duration);
        if(alpha>.02)draw(g,notice.name(),alpha);
    }
    private static double scale(int w,int h){return Math.min(settings.scale,Math.min(Math.max(1,w-12)/190d,Math.max(1,h-12)/30d));}
    private static int[] bounds(int w,int h){
        double s=scale(w,h);int width=(int)Math.ceil(190*s),height=(int)Math.ceil(30*s);
        return new int[]{settings.centered?(w-width)/2:(int)Math.clamp(settings.x*w,0,Math.max(0,w-width)),(int)Math.clamp(settings.y*h,0,Math.max(0,h-height)),width,height};
    }
    private static void draw(GuiGraphicsExtractor g,String name,double alpha){
        var b=bounds(g.guiWidth(),g.guiHeight());var pose=g.pose();var font=TitleFonts.font();
        int opacity=(int)Math.round(alpha*255)<<24;var text=Component.literal(name).withStyle(ChatFormatting.BOLD);
        pose.pushMatrix();try{
            pose.translate(b[0],b[1]);pose.scale((float)scale(g.guiWidth(),g.guiHeight()),(float)scale(g.guiWidth(),g.guiHeight()));
            // Retain the existing name baseline while removing the heading above it.
            pose.translate(95,12);float fit=(float)Math.min(1,180d/Math.max(1,font.width(text)));pose.scale(fit,fit);
            g.text(font,text,-font.width(text)/2,0,opacity|settings.color,true);
        }finally{pose.popMatrix();}
    }
    static void open(){HudStudio.open(model(),DmHome.Category.GENERAL);}
    static HudStudio.Model model(){return new HudStudio.Model(){
        public String title(){return "Loadout change title";}
        public int[] bounds(int w,int h){return LoadoutTitle.bounds(w,h);}
        public void moveTo(double x,double y,int w,int h){var b=bounds(w,h);settings.centered=false;settings.x=Math.clamp(x,0,Math.max(0,w-b[2]))/Math.max(1,w);settings.y=Math.clamp(y,0,Math.max(0,h-b[3]))/Math.max(1,h);}
        public double scale(){return settings.scale;}public void scale(double value){settings.scale=finite(value,2.8,.5,4);}public double maxScale(){return 4;}
        public boolean centerX(){return settings.centered;}public void centerX(boolean value,int w,int h){settings.x=bounds(w,h)[0]/(double)Math.max(1,w);settings.centered=value;}
        public void reset(){settings.x=.5;settings.y=.34;settings.scale=2.8;settings.centered=true;}
        public void draw(GuiGraphicsExtractor g){LoadoutTitle.draw(g,"Crimson",1);}
        public void save(){LoadoutTitle.save();}
        public java.util.function.BooleanSupplier enabled(){return LoadoutTitle::enabled;}public Runnable toggle(){return LoadoutTitle::toggle;}
        public void controls(DmStudio.Form f,HudStudio page){
            f.header("Confirmation");
            f.slider("Duration",.4,4,.05,()->settings.duration,v->{settings.duration=v;save();},v->String.format(Locale.ROOT,"%.2fs",v));
            f.link("Title colour",null,()->DmUi.hex(settings.color),()->ColorPage.open(page,"Loadout title colour",settings.color,"Crimson",v->{settings.color=v;save();}));
        }
        public String note(){return "Shows your loadout's actual name after Hypixel confirms that you equipped it. Works over loadout menus. Uses your selected title font, with no background or phase timers. Move and resize this title in its editor.";}
    };}
    private static void save(){
        settings.sanitize();
        try{Files.createDirectories(file().getParent());var tmp=file().resolveSibling("dm-loadout-title.json.tmp");Files.writeString(tmp,JSON.toJson(settings));Files.move(tmp,file(),StandardCopyOption.REPLACE_EXISTING);}
        catch(Exception ignored){DmChat.send("Could not save loadout title settings.");}
    }
}
