package dev.dm.spotify;

import com.google.gson.Gson;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.joml.Matrix3x2fStack;
import java.nio.file.*;

/**
 * Scrollable tooltips: while an item tooltip is on screen the mouse wheel moves it up and down
 * (with or without Shift) and Ctrl + wheel zooms it. Everything resets when a different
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
    private static final boolean NOAMM=FabricLoader.getInstance().isModLoaded("noammaddons"),ATHEN=FabricLoader.getInstance().isModLoaded("athen");
    private static String other;
    private static boolean checkedOnce;
    private static long otherChecked,noammStamp=-2,athenStamp=-2;
    private static boolean noammOn,athenOn;
    static boolean test=false;
    private static Settings settings=new Settings();
    private static final int EDGE=4;
    private static int dy,steps,minDy,maxDy,ux,uy,px,py,lastW,lastH,lastScreenW,lastScreenH;
    private static long lastDrawn;
    private TooltipScroll(){}

    private static Path file(){return FabricLoader.getInstance().getConfigDir().resolve("dm-tooltip-scroll.json");}
    static void initialize(){
        try{if(Files.exists(file())){var loaded=new Gson().fromJson(Files.readString(file()),Settings.class);if(loaded!=null)settings=loaded;}}
        catch(Exception e){org.slf4j.LoggerFactory.getLogger("DM").warn("Could not read tooltip scroll settings; using defaults.",e);}
        settings.sanitize();
        // Item tooltips in inventories and menus only; other screens (DM's own, config menus) keep their wheel.
        ScreenEvents.AFTER_INIT.register((mc,screen,w,h)->{if(screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>)ScreenMouseEvents.allowMouseScroll(screen).register((s,mx,my,h2,v)->{
            var c=Minecraft.getInstance();
            return !wheel(h2,v,c.hasShiftDown(),c.hasControlDown(),System.nanoTime());
        });});
    }
    static boolean enabled(){return settings.enabled;}
    static void toggle(){settings.enabled=!settings.enabled;reset();save();}
    private static boolean active(){return settings.enabled&&(test||otherScroller()==null);}
    /**
     * Another mod's tooltip scrolling that is switched on (NoammAddons' Item Tooltip → Scrollable
     * Tooltips, Athen's Scrollable Tooltip or Custom Tooltip scrolling), or null. While one is on, DM
     * steps aside so tooltips don't move twice and that mod still gets the wheel. Configs are re-read
     * at most every 5 s, and only when the file changed.
     */
    static String otherScroller(){
        if(!NOAMM&&!ATHEN)return null;
        long now=System.nanoTime();
        if(checkedOnce&&now-otherChecked<5_000_000_000L)return other;
        checkedOnce=true;otherChecked=now;
        var dir=FabricLoader.getInstance().getConfigDir();
        if(NOAMM){var f=dir.resolve("NoammAddons/config.json");long st=stamp(f);if(st!=noammStamp){noammStamp=st;noammOn=st>=0&&noammFlag(read(f));}}
        if(ATHEN){var f=dir.resolve("athen/config/Config.json");long st=stamp(f);if(st!=athenStamp){athenStamp=st;athenOn=st>=0&&athenFlag(read(f));}}
        return other=noammOn?"NoammAddons' Scrollable Tooltips (General → Item Tooltip)":athenOn?"Athen's Scrollable Tooltip":null;
    }
    private static long stamp(Path f){try{return Files.exists(f)?Files.getLastModifiedTime(f).toMillis():-1;}catch(Exception e){return -1;}}
    private static String read(Path f){try{return Files.readString(f);}catch(Exception e){return "";}}
    /** Pure parse, for checks: Athen's Scrollable Tooltip module, or Custom Tooltip with its own scrolling, is on. */
    static boolean athenFlag(String json){
        try{
            var o=com.google.gson.JsonParser.parseString(json).getAsJsonObject();
            if(on(o,"scrollableTooltip")&&(on(o,"scrollableTooltip.vertical")||on(o,"scrollableTooltip.horizontal")||on(o,"scrollableTooltip.scale")))return true;
            return on(o,"customTooltip")&&(on(o,"customTooltip.scroll$vertical")||on(o,"customTooltip.scroll$horizontal")||on(o,"customTooltip.scroll$scale"));
        }catch(RuntimeException e){return false;}
    }
    private static boolean on(com.google.gson.JsonObject o,String key){var v=o.get(key);return v!=null&&v.isJsonPrimitive()&&v.getAsJsonPrimitive().isBoolean()&&v.getAsBoolean();}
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

    /**
     * A tooltip is about to be drawn at mouse x,y. Returns true when DM should move or zoom it; the
     * caller then pushes the matrix and calls {@link #transform}.
     */
    public static boolean begin(net.minecraft.client.gui.Font font,java.util.List<net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent> lines,int x,int y,int screenW,int screenH,net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner positioner){
        if(!active()||lines.isEmpty()||!(Minecraft.getInstance().gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>))return false;
        int w=0,h=0;
        for(var l:lines){w=Math.max(w,l.getWidth(font));h+=l.getHeight(font);}
        if(lines.size()>1)h+=2;
        float s=scale();
        // Where it would be drawn as is, and where the zoomed box fits on screen.
        var plain=positioner.positionTooltip(screenW,screenH,x,y,w,h);
        var fit=positioner.positionTooltip(screenW,screenH,x,y,(int)Math.ceil(w*s),(int)Math.ceil(h*s));
        track(w,h,screenW,screenH,fit.y(),System.nanoTime());
        ux=plain.x();uy=plain.y();px=fit.x();py=fit.y();
        return dy!=0||s!=1f;
    }
    /**
     * Remembers the tooltip on screen (resetting on a different one) and the range it may scroll:
     * only a tooltip taller than the screen scrolls, between its top edge and its bottom edge showing.
     */
    static void track(int width,int height,int screenW,int screenH,int top,long now){
        if(width!=lastW||height!=lastH||screenW!=lastScreenW||screenH!=lastScreenH||now-lastDrawn>FRESH){dy=steps=0;}
        lastW=width;lastH=height;lastScreenW=screenW;lastScreenH=screenH;lastDrawn=now;
        int tall=(int)Math.ceil(height*scale());
        if(tall+2*EDGE>screenH){minDy=Math.min(0,screenH-EDGE-tall-top);maxDy=Math.max(0,EDGE-top);}else{minDy=maxDy=0;}
        dy=Math.clamp(dy,minDy,maxDy);
    }
    /** Zoom about the tooltip's own corner, then shift it by the scroll offset. */
    public static void transform(Matrix3x2fStack pose){
        float s=scale();
        pose.translate(px,py+dy);pose.scale(s,s);pose.translate(-ux,-uy);
    }

    /**
     * Mouse wheel in an inventory or menu. Consumes it only while it moves the tooltip on screen:
     * Ctrl + wheel zooms; otherwise a tooltip taller than the screen scrolls, and once it shows its
     * top or bottom edge (or fits on screen) the wheel goes on to the menu.
     */
    static boolean wheel(double horizontal,double vertical,boolean shift,boolean ctrl,long now){
        if(!active()||now-lastDrawn>FRESH)return false;
        // Always up and down, Shift included (hold it for the full value breakdown and keep scrolling).
        // macOS turns Shift + wheel into horizontal scrolling on its own, so that counts as vertical too.
        double amount=vertical!=0?vertical:horizontal;
        if(amount==0)return false;
        int dir=amount>0?1:-1;
        if(ctrl){steps=Math.clamp(steps+dir*settings.scaleSpeed,-100,100);return true;}
        int next=Math.clamp(dy+dir*settings.scrollSpeed*4,minDy,maxDy);
        if(next==dy)return false;
        dy=next;return true;
    }
    /** Offsets, for checks. */
    static int dy(){return dy;}
    static void reset(){dy=steps=minDy=maxDy=0;lastW=lastH=lastScreenW=lastScreenH=0;lastDrawn=0;}
    static void settingsForTests(int scale,int scrollSpeed,int scaleSpeed){settings.scale=scale;settings.scrollSpeed=scrollSpeed;settings.scaleSpeed=scaleSpeed;settings.sanitize();}

    private static void save(){
        try{
            var tmp=file().resolveSibling("dm-tooltip-scroll.json.tmp");
            Files.writeString(tmp,new Gson().toJson(settings));Files.move(tmp,file(),StandardCopyOption.REPLACE_EXISTING);
        }catch(Exception e){DmChat.send("Could not save tooltip scroll settings.");}
    }
    static void open(){FormPage.open("Scrollable tooltips","Scroll and zoom long item tooltips with the mouse wheel.",DmHome.Category.GENERAL,TooltipScroll::enabled,TooltipScroll::toggle,(p,w,i)->{
        w.toggle("Enabled",null,TooltipScroll::enabled,TooltipScroll::toggle);
        var o=otherScroller();if(o!=null)w.note("Paused: "+o+" is on. Turn it off there and DM's takes over within a few seconds.");
        w.slider("Tooltip scale",50,200,5,()->settings.scale,v->{settings.scale=(int)Math.round(v);save();},v->Math.round(v)+"%");
        w.slider("Scroll speed",1,10,1,()->settings.scrollSpeed,v->{settings.scrollSpeed=(int)Math.round(v);save();},v->String.valueOf(Math.round(v)));
        w.slider("Scale speed",1,10,1,()->settings.scaleSpeed,v->{settings.scaleSpeed=(int)Math.round(v);save();},v->String.valueOf(Math.round(v)));
        w.note("In inventories and menus. Wheel (with or without Shift) scrolls tooltips taller than the screen, stopping at the top and bottom. Ctrl + wheel (⌘ on Mac): zoom. Hovering another item resets it.");
        i.note("Idea from NoammAddons' Scrollable Tooltips (CC0-1.0); DM's own implementation.");
    });}
}
