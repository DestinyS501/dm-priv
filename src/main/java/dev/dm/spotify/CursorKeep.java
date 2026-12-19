package dev.dm.spotify;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import java.nio.file.*;

/**
 * No cursor reset: when a menu closes and another opens moments later (SkyBlock often swaps menus
 * this way), Minecraft re-centres the cursor. This puts it back where it was. Independent DM
 * implementation of the idea behind Odin's "No Cursor Reset" (odtheking/Odin, BSD-3-Clause).
 */
public final class CursorKeep {
    static final class Settings {
        boolean enabled=true;
        int windowMs=150;
        boolean containersOnly=true;
        void sanitize(){windowMs=Math.clamp(windowMs,0,1000);}
    }
    private static Settings settings=new Settings();
    private static double savedX,savedY;
    private static long grabbedAt=-1;
    private CursorKeep(){}
    private static Path file(){return FabricLoader.getInstance().getConfigDir().resolve("dm-cursor.json");}
    static void initialize(){
        try{if(Files.exists(file())){var loaded=new Gson().fromJson(Files.readString(file()),Settings.class);if(loaded!=null)settings=loaded;}}
        catch(Exception e){org.slf4j.LoggerFactory.getLogger("DM").warn("Could not read cursor settings; using defaults.",e);}
        settings.sanitize();
    }
    static boolean enabled(){return settings.enabled;}
    static void toggle(){settings.enabled=!settings.enabled;save();}

    /** Mouse is about to be captured (a menu closed): remember where the cursor was. */
    public static void grabbing(double x,double y){savedX=x;savedY=y;grabbedAt=System.currentTimeMillis();}
    /** Mouse was just released for {@code screen}: the position to restore, or null to keep vanilla's centre. */
    public static double[] released(Screen screen){
        long at=grabbedAt;grabbedAt=-1;
        if(at<0)return null;
        return restore(settings.enabled,System.currentTimeMillis()-at,settings.windowMs,screen instanceof AbstractContainerScreen<?>,settings.containersOnly)?new double[]{savedX,savedY}:null;
    }
    /** Pure decision, for checks: only a menu opened within the window after the previous one closed. */
    static boolean restore(boolean enabled,long sinceClose,int windowMs,boolean container,boolean containersOnly){
        return enabled&&sinceClose>=0&&sinceClose<=windowMs&&(container||!containersOnly);
    }
    private static void save(){
        try{
            var tmp=file().resolveSibling("dm-cursor.json.tmp");
            Files.writeString(tmp,new Gson().toJson(settings));Files.move(tmp,file(),StandardCopyOption.REPLACE_EXISTING);
        }catch(Exception e){DmChat.send("Could not save cursor settings.");}
    }
    static void open(){FormPage.open("No cursor reset","Keep the cursor where it was when one menu replaces another.",DmHome.Category.GENERAL,CursorKeep::enabled,CursorKeep::toggle,(p,w,i)->{
        w.toggle("Enabled",null,CursorKeep::enabled,CursorKeep::toggle);
        w.slider("Time window",0,1000,10,()->settings.windowMs,v->{settings.windowMs=(int)Math.round(v);save();},v->Math.round(v)+" ms");
        w.note("A menu that opens within this time of the last one closing keeps your cursor position. 150 ms covers SkyBlock's menu swaps; opening a menu yourself later still centres it.");
        w.toggle("Only container menus","Chests, SkyBlock menus, anvils and similar. Off also covers other screens.",()->settings.containersOnly,()->{settings.containersOnly=!settings.containersOnly;save();});
        i.note("Idea from Odin's No Cursor Reset (BSD-3-Clause); DM's own implementation.");
    });}
}
