package dev.dm.spotify;

import com.google.gson.GsonBuilder;
import dev.dm.mixin.FishingUseMixin;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;

/** DM-owned Soulcry use, gated by a verified personal live Voidgloom and the currently held katana. */
public final class KatanaAbility {
    static final class Settings {
        boolean enabled=false,hud=true,centered=true;
        int delay=2;
        double x=.5,y=.56,scale=1.1;
        void sanitize(){delay=Math.clamp(delay,1,2);x=finite(x,.5,0,1);y=finite(y,.56,0,1);scale=finite(scale,1.1,.5,4);}
    }
    private static Settings settings=new Settings();
    static final KatanaCycle cycle=new KatanaCycle();
    private static Object world;
    private static String reason="";

    private static final com.google.gson.Gson JSON=new GsonBuilder().setPrettyPrinting().create();
    private static final Set<String> IDS=Set.of("VOIDEDGE_KATANA","VORPAL_KATANA","ATOMSPLIT_KATANA","STARRED_ATOMSPLIT_KATANA");
    private static final Pattern MANA=Pattern.compile("(?:^|\\s)-[\\d,.]+\\s*(?:✎\\s*)?Mana\\s*\\(Soulcry\\)",Pattern.CASE_INSENSITIVE);
    private static final Pattern USED=Pattern.compile("^Used Soulcry!(?:\\s*\\([\\d,.]+ Mana\\))?$",Pattern.CASE_INSENSITIVE);
    private static final Pattern COOLDOWN=Pattern.compile("^(?:This ability is on cooldown for |You must wait )([\\d.]+)s?(?:\\.| before using this ability again!)$");
    private static final IonicSlayerControls.Feature IONIC=IonicSlayerControls.FEATURES.stream().filter(f->f.path().equals("AutoSoulcry")).findFirst().orElseThrow();
    private static Path file(){return FabricLoader.getInstance().getConfigDir().resolve("dm-auto-katana.json");}
    private static double finite(double v,double d,double lo,double hi){return Double.isFinite(v)?Math.clamp(v,lo,hi):d;}
    static boolean enabled(){return settings.enabled;}
    static boolean supportedId(String id){return IDS.contains(id);}
    static boolean katana(ItemStack item){return supportedId(FishingHelper.itemId(item));}
    private static boolean ionicOff(){return !FabricLoader.getInstance().isModLoaded("ionic")||Boolean.FALSE.equals(IonicSlayerControls.enabled(IONIC));}
    private static void claim(){if(Boolean.TRUE.equals(IonicSlayerControls.enabled(IONIC)))IonicSlayerControls.toggle(IONIC);}
    static void toggle(){settings.enabled=!settings.enabled;cycle.reset();if(settings.enabled)claim();save();}
    static void initialize(){
        try{if(Files.exists(file())){var s=JSON.fromJson(Files.readString(file()),Settings.class);if(s!=null)settings=s;}}catch(Exception ignored){}
        settings.sanitize();
        ClientLifecycleEvents.CLIENT_STARTED.register(mc->{if(settings.enabled)claim();});
        ClientTickEvents.END_CLIENT_TICK.register(mc->tick());
        UseItemCallback.EVENT.register((player,level,hand)->{
            if(settings.enabled&&player==Minecraft.getInstance().player&&hand==InteractionHand.MAIN_HAND&&ionicOff()&&VoidgloomBoss.ownedBossId()>=0&&katana(player.getMainHandItem())){
                long now=System.nanoTime();cycle.attempt(VoidgloomBoss.clock.at(now),now/1e9);
            }
            return InteractionResult.PASS;
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("spotify_dm","auto_katana"),(g,d)->{
            var mc=Minecraft.getInstance();if(settings.enabled&&settings.hud&&mc.player!=null&&mc.gui.screen()==null&&!mc.gui.hud.isHidden()&&katana(mc.player.getMainHandItem())&&ownQuest())draw(g,false);
        });
    }
    private static boolean ownQuest(){var q=SlayerContext.get();return q.skyblock()&&q.quest()&&q.kind()==SlayerData.Kind.ENDERMAN&&q.lines().stream().anyMatch(s->s.contains("Slay the boss!"));}
    private static boolean ready(){var mc=Minecraft.getInstance();return settings.enabled&&mc.level!=null&&mc.player!=null&&mc.player.isAlive()&&mc.gameMode!=null&&mc.getConnection()!=null&&mc.gui.screen()==null&&mc.isWindowActive()&&ionicOff()&&ownQuest();}
    private static boolean canUse(){var mc=Minecraft.getInstance();return !mc.player.isUsingItem()&&((FishingUseMixin)mc).dm$rightClickDelay()<=0&&!mc.player.getCooldowns().isOnCooldown(mc.player.getMainHandItem());}
    private static boolean use(){
        var mc=Minecraft.getInstance();if(!ready()||VoidgloomBoss.ownedBossId()<0||!katana(mc.player.getMainHandItem())||!canUse())return false;
        ((FishingUseMixin)mc).dm$useItem();return true;
    }
    private static void tick(){
        var mc=Minecraft.getInstance();if(world!=mc.level){world=mc.level;cycle.reset();}
        if(!settings.enabled)return;
        int own=VoidgloomBoss.ownedBossId();double server=VoidgloomBoss.clock.at(System.nanoTime()),wall=System.nanoTime()/1e9;
        reason=!ionicOff()?"Paused: turn off Ionic Soulcry":!ownQuest()?"":own<0?"Waiting for your boss":VoidgloomBoss.clock.stale(System.nanoTime())?"Waiting for server time":"";
        boolean active=ready()&&reason.isEmpty();
        String key=mc.player!=null&&katana(mc.player.getMainHandItem())?mc.player.getInventory().getSelectedSlot()+":"+FishingHelper.identity(mc.player.getMainHandItem()):null;
        cycle.step(own,key,active,active&&canUse(),settings.delay,server,wall,KatanaAbility::use);
    }
    static boolean confirms(String text,boolean overlay){String s=SlayerData.clean(text);return overlay?MANA.matcher(s).find():USED.matcher(s).matches();}
    public static void message(String text,boolean overlay){
        var mc=Minecraft.getInstance();if(!settings.enabled||!mc.isSameThread()||mc.player==null||!ownQuest()||VoidgloomBoss.ownedBossId()<0||!katana(mc.player.getMainHandItem()))return;
        double wall=System.nanoTime()/1e9,server=VoidgloomBoss.clock.at(System.nanoTime());String plain=SlayerData.clean(text);
        if(confirms(text,overlay)){cycle.confirm(server,wall);return;}
        if(!cycle.recent(wall))return;
        var m=COOLDOWN.matcher(plain);if(m.matches())try{cycle.reject(Double.parseDouble(m.group(1)),false,server,wall);}catch(NumberFormatException ignored){}
        else if(plain.equals("You don't have enough Mana to use this ability!")||plain.equals("Not enough mana!")||plain.startsWith("You do not have enough mana")||plain.startsWith("You need at least ")&&plain.toLowerCase(Locale.ROOT).contains("mana"))cycle.reject(2,true,server,wall);
    }
    private static String label(boolean sample){
        if(sample)return "Soulcry · Activated";
        if(!reason.isEmpty())return "Soulcry · "+reason;
        double left=cycle.remaining(VoidgloomBoss.clock.at(System.nanoTime()));
        String suffix=String.format(Locale.ROOT," %.1fs",left);
        return "Soulcry · "+switch(cycle.status){
            case DELAY->"Readying";case BUSY->"Waiting for item use";case REQUESTED->"Requested";
            case ACTIVATED->"Activated";case COOLDOWN->"Cooldown"+suffix;
            case UNCONFIRMED->"Unconfirmed · retry"+suffix;case MANA->"Not enough mana";case IDLE->"Paused";
        };
    }
    private static int[] bounds(int w,int h){double s=Math.min(settings.scale,Math.max(1,w-8)/270d);int width=(int)Math.ceil(270*s),height=(int)Math.ceil(12*s);return new int[]{settings.centered?(w-width)/2:(int)Math.clamp(settings.x*w,0,Math.max(0,w-width)),(int)Math.clamp(settings.y*h,0,Math.max(0,h-height)),width,height};}
    private static void draw(GuiGraphicsExtractor g,boolean sample){
        var b=bounds(g.guiWidth(),g.guiHeight());double s=Math.min(settings.scale,Math.max(1,g.guiWidth()-8)/270d);var pose=g.pose();pose.pushMatrix();try{
            pose.translate(b[0],b[1]);pose.scale((float)s,(float)s);var font=Minecraft.getInstance().font;String label=label(sample);
            int color=sample||cycle.status==KatanaCycle.Status.ACTIVATED?0xFF81EBAC:!reason.isEmpty()||cycle.status==KatanaCycle.Status.UNCONFIRMED||cycle.status==KatanaCycle.Status.MANA?0xFFFFC477:0xFF92DEEE;
            g.text(font,label,(270-font.width(label))/2,0,color,true);
        }finally{pose.popMatrix();}
    }
    static void preview(GuiGraphicsExtractor g){draw(g,true);}
    static void open(){HudStudio.open(model(),DmHome.Category.SLAYER);}
    static HudStudio.Model model(){return new HudStudio.Model(){
        public String title(){return "Auto katana";}public int[] bounds(int w,int h){return KatanaAbility.bounds(w,h);}
        public void moveTo(double x,double y,int w,int h){settings.centered=false;settings.x=Math.clamp(x,0,w)/(double)Math.max(1,w);settings.y=Math.clamp(y,0,h)/(double)Math.max(1,h);}
        public double scale(){return settings.scale;}public void scale(double v){settings.scale=finite(v,1.1,.5,4);}public double maxScale(){return 4;}
        public boolean centerX(){return settings.centered;}public void centerX(boolean v,int w,int h){settings.x=bounds(w,h)[0]/(double)Math.max(1,w);settings.centered=v;}
        public void reset(){settings.x=.5;settings.y=.56;settings.scale=1.1;settings.centered=true;}
        public void draw(GuiGraphicsExtractor g){preview(g);}public void save(){KatanaAbility.save();}
        public java.util.function.BooleanSupplier enabled(){return KatanaAbility::enabled;}public Runnable toggle(){return KatanaAbility::toggle;}
        public void controls(DmStudio.Form f,HudStudio page){
            f.header("Soulcry");f.toggle("Show status","Requested means attempted; Activated requires the server's Soulcry message.",()->settings.hud,()->{settings.hud=!settings.hud;KatanaAbility.save();});
            f.slider("Delay after drawing",1,2,1,()->settings.delay,v->{settings.delay=(int)v;KatanaAbility.save();},v->Math.round(v)+" ticks");
        }
        public String note(){return "Uses only your held Voidedge, Vorpal or Atomsplit, during your own live Voidgloom. Never swaps slots. Waits for cooldown and refreshes while held. Menus, losing focus and another active Ionic Soulcry pause DM. Enabling DM turns off Ionic Soulcry. Server cooldowns still apply.";}
    };}
    private static void save(){settings.sanitize();try{Files.createDirectories(file().getParent());var tmp=file().resolveSibling("dm-auto-katana.json.tmp");Files.writeString(tmp,JSON.toJson(settings));Files.move(tmp,file(),StandardCopyOption.REPLACE_EXISTING);}catch(Exception e){DmChat.send("Could not save auto katana settings.");}}
}
