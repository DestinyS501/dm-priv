package dev.dm.spotify;

import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;
import java.util.*;

/**
 * Read-only import of SkyHanni's tracker history (config/skyhanni/config.json). SkyHanni's files
 * are never written. Importing replaces DM's all-time totals for the four trackers, so it can be
 * repeated safely; the current session is kept.
 */
final class SkyHanniImport {
    record Profile(String player,String name,JsonObject data) {
        String summary(){
            var r=read(this);var out=new ArrayList<String>();
            long kills=0;for(var d:r.get("slayer").values())kills+=d.counter("kills");
            out.add(SkyText.grouped(kills)+" slayer bosses");
            out.add(SkyText.grouped(r.get("fishing").getOrDefault("",new ProfitTracker.Data()).counter("catches"))+" catches");
            long corpses=0;for(var d:r.get("corpse").values())for(var e:d.counters.entrySet())if(e.getKey().startsWith("looted:"))corpses+=e.getValue();
            out.add(SkyText.grouped(corpses)+" corpses");
            out.add(SkyText.grouped(r.get("excavator").getOrDefault("",new ProfitTracker.Data()).counter("excavations"))+" excavations");
            return String.join(" · ",out);
        }
    }
    private SkyHanniImport(){}
    static Path file(){return FabricLoader.getInstance().getConfigDir().resolve("skyhanni").resolve("config.json");}

    static List<Profile> scan(){return scan(file());}
    static List<Profile> scan(Path path){
        var out=new ArrayList<Profile>();
        try{
            if(!Files.exists(path))return out;
            var root=JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            var players=obj(obj(root,"storage"),"players");
            for(var p:players.entrySet()){
                var profiles=obj(p.getValue().getAsJsonObject(),"profiles");
                for(var pr:profiles.entrySet())if(pr.getValue().isJsonObject())out.add(new Profile(p.getKey(),pr.getKey(),pr.getValue().getAsJsonObject()));
            }
        }catch(Exception ignored){}
        return out;
    }

    /** tracker id → bucket → data, in DM's shape. */
    static Map<String,Map<String,ProfitTracker.Data>> read(Profile profile){
        var out=new LinkedHashMap<String,Map<String,ProfitTracker.Data>>();
        var p=profile.data();
        var slayer=new LinkedHashMap<String,ProfitTracker.Data>();
        for(var e:obj(p,"slayerProfitData").entrySet()){
            if(e.getKey().isBlank()||!e.getValue().isJsonObject())continue;
            var o=e.getValue().getAsJsonObject();var d=tracker(o);
            put(d,"kills",num(o,"slayerCompletedCount"));put(d,"spawnCost",Math.abs(num(o,"slayerSpawnCost")));
            slayer.put(e.getKey(),d);
        }
        out.put("slayer",slayer);
        var fo=obj(obj(p,"fishing"),"fishingProfitTracker");var fishing=tracker(fo);put(fishing,"catches",num(fo,"totalCatchAmount"));
        out.put("fishing",new LinkedHashMap<>(Map.of("",fishing)));
        var co=obj(obj(obj(p,"mining"),"mineshaft"),"corpseProfitTracker");var corpse=new LinkedHashMap<String,ProfitTracker.Data>();
        for(var e:obj(co,"bucketedItems").entrySet())if(e.getValue().isJsonObject())items(corpse.computeIfAbsent(e.getKey(),k->new ProfitTracker.Data()),e.getValue().getAsJsonObject());
        for(var e:obj(co,"corpsesLooted").entrySet())put(corpse.computeIfAbsent(e.getKey(),k->new ProfitTracker.Data()),"looted:"+e.getKey(),e.getValue().getAsLong());
        for(var e:obj(co,"keysSaved").entrySet())put(corpse.computeIfAbsent(e.getKey(),k->new ProfitTracker.Data()),"saved:"+e.getKey(),e.getValue().getAsLong());
        if(obj(co,"items").size()>0)items(corpse.computeIfAbsent("",k->new ProfitTracker.Data()),obj(co,"items"));
        var cu=corpse.computeIfAbsent("",k->new ProfitTracker.Data());cu.uptimeMs=uptime(co);
        out.put("corpse",corpse);
        var xo=obj(obj(p,"mining"),"fossilExcavatorProfitTracker");var ex=tracker(xo);
        put(ex,"excavations",num(xo,"timesExcavated"));put(ex,"glacitePowder",num(xo,"glacitePowderGained"));put(ex,"fossilDust",num(xo,"fossilDustGained"));
        out.put("excavator",new LinkedHashMap<>(Map.of("",ex)));
        return out;
    }
    static void apply(Profile profile){
        var data=read(profile);
        for(var t:ProfitTrackers.ALL){
            var m=data.get(t.id);if(m==null)continue;
            t.total.clear();t.total.putAll(m);t.changed();
        }
        ProfitTrackers.save();
    }

    private static ProfitTracker.Data tracker(JsonObject o){var d=new ProfitTracker.Data();items(d,obj(o,"items"));d.uptimeMs=uptime(o);return d;}
    private static void items(ProfitTracker.Data d,JsonObject items){
        for(var e:items.entrySet()){
            if(!e.getValue().isJsonObject())continue;var o=e.getValue().getAsJsonObject();
            var entry=new ProfitTracker.Entry();entry.timesGained=num(o,"timesGained");entry.totalAmount=num(o,"totalAmount");
            entry.hidden=o.has("hidden")&&o.get("hidden").isJsonPrimitive()&&o.get("hidden").getAsBoolean();
            if(entry.totalAmount>0)d.items.put(e.getKey(),entry);
        }
    }
    /** sessionUptime is [[{type,session}, "ms"], ...]; the "normal" entry is the all-time total. */
    private static long uptime(JsonObject o){
        try{for(var el:o.getAsJsonArray("sessionUptime")){var pair=el.getAsJsonArray();
            if(pair.get(0).getAsJsonObject().get("type").getAsString().equals("normal"))return Long.parseLong(pair.get(1).getAsString());}}catch(RuntimeException ignored){}
        return 0;
    }
    private static void put(ProfitTracker.Data d,String k,long v){if(v!=0)d.counters.put(k,v);}
    private static JsonObject obj(JsonObject o,String k){return o!=null&&o.has(k)&&o.get(k).isJsonObject()?o.getAsJsonObject(k):new JsonObject();}
    private static long num(JsonObject o,String k){try{return o.has(k)?o.get(k).getAsLong():0;}catch(RuntimeException e){return 0;}}
}
