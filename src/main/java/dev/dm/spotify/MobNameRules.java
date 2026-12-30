package dev.dm.spotify;

import java.util.*;
import java.util.regex.Pattern;

/** Conservative SkyBlock health/name-label classifier; never treats arbitrary holograms as mobs. */
final class MobNameRules {
    private static final Pattern LEVEL=Pattern.compile("^\\[Lv\\s*\\d[\\d,]*]\\s+\\S.*",Pattern.DOTALL);
    private static final List<String> EXTRA_BOSSES=List.of("atoned horror","packmaster soul","quazii","typhoeus","cocoon");
    static boolean outsideDungeons(boolean skyblock,String island){return skyblock&&island!=null&&!island.isBlank()&&!island.equals(CommandIsland.THE_CATACOMBS.id);}
    static boolean hidden(String raw){
        if(raw==null||raw.length()>512)return false;
        String name=SlayerData.clean(raw),lower=name.toLowerCase(Locale.ROOT);
        if(!LEVEL.matcher(name).matches())return false;
        if(lower.contains("slayer boss")||SlayerTargets.minibossName(name))return false;
        for(var kind:SlayerData.Kind.values())if(lower.contains(kind.boss.toLowerCase(Locale.ROOT)))return false;
        for(String boss:EXTRA_BOSSES)if(lower.contains(boss))return false;
        return true;
    }
}
