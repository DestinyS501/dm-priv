package dev.dm.spotify;

import com.google.gson.Gson;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Bundled NEU Slayer goals; live menu values can supersede this table. */
final class SlayerGoals {
    record Goal(String boss,String id,String name,long xp) {}
    private static final List<Goal> goals=load();
    private static List<Goal> load(){
        try(var in=SlayerGoals.class.getResourceAsStream("/assets/spotify_dm/dm_data/slayer-goals.json")){
            if(in!=null)return List.of(new Gson().fromJson(new InputStreamReader(in,StandardCharsets.UTF_8),Goal[].class));
        }catch(Exception ignored){}
        return List.of();
    }
    private static String normalized(String name){
        return SlayerData.clean(name).replace("◆","").replaceAll("^Enchanted Book \\((.*)\\)$","$1").trim().toLowerCase(Locale.ROOT);
    }
    static Goal find(SlayerData.Kind kind,String id,String name){
        for(var g:goals)if(g.boss.equals(kind.boss)&&g.id.equals(id))return g;
        String wanted=normalized(name);
        return goals.stream().filter(g->g.boss.equals(kind.boss)&&normalized(g.name).equals(wanted)).findFirst().orElse(null);
    }
    static void select(SlayerData data,SlayerData.Kind kind,String id,String name,long liveGoal){
        var v=data.stats(kind);var found=find(kind,id,name);
        v.goalKnown=true;
        v.item=found==null?name:found.name;
        v.goal=liveGoal>0?liveGoal:found==null?-1:found.xp;
    }
}
