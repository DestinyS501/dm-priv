package dev.dm.spotify;

import com.google.gson.Gson;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Exact NEU goals, used only if the live selected-item lore has no exact denominator. */
final class RngMeterGoals {
    record Goal(String meter,String id,String name,long goal){}
    private static final List<Goal> values=load();
    private static List<Goal> load(){try(var in=RngMeterGoals.class.getResourceAsStream("/assets/spotify_dm/dm_data/rng-goals.json")){return in==null?List.of():List.of(new Gson().fromJson(new InputStreamReader(in,StandardCharsets.UTF_8),Goal[].class));}catch(Exception e){return List.of();}}
    static long goal(String meter,String id,String name){
        String key=RngMeterReading.normalized(name);
        for(var g:values)if(g.meter.equals(meter)&&(!id.isEmpty()&&g.id.equals(id)||!key.isEmpty()&&RngMeterReading.normalized(g.name).equals(key)))return g.goal;
        return -1;
    }
}
