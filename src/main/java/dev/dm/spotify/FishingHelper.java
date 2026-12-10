package dev.dm.spotify;

import com.google.gson.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import java.nio.file.*;
import java.util.*;

/** DM fishing helpers: own-bobber pull, bounded recast recovery and transactional ability swaps. */
public final class FishingHelper {
    static final class Settings {
        boolean enabled=false,pull=true,recast=true,recovery=true,ability=true,backupRecast=true;
        double backupDelay=3;
        int pullDelay=1,pullVariance=0,recastDelay=4,recastVariance=1,recoveryInterval=189,clicks=1,abilityDelay=4;
        FishingCycle.Ability type=FishingCycle.Ability.HYPERION;
        void sanitize(){pullDelay=Math.clamp(pullDelay,0,20);pullVariance=Math.clamp(pullVariance,0,10);recastDelay=Math.clamp(recastDelay,2,40);recastVariance=Math.clamp(recastVariance,0,10);recoveryInterval=Math.clamp(recoveryInterval,20,600);clicks=Math.clamp(clicks,1,5);abilityDelay=Math.clamp(abilityDelay,2,40);if(type==null)type=FishingCycle.Ability.HYPERION;backupDelay=Double.isFinite(backupDelay)?Math.clamp(backupDelay,1,10):3;}
        FishingCycle.Options options(){return new FishingCycle.Options(pull,recast,recovery,ability,pullDelay,recastDelay,recastVariance,recoveryInterval,clicks,abilityDelay,type,backupRecast,backupDelay);}
    }
    private static Settings settings=new Settings();
    private static final Gson JSON=new GsonBuilder().setPrettyPrinting().create();
    static final FishingCycle cycle=new FishingCycle();
    static final MinecraftDriver driver=new MinecraftDriver();
    private static Set<String> catches=Set.of();
    private static Object world;
    private static long ticks;
    private static Object ionicState;
    private static boolean ionicResolved;
    private static String notice="";
    private static Path file(){return FabricLoader.getInstance().getConfigDir().resolve("dm-fishing-helper.json");}
    static boolean enabled(){return settings.enabled;}
    static void initialize(){
        try{if(Files.exists(file())&&Files.size(file())<32768){var s=JSON.fromJson(Files.readString(file()),Settings.class);if(s!=null)settings=s;}}catch(Exception ignored){}
        settings.sanitize();
        try(var in=FishingHelper.class.getResourceAsStream("/assets/spotify_dm/fishing-catches.json")){
            if(in!=null){var parsed=JSON.fromJson(new java.io.InputStreamReader(in,java.nio.charset.StandardCharsets.UTF_8),String[].class);catches=Set.copyOf(Arrays.asList(parsed));}
        }catch(Exception ignored){}
        ClientLifecycleEvents.CLIENT_STARTED.register(mc->{if(enabled())claimIonic();});
        ClientPlayConnectionEvents.DISCONNECT.register((h,mc)->{world=null;cycle.reset();});
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            ticks++;if(world!=mc.level){world=mc.level;cycle.reset();}
            if(!enabled())return;
            try{cycle.tick(driver,settings.options(),ticks,System.nanoTime());}
            catch(RuntimeException e){try{cycle.cancel(driver,"Paused after an item-use error. Cast again to resume.");}catch(RuntimeException ignored){cycle.reset();}}
        });
    }
    static void toggle(){
        if(enabled()){settings.enabled=false;try{cycle.cancel(driver,"Fishing helper is off.");}catch(RuntimeException ignored){cycle.reset();}}
        else {if(!claimIonic()){DmChat.send(notice);return;}settings.enabled=true;cycle.reset();}
        save();
    }
    /** Public Ionic config API only. No Ionic module is required or bundled with DM. */
    private static Object ionicState(){
        if(!ionicResolved){ionicResolved=true;Object module=SlayerReflect.singleton("ionic","foo.starred.ionic.module.impl.general.fish.impl.AutoFish");ionicState=SlayerReflect.get(SlayerReflect.get(module,"getConfig"),"getState");}
        return ionicState;
    }
    static boolean ionicActive(){
        if(!FabricLoader.getInstance().isModLoaded("ionic"))return false;
        Object state=ionicState();return state==null||!Boolean.FALSE.equals(SlayerReflect.get(state,"getValue"));
    }
    static boolean claimIonic(){
        if(!ionicActive()){notice="";return true;}
        try{var state=ionicState();if(state!=null)state.getClass().getMethod("setValue",Object.class).invoke(state,Boolean.FALSE);}
        catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){}
        if(ionicActive()){notice="Turn off Ionic's Auto fish first; DM is paused to prevent overlapping actions.";return false;}
        notice="Ionic's Auto fish is off; DM owns fishing.";return true;
    }
    static String status(){return enabled()&&ionicActive()?"Ionic Auto fish is on; toggle DM off/on to hand fishing over.":cycle.status();}
    static String itemId(ItemStack item){
        var data=item.get(DataComponents.CUSTOM_DATA);if(data==null)return "";var nbt=data.copyTag();String id=nbt.getStringOr("id","");return id.isEmpty()?nbt.getCompoundOrEmpty("ExtraAttributes").getStringOr("id",""):id;
    }
    static String identity(ItemStack item){
        var data=item.get(DataComponents.CUSTOM_DATA);if(data==null)return itemId(item);
        var nbt=data.copyTag();String uuid=nbt.getStringOr("uuid",nbt.getCompoundOrEmpty("ExtraAttributes").getStringOr("uuid",""));return itemId(item)+"|"+uuid;
    }
    static boolean rod(ItemStack item){return item.is(Items.FISHING_ROD)&&!itemId(item).isEmpty()&&!Set.of("GRAPPLING_HOOK","SOUL_WHIP","FLAMING_FLAY").contains(itemId(item));}
    public static void metadata(int id){
        if(!enabled())return;var mc=Minecraft.getInstance();
        if(!mc.isSameThread()||mc.level==null||mc.player==null)return;
        var entity=mc.level.getEntity(id);var bobber=mc.player.fishing;
        if(cycle.pendingEel()&&entity instanceof ArmorStand&&entity.distanceToSqr(mc.player)<=144){
            var name=entity.getCustomName();if(name!=null&&fireEelSpawnName(name.getString()))cycle.eelSeen(System.nanoTime());
        }
        if(!settings.pull)return;
        if(!(entity instanceof ArmorStand marker)||!biteCue(marker,bobber,mc.player)||!driver.ready())return;
        int delay=settings.pullDelay+(settings.pullVariance>0?java.util.concurrent.ThreadLocalRandom.current().nextInt(settings.pullVariance+1):0);
        cycle.bite(bobber.getId(),ticks,delay);
    }
    public static void message(String raw,boolean overlay){
        if(!enabled()||!cycle.session()&&!cycle.busy())return;var mc=Minecraft.getInstance();if(!mc.isSameThread())return;
        String text=raw.replaceAll("§.","").replace('\u00a0',' ').trim();
        if(!overlay&&cocoonMessage(text)&&driver.ready())cycle.cocoon(driver,settings.options(),ticks,System.nanoTime(),text.equals("CAUGHT! You cocooned a Fire Eel!"));
        else if(!overlay&&catches.contains(text)&&driver.ready())cycle.catchMessage(driver,System.nanoTime());
        else if(rejected(text)&&driver.ready())cycle.abilityFailure();
    }
    static boolean cocoonMessage(String text){return text.matches("^CAUGHT! You cocooned (?:a|an) [A-Za-z][A-Za-z '\\-]+!$");}
    static boolean fireEelSpawnName(String text){
        String plain=text.replaceAll("§.","");
        return plain.contains("Fire Eel")&&(plain.contains("❤")||plain.contains("♥"))&&!plain.toLowerCase(Locale.ROOT).contains("cocoon");
    }
    static boolean biteCue(ArmorStand marker,FishingHook bobber,net.minecraft.world.entity.player.Player player){
        if(bobber==null||bobber.getOwner()!=player||!bobber.isAlive()||marker.distanceToSqr(bobber)>4)return false;
        var name=marker.getCustomName();return name!=null&&name.getString().replaceAll("§.","").trim().equals("!!!");
    }
    static boolean rejected(String text){return text.equals("Not enough mana!")||text.startsWith("You do not have enough mana")||text.startsWith("This ability is on cooldown")||text.startsWith("You need at least ")&&text.toLowerCase(Locale.ROOT).contains("mana");}
    static final class MinecraftDriver implements FishingCycle.Driver {
        private Minecraft mc(){return Minecraft.getInstance();}
        private ItemStack stack(int slot){return slot>=0&&slot<9&&mc().player!=null?mc().player.getInventory().getItem(slot):ItemStack.EMPTY;}
        public boolean ready(){var mc=mc();return mc.player!=null&&mc.level!=null&&mc.gameMode!=null&&mc.getConnection()!=null&&mc.player.isAlive()&&mc.gui.screen()==null&&mc.isWindowActive()&&SlayerContext.get().skyblock()&&!ionicActive();}
        public int slot(){return mc().player==null?-1:mc().player.getInventory().getSelectedSlot();}
        public String itemId(int slot){return FishingHelper.itemId(stack(slot));}
        public String identity(int slot){return FishingHelper.identity(stack(slot));}
        public boolean rod(int slot){return FishingHelper.rod(stack(slot));}
        public int hook(){if(mc().player==null)return -1;FishingHook hook=mc().player.fishing;return hook!=null&&hook.isAlive()&&hook.getOwner()==mc().player?hook.getId():-1;}
        public boolean hookedCreature(){if(mc().player==null)return false;var hook=mc().player.fishing;return hook!=null&&hook.getOwner()==mc().player&&hook.getHookedIn()!=null&&hook.getHookedIn().isAlive();}
        public float yaw(){return mc().player==null?0:mc().player.getYRot();}
        public float pitch(){return mc().player==null?0:mc().player.getXRot();}
        public void aim(float yaw,float pitch){if(mc().player!=null){mc().player.setYRot(yaw);mc().player.setXRot(pitch);}}
        public void select(int slot){if(mc().player!=null&&slot>=0&&slot<9)mc().player.getInventory().setSelectedSlot(slot);}
        public boolean canUse(){var mc=mc();return mc.player!=null&&!mc.player.isUsingItem()&&((dev.dm.mixin.FishingUseMixin)mc).dm$rightClickDelay()<=0&&!mc.player.getCooldowns().isOnCooldown(mc.player.getMainHandItem());}
        public boolean use(){
            if(!ready()||!canUse())return false;
            // Minecraft, Fabric and NoPo still get their normal chance to block the right click.
            // An attempted right click is not proof that Hypixel activated the ability.
            ((dev.dm.mixin.FishingUseMixin)mc()).dm$useItem();return true;
        }
        public boolean fluid(){
            var mc=mc();if(mc.player==null||mc.level==null)return false;var from=mc.player.getEyePosition();
            var hit=mc.level.clip(new ClipContext(from,from.add(mc.player.getLookAngle().scale(20)),ClipContext.Block.COLLIDER,ClipContext.Fluid.ANY,mc.player));
            return hit.getType()==HitResult.Type.BLOCK&&!mc.level.getFluidState(hit.getBlockPos()).isEmpty();
        }
    }
    static Settings readIonic(JsonObject root){
        var s=new Settings();JsonObject values=root.getAsJsonObject("@ionic:data").getAsJsonObject("data");
        s.pull=bool(values,"autoFish.pull$enabled",s.pull);s.recast=bool(values,"autoFish.recast$enabled",s.recast);s.recovery=bool(values,"autoFish.recast$check",s.recovery);s.ability=bool(values,"autoFish.hyperion$enabled",s.ability);
        s.pullDelay=num(values,"autoFish.pull$delay",s.pullDelay);s.pullVariance=num(values,"autoFish.pull$variance",s.pullVariance);s.recastDelay=2+num(values,"autoFish.recast$delay",2);s.recastVariance=num(values,"autoFish.recast$variance",s.recastVariance);s.recoveryInterval=num(values,"autoFish.recast$checkInterval",s.recoveryInterval);s.clicks=num(values,"autoFish.ability$clicks",s.clicks);s.abilityDelay=num(values,"autoFish.ability$recast",s.abilityDelay);
        int type=num(values,"autoFish.ability$type",0);if(type>=0&&type<FishingCycle.Ability.values().length)s.type=FishingCycle.Ability.values()[type];s.sanitize();return s;
    }
    private static boolean bool(JsonObject v,String key,boolean fallback){try{return v.has(key)?v.get(key).getAsBoolean():fallback;}catch(RuntimeException e){return fallback;}}
    private static int num(JsonObject v,String key,int fallback){try{return v.has(key)?v.get(key).getAsInt():fallback;}catch(RuntimeException e){return fallback;}}
    private static void importIonic(){
        try{var path=FabricLoader.getInstance().getConfigDir().resolve("ionic/config/Config.json");var loaded=readIonic(JsonParser.parseString(Files.readString(path)).getAsJsonObject());loaded.enabled=settings.enabled;settings=loaded;cycle.cancel(driver,"Ionic settings imported. Cast your rod to start.");save();open();}
        catch(Exception e){DmChat.send("Could not import Ionic fishing settings.");}
    }
    static void open(){DmStudio.show(()->new FormPage("Fishing helper","Own-bobber pull, recasting and ability use with rod restoration.",DmHome.Category.FISHING,(p,w,i)->{
        w.toggle("Auto pull","Reel only at !!! beside your own bobber.",()->settings.pull,()->{settings.pull=!settings.pull;save();});
        w.slider("Pull delay",0,20,1,()->settings.pullDelay,v->{settings.pullDelay=(int)v;save();},v->(int)v+" ticks");
        w.slider("Pull delay variation",0,10,1,()->settings.pullVariance,v->{settings.pullVariance=(int)v;save();},v->"0–"+(int)v+" ticks");
        w.toggle("Auto recast","After a pull or ability sequence. Cast manually once to start.",()->settings.recast,()->{settings.recast=!settings.recast;save();});
        w.slider("Recast delay",2,40,1,()->settings.recastDelay,v->{settings.recastDelay=(int)v;save();},v->(int)v+" ticks");
        w.slider("Recast delay variation",0,10,1,()->settings.recastVariance,v->{settings.recastVariance=(int)v;save();},v->"0–"+(int)v+" ticks");
        w.toggle("Delayed backup recast","Only if your bobber is missing; cocoons keep fishing active.",()->settings.backupRecast,()->{settings.backupRecast=!settings.backupRecast;save();});
        w.slider("Backup recast delay",1,10,.1,()->settings.backupDelay,v->{settings.backupDelay=v;save();},v->String.format(Locale.ROOT,"%.1f s",v));
        w.toggle("Missing-bobber recovery","Normal recovery checks, plus one delayed backup if enabled.",()->settings.recovery,()->{settings.recovery=!settings.recovery;save();});
        w.slider("Recovery check interval",20,600,1,()->settings.recoveryInterval,v->{settings.recoveryInterval=(int)v;save();},v->(int)v+" ticks");
        w.toggle("Use ability after a catch","Only a server catch line during your own fishing session.",()->settings.ability,()->{settings.ability=!settings.ability;save();});
        w.note("Fire Eel cocoons: keep fishing for 5 seconds; use the ability when an eel appears or hooks on, then clear the rod and recast.");
        w.choice("Ability",List.of(FishingCycle.Ability.values()),()->settings.type,v->{settings.type=v;save();},v->v.title);
        w.slider("Ability uses",1,5,1,()->settings.clicks,v->{settings.clicks=(int)v;save();},v->(int)v+" uses");
        w.slider("Delay after ability",2,40,1,()->settings.abilityDelay,v->{settings.abilityDelay=(int)v;save();},v->(int)v+" ticks");
        i.add(54,(g,x,y,width,mx,my)->g.textWithWordWrap(Minecraft.getInstance().font,net.minecraft.network.chat.Component.literal(status()),x,y,width,DmUi.FAINT,false),null,0,true);
        i.button("Import Ionic settings",DmUi.Kind.SECONDARY,FishingHelper::importIonic);
        i.button("Pause this session",DmUi.Kind.SECONDARY,()->{cycle.cancel(driver,"Paused. Cast again to resume.");p.refresh();});
        i.note("DM disables Ionic's Auto fish when enabled. Other Ionic features stay available. Menus, unfocusing and manual hotbar/aim changes pause DM.");
        i.note("Hyperion aims down briefly and restores your view. Your normal item-use protections remain active.");
    }).feature(FishingHelper::enabled,FishingHelper::toggle));}
    private static void save(){settings.sanitize();try{Files.createDirectories(file().getParent());var tmp=file().resolveSibling("dm-fishing-helper.json.tmp");Files.writeString(tmp,JSON.toJson(settings));Files.move(tmp,file(),StandardCopyOption.REPLACE_EXISTING);}catch(Exception e){DmChat.send("Could not save fishing helper settings.");}}
}
