package dev.dm.spotify;

import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;

/** Input-time cached location lookup. Reuses installed location APIs; never sends /locraw or scans terrain. */
final class CommandIslandContext {
    private static Object api,athen,hypixelData,rawWorld,cachedWorld;
    private static boolean initialized;
    private static long frame=-1;
    private static String cached="",raw="";
    static void clear(){frame=-1;cached="";raw="";rawWorld=null;cachedWorld=null;}
    static void message(String text){
        if(text.length()>2048||!text.startsWith("{\"server\":"))return;
        var mc=Minecraft.getInstance();var server=mc.getCurrentServer();if(server==null||!ChatLogic.hypixel(server.ip))return;
        try{var data=JsonParser.parseString(text).getAsJsonObject();if(!data.has("gametype")||!data.get("gametype").getAsString().equals("SKYBLOCK")||!data.has("mode"))return;
            var island=CommandIsland.find(data.get("mode").getAsString());raw=island==null?"":island.id;rawWorld=mc.level;frame=-1;
        }catch(RuntimeException ignored){}
    }
    private static String id(Object island){
        Object value=SlayerReflect.get(island,"getId");if(value==null&&island instanceof Enum<?> e)value=e.name();
        var found=CommandIsland.find(value==null?"":String.valueOf(value));return found==null?"":found.id;
    }
    static String current(){
        var mc=Minecraft.getInstance();var q=SlayerContext.get();if(mc.player==null||mc.level==null||!q.skyblock())return "";
        if(frame==SlayerContext.frame()&&cachedWorld==mc.level)return cached;frame=SlayerContext.frame();cachedWorld=mc.level;
        if(!initialized){initialized=true;api=SlayerReflect.singleton("skyblock-api","tech.thatgravyboat.skyblockapi.api.location.LocationAPI");athen=SlayerReflect.singleton("athen","foo.starred.athen.api.location.LocationAPI");hypixelData=SlayerReflect.singleton("skyhanni","at.hannibal2.skyhanni.data.HypixelData");}
        if(rawWorld==mc.level&&!raw.isEmpty())return cached=raw;
        String value=id(SlayerReflect.get(api,"getIsland"));if(!value.isEmpty())return cached=value;
        var observable=SlayerReflect.get(athen,"getIsland");var island=SlayerReflect.get(observable,"getValue");
        value=id(island);if(!value.isEmpty())return cached=value;
        value=id(SlayerReflect.get(hypixelData,"getSkyBlockIsland"));return cached=value.isEmpty()?CommandIsland.area(q.lines()):value;
    }
    static String label(){var i=CommandIsland.find(current());return i==null?"Unknown / not on SkyBlock":i.title;}
}
