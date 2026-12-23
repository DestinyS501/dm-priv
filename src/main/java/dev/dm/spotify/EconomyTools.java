package dev.dm.spotify;

import com.google.gson.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;

/** Only the retained Bazaar/price tools. No loot feed, profit HUD, encounter or session recording. */
final class EconomyTools {
    static final class Settings {
        boolean itemValuesEnabled=true;
        boolean valueTooltip=true,valuePanel=true,panelAuto=true;
        double panelX=.02,panelY=.12,panelScale=1;
        boolean flipsHud=true,flipForge=false,flipHideCrowded=false;
        int flipRows=10,enchantCap=7,starCap=3;
        double flipMinWeek=50_000,flipTax=1.25;
        SkyData.Source valueSource=SkyData.Source.INSTANT_SELL;
        void sanitize(){
            panelX=finite(panelX,.02,0,1);panelY=finite(panelY,.12,0,1);panelScale=finite(panelScale,1,.5,2);
            flipMinWeek=finite(flipMinWeek,50_000,0,1_000_000_000);flipTax=finite(flipTax,1.25,0,25);
            flipRows=Math.clamp(flipRows,3,20);enchantCap=Math.clamp(enchantCap,0,20);starCap=Math.clamp(starCap,0,10);
            if(valueSource==null)valueSource=SkyData.Source.INSTANT_SELL;
        }
        private static double finite(double v,double fallback,double min,double max){return Double.isFinite(v)?Math.clamp(v,min,max):fallback;}
    }
    private static final Gson JSON=new GsonBuilder().setPrettyPrinting().create();
    private static Settings settings=new Settings();
    private EconomyTools(){}
    static Settings settings(){return settings;}
    static boolean itemValueEnabled(){return settings.itemValuesEnabled;}
    static boolean tooltipValuesVisible(){return settings.itemValuesEnabled&&settings.valueTooltip;}
    static boolean sideValuePanelVisible(){return settings.itemValuesEnabled&&settings.valuePanel;}
    static void toggleItemValue(){settings.itemValuesEnabled=!settings.itemValuesEnabled;save();}
    static Path file(){return FabricLoader.getInstance().getConfigDir().resolve("dm-item-tools.json");}
    static Settings decode(String input,boolean legacy){
        var parsed=JsonParser.parseString(input);if(!parsed.isJsonObject())return new Settings();
        if(legacy){var root=parsed.getAsJsonObject();parsed=root.has("settings")?root.get("settings"):new JsonObject();}
        var result=JSON.fromJson(parsed,Settings.class);if(result==null)result=new Settings();
        // The old library switch used valueTooltip as the module's enabled state.
        // Respect that saved Off state for both displays when introducing the master switch.
        if(parsed.isJsonObject()&&!parsed.getAsJsonObject().has("itemValuesEnabled"))result.itemValuesEnabled=result.valueTooltip;
        result.sanitize();return result;
    }
    static void initialize(){
        try{
            Path file=file(),old=file.resolveSibling("dm-profit-trackers.json");
            if(Files.exists(file))settings=decode(Files.readString(file),false);
            else if(Files.exists(old))settings=decode(Files.readString(old),true);
        }catch(Exception ignored){}
        SkyData.start();ItemValueTooltip.initialize();ItemValueScreens.initialize();
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc->{CraftFlips.stop();SkyData.stop();});
    }
    static void save(){
        settings.sanitize();
        try{
            var path=file();Files.createDirectories(path.getParent());var tmp=path.resolveSibling(path.getFileName()+".tmp");
            Files.writeString(tmp,JSON.toJson(settings));Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);
        }catch(Exception ignored){}
    }
}
