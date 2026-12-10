package dev.dm.spotify;
import java.util.*;

/** Alerts on a measured crossing, never merely loading an already-full cached meter. */
final class SlayerGoalNotice {
    private record Reading(String item,long goal,long value) {}
    private final Map<SlayerData.Kind,Reading> readings=new EnumMap<>(SlayerData.Kind.class);
    void clear(){readings.clear();}
    boolean update(SlayerData.Kind kind,String item,long goal,long value){
        if(kind==null||item==null||item.isEmpty()||goal<=0||value<0){if(kind!=null)readings.remove(kind);return false;}
        var previous=readings.put(kind,new Reading(item,goal,value));
        return previous!=null&&previous.item.equals(item)&&previous.goal==goal&&previous.value<goal&&value>=goal;
    }
}
