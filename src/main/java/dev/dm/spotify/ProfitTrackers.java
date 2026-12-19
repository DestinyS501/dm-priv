package dev.dm.spotify;

import com.google.gson.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import java.nio.file.*;
import java.util.*;

/** Owns the four profit trackers: settings, saving, the shared HUD element, tick and chat routing. */
final class ProfitTrackers {
    static final class Settings {
        SkyData.Source trackerSource=SkyData.Source.INSTANT_BUY;
        boolean excludeHidden=true,profitPerHour=true,showUptime=true,recentDrops=true;
        int afkSeconds=60;
        boolean alertChat=true,alertTitle=true,alertSound=true;Boolean alertTotem=null;
        double alertThreshold=5_000_000;
        boolean voidgloomInNest=false,voidgloomInNoArea=true,revenantInGraveyard=true;
        boolean corpseOnlyInMineshaft=true;
        boolean valueTooltip=true,valuePanel=true,tooltipScroll=true;
        /** Beside the inventory unless moved; position as screen fractions. */
        boolean panelAuto=true;double panelX=0.02,panelY=0.12,panelScale=1;
        /** Storage value beside chests, backpacks, ender chest and vault. */
        boolean chestValue=true;int chestTop=5;
        /** Craft flips beside the bazaar. */
        boolean flipsHud=true,flipForge=false,flipHideCrowded=false,slayerSessions=true,luckTooltip=true;int flipRows=10;double flipMinWeek=50_000,flipTax=1.25;
        /** Magic find for drop luck; read from the tab list's Stats widget when shown. */
        double magicFind=0;boolean magicFindAuto=true;SkyData.Source valueSource=SkyData.Source.INSTANT_SELL;int enchantCap=7,starCap=3;
        boolean totem(){return alertTotem!=null?alertTotem:!(FabricLoader.getInstance().isModLoaded("nopo")&&FabricLoader.getInstance().isModLoaded("skyhanni"));}
    }
    private static final class Saved { Settings settings; Map<String,TrackerSave> trackers=new LinkedHashMap<>(); }
    private static final class TrackerSave { ProfitTracker.Hud hud; Map<String,ProfitTracker.Data> total; }

    private static final Gson GSON=new GsonBuilder().setPrettyPrinting().create();
    private static Settings settings=new Settings();
    static final SlayerProfit SLAYER=new SlayerProfit();
    static final FishingProfit FISHING=new FishingProfit();
    static final CorpseProfit CORPSE=new CorpseProfit();
    static final ExcavatorProfit EXCAVATOR=new ExcavatorProfit();
    static final List<ProfitTracker> ALL=List.of(SLAYER,FISHING,CORPSE,EXCAVATOR);
    static final ItemGainFeed FEED=new ItemGainFeed();
    private static boolean dirty;
    private static long savedAt,lastActive,lastTick;
    private static int ticks;
    private static double lastX,lastY,lastZ;
    private static float lastYaw;

    private ProfitTrackers(){}
    static Settings settings(){return settings;}
    static Path file(){return FabricLoader.getInstance().getConfigDir().resolve("dm-profit-trackers.json");}
    static void markDirty(){dirty=true;}

    static void initialize(){
        load();
        SkyData.start();
        ItemValueTooltip.initialize();
        TooltipScroll.initialize();
        ProfitScreens.initialize();
        FEED.listen(g->{lastActive=System.currentTimeMillis();for(var t:ALL)if(t instanceof GainListener l)l.gain(g);});
        ClientTickEvents.END_CLIENT_TICK.register(ProfitTrackers::tick);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("spotify_dm","profit_trackers"),(g,delta)->{for(var t:ALL)t.drawHud(g);});
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc->{SlayerSessions.closeAll(SLAYER);if(dirty)save();SkyData.stop();CraftFlips.stop();});
    }
    interface GainListener { void gain(ItemGainFeed.Gain gain); }
    interface ChatListener { void chat(String line); }

    static void message(Component message){
        try{
            FEED.message(message);
            for(String line:SkyText.clean(message.getString()).split("\n"))
                for(var t:ALL)if(t instanceof ChatListener l)l.chat(line);
        }catch(RuntimeException ignored){}
    }

    private static void tick(Minecraft mc){
        long now=System.currentTimeMillis();
        FEED.tick(mc);
        for(var t:ALL)if(t instanceof Runnable r)r.run();
        SlayerSessions.tick(SLAYER,now);
        if(++ticks%100==0&&mc.getConnection()!=null){
            var tab=new ArrayList<String>();
            for(var info:mc.getConnection().getOnlinePlayers()){var n=info.getTabListDisplayName();if(n!=null)tab.add(n.getString());}
            SlayerTimer.readMagicFind(tab);
        }
        var p=mc.player;
        if(p!=null){
            if(Math.abs(p.getX()-lastX)+Math.abs(p.getY()-lastY)+Math.abs(p.getZ()-lastZ)>0.01||Math.abs(p.getYRot()-lastYaw)>0.5){lastActive=now;}
            lastX=p.getX();lastY=p.getY();lastZ=p.getZ();lastYaw=p.getYRot();
        }
        long step=lastTick==0?0:Math.min(1000,now-lastTick);lastTick=now;
        if(step>0&&now-lastActive<settings.afkSeconds*1000L)for(var t:ALL)if(t.active())t.uptime(t.uptimeBucket(),step);
        if(dirty&&now-savedAt>15_000)save();
    }

    // ---------- persistence ----------
    static void load(){
        try{
            if(!Files.exists(file()))return;
            var saved=GSON.fromJson(Files.readString(file()),Saved.class);if(saved==null)return;
            if(saved.settings!=null)settings=saved.settings;
            for(var t:ALL){
                var s=saved.trackers.get(t.id);if(s==null)continue;
                if(s.hud!=null)t.hud=s.hud;
                if(s.total!=null){t.total.clear();t.total.putAll(s.total);}
            }
        }catch(Exception e){
            try{Files.copy(file(),file().resolveSibling("dm-profit-trackers.broken-"+System.currentTimeMillis()+".json"));}catch(Exception ignored){}
        }
    }
    static void save(){
        dirty=false;savedAt=System.currentTimeMillis();
        try{
            var saved=new Saved();saved.settings=settings;
            for(var t:ALL){var s=new TrackerSave();s.hud=t.hud;s.total=t.total;saved.trackers.put(t.id,s);}
            String json=GSON.toJson(saved);
            var tmp=file().resolveSibling("dm-profit-trackers.json.tmp");
            Files.writeString(tmp,json);Files.move(tmp,file(),StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);
        }catch(Exception e){dirty=true;}
    }

}
