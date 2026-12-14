package dev.dm.spotify;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.monster.Guardian;
import java.nio.file.*;

/** Cosmetic recolouring of the existing lasers at the player's verified T4 boss. */
public final class EmanLasers {
    private static final class Settings {boolean enabled=false;int color=0xFF2EB2;}
    private static Settings settings=new Settings();
    private static Path file(){return FabricLoader.getInstance().getConfigDir().resolve("dm-eman-lasers.json");}
    static void initialize(){try{if(Files.exists(file())){var s=new Gson().fromJson(Files.readString(file()),Settings.class);if(s!=null)settings=s;}}catch(Exception ignored){}settings.color&=0xFFFFFF;}
    static boolean enabled(){return settings.enabled;}
    static void toggle(){settings.enabled=!settings.enabled;save();}
    private static void save(){try{var tmp=file().resolveSibling("dm-eman-lasers.json.tmp");Files.writeString(tmp,new Gson().toJson(settings));Files.move(tmp,file(),StandardCopyOption.REPLACE_EXISTING);}catch(Exception e){DmChat.send("Could not save Voidgloom laser colour.");}}
    public static int tint(Guardian guardian){
        if(!enabled()||!guardian.hasActiveAttackTarget()||guardian.isRemoved()||!guardian.isAlive())return 0;
        var mc=Minecraft.getInstance();if(mc.level==null||guardian.level()!=mc.level)return 0;
        var quest=SlayerContext.get();if(quest.tier()!=4)return 0;
        var boss=mc.level.getEntity(EmanSkip.ownedBossId());
        if(boss==null||!near(guardian.getX()-boss.getX(),guardian.getY()-boss.getY(),guardian.getZ()-boss.getZ()))return 0;
        return 0xFF000000|settings.color;
    }
    static boolean near(double dx,double dy,double dz){return Math.abs(dx)<=.5&&Math.abs(dz)<=.5&&Math.abs(dy)<=5;}
    static void open(){FormPage.open("Voidgloom lasers","Clearer colour for your own T4 boss's existing guardian beams.",DmHome.Category.SLAYER,EmanLasers::enabled,EmanLasers::toggle,(p,w,i)->{
        w.header("Laser colour");w.link("Colour",null,()->DmUi.hex(settings.color),()->ColorPage.open(p,"Voidgloom laser colour",settings.color,"LASER",v->{settings.color=v&0xFFFFFF;save();}));
        w.button("Hot pink",DmUi.Kind.SECONDARY,()->{settings.color=0xFF2EB2;save();p.refresh();});
        i.header("Visibility");i.note("Keeps the real laser's shape, rotation, length and timing. Uses a constant bright colour rather than the normal charging tint. Only your verified live T4 boss; ordinary guardian beams and other bosses stay unchanged.");
        i.note("A laser hidden by another mod stays hidden. This changes colour only, with no extra beam or through-wall effect.");
    });}
}
