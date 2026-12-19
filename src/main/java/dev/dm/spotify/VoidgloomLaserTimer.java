package dev.dm.spotify;

import com.google.gson.GsonBuilder;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import java.nio.file.*;
import java.util.Locale;

/** Small text countdown driven by the shared personal-boss observer and server clock. */
public final class VoidgloomLaserTimer {
    static final class Settings {
        boolean enabled=true,centered=true;
        double x=.5,y=.44,scale=1.2,seconds=VoidgloomLaserPhase.DEFAULT_SECONDS;
        int timingVersion;
        int color=0x69DCEC;
        void sanitize(){
            // Only migrate the old untouched default; later user adjustments remain valid.
            if(timingVersion<1&&Math.abs(seconds-6.5)<.000001)seconds=VoidgloomLaserPhase.DEFAULT_SECONDS;
            x=finite(x,.5,0,1);y=finite(y,.44,0,1);scale=finite(scale,1.2,.5,3);seconds=VoidgloomLaserPhase.seconds(seconds);color&=0xFFFFFF;
            timingVersion=1;
        }
    }
    private static Settings settings=new Settings();
    private static final VoidgloomLaserPhase phase=new VoidgloomLaserPhase();
    private static final com.google.gson.Gson JSON=new GsonBuilder().setPrettyPrinting().create();
    private static Object world;
    private static double finite(double n,double fallback,double lo,double hi){return Math.clamp(Double.isFinite(n)?n:fallback,lo,hi);}
    private static Path file(){return FabricLoader.getInstance().getConfigDir().resolve("dm-voidgloom-laser-timer.json");}
    static boolean enabled(){return settings.enabled;}
    static void toggle(){settings.enabled=!settings.enabled;clear();save();}
    static void clear(){phase.clear();world=null;}
    static void observe(int boss,int mount,int age,double now){
        var level=Minecraft.getInstance().level;if(world!=level){phase.clear();world=level;}
        phase.observe(boss,mount,age,now);
    }
    static void initialize(){
        try{if(Files.isRegularFile(file())){var s=JSON.fromJson(Files.readString(file()),Settings.class);if(s!=null)settings=s;}}catch(Exception ignored){}
        settings.sanitize();
        ClientPlayConnectionEvents.DISCONNECT.register((handler,mc)->clear());
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("spotify_dm","voidgloom_laser_timer"),(g,d)->{if(Minecraft.getInstance().gui.screen()==null)drawActive(g);});
        ScreenEvents.AFTER_INIT.register((mc,screen,w,h)->ScreenEvents.afterExtract(screen).register((s,g,mx,my,delta)->{if(!(s instanceof DmStudio)){g.nextStratum();drawActive(g);}}));
    }
    private static void drawActive(GuiGraphicsExtractor g){
        var mc=Minecraft.getInstance();
        if(!settings.enabled||mc.level==null||mc.player==null||world!=mc.level||!mc.player.isAlive()||mc.gui.hud.isHidden()||!phase.active())return;
        if(VoidgloomBoss.ownedBossId()<0)return;
        long now=System.nanoTime();double left=phase.remaining(VoidgloomBoss.clock.at(now),settings.seconds);
        String text=!Double.isFinite(left)?"Lasers: active":left<=0?"Lasers: ending…":String.format(Locale.ROOT,"Lasers ~%.1fs",left);
        if(VoidgloomBoss.clock.stale(now))text+=" · lag";
        draw(g,text);
    }
    private static double scale(int w){return Math.min(settings.scale,Math.max(1,w-8)/130d);}
    private static int[] bounds(int w,int h){
        double s=scale(w);int width=(int)Math.ceil(130*s),height=(int)Math.ceil(12*s);
        return new int[]{settings.centered?(w-width)/2:(int)Math.clamp(settings.x*w,0,Math.max(0,w-width)),(int)Math.clamp(settings.y*h,0,Math.max(0,h-height)),width,height};
    }
    private static void draw(GuiGraphicsExtractor g,String label){
        var b=bounds(g.guiWidth(),g.guiHeight());var pose=g.pose();var font=TitleFonts.font();
        pose.pushMatrix();try{
            pose.translate(b[0],b[1]);pose.scale((float)scale(g.guiWidth()),(float)scale(g.guiWidth()));
            g.text(font,label,(130-font.width(label))/2,1,0xFF000000|settings.color,true);
        }finally{pose.popMatrix();}
    }
    static void open(){HudStudio.open(model(),DmHome.Category.SLAYER);}
    static HudStudio.Model model(){return new HudStudio.Model(){
        public String title(){return "Voidgloom laser timer";}public int[] bounds(int w,int h){return VoidgloomLaserTimer.bounds(w,h);}
        public void moveTo(double x,double y,int w,int h){var b=bounds(w,h);settings.centered=false;settings.x=Math.clamp(x,0,Math.max(0,w-b[2]))/Math.max(1,w);settings.y=Math.clamp(y,0,Math.max(0,h-b[3]))/Math.max(1,h);}
        public double scale(){return settings.scale;}public void scale(double v){settings.scale=finite(v,1.2,.5,3);}public double maxScale(){return 3;}
        public boolean centerX(){return settings.centered;}public void centerX(boolean v,int w,int h){settings.x=bounds(w,h)[0]/(double)Math.max(1,w);settings.centered=v;}
        public void reset(){settings.x=.5;settings.y=.44;settings.scale=1.2;settings.centered=true;}
        public void draw(GuiGraphicsExtractor g){VoidgloomLaserTimer.draw(g,"Lasers ~3.2s");}public void save(){VoidgloomLaserTimer.save();}
        public java.util.function.BooleanSupplier enabled(){return VoidgloomLaserTimer::enabled;}public Runnable toggle(){return VoidgloomLaserTimer::toggle;}
        public void controls(DmStudio.Form f,HudStudio page){
            f.slider("Laser duration estimate",6,10,.05,()->settings.seconds,v->{settings.seconds=v;save();},v->String.format(Locale.ROOT,"%.2fs",v));
            f.link("Text colour",null,()->DmUi.hex(settings.color),()->ColorPage.open(page,"Laser timer colour",settings.color,"Lasers ~3.2s",v->{settings.color=v;save();}));
        }
        public String note(){return "Your own T4 Voidgloom only, including later laser phases. The countdown uses server time from the observed phase mount. The 8.2s default covers the full phase including wind-up, matching the SkyHanni timer reference; ~ marks an estimate. It stays visible until the observed dismount, with an ending label if the phase outlasts the estimate. Enabling midway through an old phase shows active until the next fresh phase. No background, combat instructions or automated actions.";}
    };}
    private static void save(){settings.sanitize();try{Files.createDirectories(file().getParent());var tmp=file().resolveSibling("dm-voidgloom-laser-timer.json.tmp");Files.writeString(tmp,JSON.toJson(settings));Files.move(tmp,file(),StandardCopyOption.REPLACE_EXISTING);}catch(Exception ignored){DmChat.send("Could not save laser timer settings.");}}
}
