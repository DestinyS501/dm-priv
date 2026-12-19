package dev.dm.spotify;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.texture.DynamicTexture;
import java.nio.file.*;

/** Reuses one row of vanilla's existing 16x16 overlay. No tick hooks or additional draws. */
public final class HurtFlash {
    static final class Settings {
        boolean enabled=false;
        int color=HurtFlashStyle.HOT_PINK;
        double strength=.5;
        void sanitize(){color&=0xFFFFFF;strength=HurtFlashStyle.strength(strength);}
    }
    private static Settings settings=new Settings();
    private static DynamicTexture atlas;
    private static Path file(){return FabricLoader.getInstance().getConfigDir().resolve("dm-hurt-flash.json");}
    static void initialize(){
        try{if(Files.exists(file())){var loaded=new Gson().fromJson(Files.readString(file()),Settings.class);if(loaded!=null)settings=loaded;}}
        catch(Exception e){org.slf4j.LoggerFactory.getLogger("DM").warn("Could not read mob damage flash settings; using defaults.",e);}
        settings.sanitize();refreshTexture();
    }
    static boolean enabled(){return settings.enabled;}
    static void toggle(){settings.enabled=!settings.enabled;save();}
    /** Called immediately before vanilla uploads a newly created atlas. */
    public static void attach(DynamicTexture texture){atlas=texture;writeRow();}
    public static void detach(DynamicTexture texture){if(atlas==texture)atlas=null;}
    private static boolean writeRow(){
        if(atlas==null)return false;
        var image=atlas.getPixels();
        if(image==null||image.isClosed()||image.getWidth()!=16||image.getHeight()!=16)return false;
        int pixel=HurtFlashStyle.pixel(settings.color,settings.strength);
        for(int x=0;x<16;x++)image.setPixel(x,HurtFlashStyle.CUSTOM_ROW,pixel);
        return true;
    }
    private static void refreshTexture(){if(writeRow())atlas.upload();}
    public static int coordinates(int original,boolean mob){return HurtFlashStyle.coordinates(original,settings.enabled&&atlas!=null,mob);}
    private static void save(){
        try{
            var tmp=file().resolveSibling("dm-hurt-flash.json.tmp");
            Files.writeString(tmp,new Gson().toJson(settings));Files.move(tmp,file(),StandardCopyOption.REPLACE_EXISTING);
        }catch(Exception e){DmChat.send("Could not save mob damage flash settings.");}
    }
    static void open(){FormPage.open("Mob damage flash","Choose the colour of a mob's normal damage flash.",DmHome.Category.COMBAT,HurtFlash::enabled,HurtFlash::toggle,(p,w,i)->{
        w.toggle("Enabled",null,HurtFlash::enabled,HurtFlash::toggle);
        w.link("Colour",null,()->DmUi.hex(settings.color),()->ColorPage.open(p,"Damage flash colour",settings.color,"DAMAGE",v->{settings.color=v&0xFFFFFF;refreshTexture();save();}));
        w.button("Hot pink",DmUi.Kind.SECONDARY,()->{settings.color=HurtFlashStyle.HOT_PINK;refreshTexture();save();p.refresh();});
        w.slider("Flash strength",0,1,.01,()->settings.strength,v->{settings.strength=HurtFlashStyle.strength(v);refreshTexture();save();},v->Math.round(v*100)+"%");
        i.note("Applies to hostile and passive mobs using Minecraft's normal damage overlay. Players and armour stands keep their usual flash.");
        i.note("0% hides the coloured flash; 100% gives a solid colour. Turn the feature off to restore vanilla red. Flash timing and textures are unchanged.");
    });}
}
