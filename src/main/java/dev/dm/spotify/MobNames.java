package dev.dm.spotify;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import java.nio.file.*;
import java.util.*;

/** Removes only ordinary mob name render data. No scans, entity mutations or extra drawing. */
public final class MobNames {
    static final class Settings {boolean enabled;}
    private static Settings settings=new Settings();
    private static final Map<String,Boolean> cache=new LinkedHashMap<>(128,.75f,true){@Override protected boolean removeEldestEntry(Map.Entry<String,Boolean> e){return size()>128;}};
    private static Path file(){return FabricLoader.getInstance().getConfigDir().resolve("dm-mob-names.json");}
    static void initialize(){
        try{if(Files.isRegularFile(file())&&Files.size(file())<=8192){var loaded=new Gson().fromJson(Files.readString(file()),Settings.class);if(loaded!=null)settings=loaded;}}
        catch(Exception e){System.getLogger("DM").log(System.Logger.Level.WARNING,"Could not read mob-name preferences; leaving the filter off.");}
    }
    static boolean enabled(){return settings.enabled;}
    static void toggle(){settings.enabled=!settings.enabled;save();}
    private static void save(){try{var tmp=file().resolveSibling("dm-mob-names.json.tmp");Files.writeString(tmp,new Gson().toJson(settings));Files.move(tmp,file(),StandardCopyOption.REPLACE_EXISTING);}catch(Exception e){DmChat.send("Could not save mob-name preferences.");}}
    public static void filter(Entity entity,EntityRenderState state){
        if(!settings.enabled||state.nameTag==null||!(entity instanceof Mob||entity instanceof ArmorStand))return;
        var context=SlayerContext.get();if(!MobNameRules.outsideDungeons(context.skyblock(),CommandIslandContext.current()))return;
        String name=state.nameTag.getString();if(name.length()>512)return;
        boolean hidden; synchronized(cache){hidden=cache.computeIfAbsent(name,MobNameRules::hidden);}
        if(hidden)state.nameTag=null;
    }
    static void open(){FormPage.open("Mob nametags","Hide ordinary mob labels outside Dungeons.",DmHome.Category.TOOLS,MobNames::enabled,MobNames::toggle,(p,w,i)->{
        w.toggle("Hide outside Dungeons",null,MobNames::enabled,MobNames::toggle);
        i.note("Hides standard [Lv...] mob labels on SkyBlock islands. Slayer bosses, minibosses, Blaze demons, cocoons, timers and ownership labels are kept.");
        i.note("Player names, NPC prompts, pets and other holograms are unchanged. Existing Noamm Dungeon settings still apply separately.");
        i.note("Only name drawing is filtered. Mob models, hit flashes, tracking and the original server names stay unchanged.");
    });}
}
