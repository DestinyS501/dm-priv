package dev.dm.spotify;

import com.google.gson.Gson;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.joml.Matrix3x2fStack;
import java.nio.file.*;

/**
 * Scrollable tooltips: while a tooltip is on screen the mouse wheel moves it up and down,
 * Shift + wheel moves it sideways and Ctrl + wheel zooms it. Everything resets when a different
 * tooltip appears. Independent DM implementation of the idea behind NoammAddons' "Scrollable
 * Tooltips" (Noamm9/NoammAddons, CC0-1.0).
 */
public final class TooltipScroll {
    static final class Settings {
        boolean enabled=true;
        int scale=100,scrollSpeed=3,scaleSpeed=3;
        void sanitize(){scale=Math.clamp(scale,50,200);scrollSpeed=Math.clamp(scrollSpeed,1,10);scaleSpeed=Math.clamp(scaleSpeed,1,10);}
    }
    private static final long FRESH=150_000_000L;
    static final float MIN_SCALE=0.3f,MAX_SCALE=3f;
    private static final boolean NOAMM=FabricLoader.getInstance().isModLoaded("noammaddons");
    private static boolean noammOn;
    private static long noammChecked=Long.MIN_VALUE,noammStamp=-1;
    static boolean test=false;
    private static Settings settings=new Settings();
    private static int dx,dy,steps,lastW,lastH,lastScreenW,lastScreenH;
    private static long lastDrawn;
    // Set while positioning, consumed when the tooltip's matrix is pushed.
    private static boolean pending;
    private static int px,py;
    private static float pendingScale=1;
    private TooltipScroll(){}

    private static Path file(){return FabricLoader.getInstance().getConfigDir().resolve("dm-tooltip-scroll.json");}
    static void initialize(){
        try{if(Files.exists(file())){var loaded=new Gson().fromJson(Files.readString(file()),Settings.class);if(loaded!=null)settings=loaded;}}
        catch(Exception e){org.slf4j.LoggerFactory.getLogger("DM").warn("Could not read tooltip scroll settings; using defaults.",e);}
        settings.sanitize();
        ScreenEvents.AFTER_INIT.register((mc,screen,w,h)->ScreenMouseEvents.allowMouseScroll(screen).register((s,mx,my,h2,v)->{
            var c=Minecraft.getInstance();
            return !wheel(h2,v,c.hasShiftDown(),c.hasControlDown(),System.nanoTime());
        }));
    }
    static boolean enabled(){return settings.enabled;}
    static void toggle(){settings.enabled=!settings.enabled;reset();save();}
    private static boolean active(){return settings.enabled&&(test||!noammScrolling());}
    /**
     * NoammAddons' own Scrollable Tooltips (General → Item Tooltip). While it is on, DM steps aside so
     * tooltips don't move twice and its wheel handler still gets the wheel. Re-read at most every 5 s.
     */
    static boolean noammScrolling(){
        if(!NOAMM)return false;
        long now=System.nanoTime();if(now-noammChecked<5_000_000_000L)return noammOn;noammChecked=now;
        try{
            var f=FabricLoader.getInstance().getConfigDir().resolve("NoammAddons/config.json");
            long stamp=Files.exists(f)?Files.getLastModifiedTime(f).toMillis():-1;
            if(stamp!=noammStamp){noammStamp=stamp;noammOn=stamp>=0&&noammFlag(Files.readString(f));}
        }catch(Exception e){noammOn=false;}
        return noammOn;
    }
    /** Pure parse, for checks: Item Tooltip enabled and its Scrollable Tooltips setting on. */
    static boolean noammFlag(String json){
        try{
            var cfg=com.google.gson.JsonParser.parseString(json).getAsJsonObject().getAsJsonArray("config");
            for(var el:cfg){
                var o=el.getAsJsonObject();
                if(!o.has("name")||!"Item Tooltip".equals(o.get("name").getAsString()))continue;
                var st=o.getAsJsonObject("configSettings");
                return o.has("enabled")&&o.get("enabled").getAsBoolean()&&st!=null&&st.has("Scrollable Tooltips")&&st.get("Scrollable Tooltips").getAsBoolean();
            }
        }catch(RuntimeException ignored){}
        return false;
    }

    /** Current zoom for the tooltip on screen. */
    static float scale(){return Math.clamp(settings.scale/100f+steps*0.05f,MIN_SCALE,MAX_SCALE);}

    /** Size the vanilla positioner should fit: the tooltip as it will be drawn. */
    public static int fitWidth(int width){return active()?(int)Math.ceil(width*scale()):width;}
    public static int fitHeight(int height){return active()?(int)Math.ceil(height*scale()):height;}

    /** Called once the tooltip of this (unscaled) size has been positioned at x,y. */
    public static void positioned(int width,int height,int screenW,int screenH,int x,int y){
        if(!active()){pending=false;return;}
        long now=System.nanoTime();
        if(width!=lastW||height!=lastH||screenW!=lastScreenW||screenH!=lastScreenH||now-lastDrawn>FRESH){dx=dy=steps=0;}
        lastW=width;lastH=height;lastScreenW=screenW;lastScreenH=screenH;lastDrawn=now;
        float s=scale();
        // Keep at least a corner on screen so it can always be scrolled back.
        int sw=(int)Math.ceil(width*s),sh=(int)Math.ceil(height*s),keep=16;
        dx=Math.clamp(dx,Math.min(0,keep-x-sw),Math.max(0,screenW-keep-x));
        dy=Math.clamp(dy,Math.min(0,keep-y-sh),Math.max(0,screenH-keep-y));
        px=x;py=y;pendingScale=s;pending=true;
    }
    /** Right after vanilla pushes the tooltip's matrix: move and zoom about its top-left corner. */
    public static void transform(Matrix3x2fStack pose){
        if(!pending)return;pending=false;
        if(dx==0&&dy==0&&pendingScale==1f)return;
        pose.translate(px+dx,py+dy);pose.scale(pendingScale,pendingScale);pose.translate(-px,-py);
    }

    /** Mouse wheel while a screen is open. Consumes it only while a tooltip is showing. */
    static boolean wheel(double horizontal,double vertical,boolean shift,boolean ctrl,long now){
        if(!active()||now-lastDrawn>FRESH)return false;
        // macOS turns Shift + wheel into horizontal scrolling on its own.
        boolean sideways=shift||vertical==0&&horizontal!=0;
        double amount=vertical!=0?vertical:horizontal;
        if(amount==0)return false;
        int dir=amount>0?1:-1;
        if(ctrl)steps=Math.clamp(steps+dir*settings.scaleSpeed,-100,100);
        else if(sideways)dx+=dir*settings.scrollSpeed*4;
        else dy+=dir*settings.scrollSpeed*4;
        return true;
    }
    /** Offsets, for checks. */
    static int dx(){return dx;}
    static int dy(){return dy;}
    static void reset(){dx=dy=steps=0;lastW=lastH=lastScreenW=lastScreenH=0;lastDrawn=0;pending=false;}
    static void settingsForTests(int scale,int scrollSpeed,int scaleSpeed){settings.scale=scale;settings.scrollSpeed=scrollSpeed;settings.scaleSpeed=scaleSpeed;settings.sanitize();}

    private static void save(){
        try{
            var tmp=file().resolveSibling("dm-tooltip-scroll.json.tmp");
            Files.writeString(tmp,new Gson().toJson(settings));Files.move(tmp,file(),StandardCopyOption.REPLACE_EXISTING);
        }catch(Exception e){DmChat.send("Could not save tooltip scroll settings.");}
    }
    static void open(){FormPage.open("Scrollable tooltips","Move and zoom any tooltip with the mouse wheel.",DmHome.Category.GENERAL,TooltipScroll::enabled,TooltipScroll::toggle,(p,w,i)->{
        w.toggle("Enabled",null,TooltipScroll::enabled,TooltipScroll::toggle);
        if(noammScrolling())w.note("Paused: NoammAddons' Scrollable Tooltips is on (General → Item Tooltip). Turn it off there and DM's takes over within a few seconds.");
        w.slider("Tooltip scale",50,200,5,()->settings.scale,v->{settings.scale=(int)Math.round(v);save();},v->Math.round(v)+"%");
        w.slider("Scroll speed",1,10,1,()->settings.scrollSpeed,v->{settings.scrollSpeed=(int)Math.round(v);save();},v->String.valueOf(Math.round(v)));
        w.slider("Scale speed",1,10,1,()->settings.scaleSpeed,v->{settings.scaleSpeed=(int)Math.round(v);save();},v->String.valueOf(Math.round(v)));
        w.note("Wheel: up and down. Shift + wheel: sideways. Ctrl + wheel (⌘ on Mac): zoom. Hovering another item resets it.");
        i.note("Idea from NoammAddons' Scrollable Tooltips (CC0-1.0); DM's own implementation.");
    });}
}
