package dev.dm.spotify;

import net.fabricmc.loader.api.FabricLoader;
import java.lang.reflect.Method;
import java.util.*;

/** Read-only optional bridges. Neither library is required and no settings are changed. */
final class SlayerBridge {
    record Entry(long xp,long meter) {}
    record Target(String id,long goal,long meter) {}
    record Snapshot(String scope,SlayerData.Kind active,Map<SlayerData.Kind,Entry> entries,Map<SlayerData.Kind,Target> targets) {}
    private record Key(Class<?> type,String name) {}
    private final Map<Key,Method> methods=new HashMap<>();
    private Object profile,slayer,storage,shProfile;
    private boolean initialized;
    private Object singleton(String mod,String name){
        if(!FabricLoader.getInstance().isModLoaded(mod))return null;
        try{return Class.forName(name).getField("INSTANCE").get(null);}catch(ReflectiveOperationException|LinkageError|RuntimeException ignored){return null;}
    }
    private Object read(Object object,String name){
        if(object==null)return null;
        try{
            var key=new Key(object.getClass(),name);var m=methods.get(key);
            if(m==null){m=object.getClass().getMethod(name);methods.put(key,m);}
            return m.invoke(object);
        }catch(ReflectiveOperationException|LinkageError|RuntimeException ignored){return null;}
    }
    private static long number(Object value){return value instanceof Number n?n.longValue():-1;}
    Snapshot snapshot(){
        if(!initialized){
            initialized=true;
            profile=singleton("skyblock-api","tech.thatgravyboat.skyblockapi.api.profile.profile.ProfileAPI");
            slayer=singleton("skyblock-api","tech.thatgravyboat.skyblockapi.api.area.slayer.SlayerAPI");
            storage=singleton("skyblock-api","tech.thatgravyboat.skyblockapi.api.data.stored.SlayerStorage");
            shProfile=singleton("skyhanni","at.hannibal2.skyhanni.data.ProfileStorageData");
        }
        Object sh=read(shProfile,"getProfileSpecific");
        boolean loaded=Boolean.TRUE.equals(read(profile,"isLoaded"));
        Object uuid=loaded?read(profile,"getProfileUuid"):null;
        String scope=uuid!=null?"api:"+uuid:sh!=null?"sh:"+System.identityHashCode(sh):"";
        var entries=new EnumMap<SlayerData.Kind,Entry>(SlayerData.Kind.class);
        var targets=new EnumMap<SlayerData.Kind,Target>(SlayerData.Kind.class);
        SlayerData.Kind active=null;
        if(loaded){
            Object type=read(slayer,"getType");
            if(type instanceof Enum<?> e)active=SlayerData.Kind.find(e.name());
            if(read(storage,"getData") instanceof Map<?,?> map)for(var e:map.entrySet()){
                var kind=e.getKey() instanceof Enum<?> en?SlayerData.Kind.find(en.name()):null;
                if(kind!=null)entries.put(kind,new Entry(number(read(e.getValue(),"getXp")),number(read(e.getValue(),"getMeterXp"))));
            }
        }
        if(sh!=null&&read(sh,"getSlayerRngMeter") instanceof Map<?,?> map)for(var e:map.entrySet()){
            var kind=SlayerData.Kind.find(String.valueOf(e.getKey()));
            if(kind==null)continue;
            Object id=read(e.getValue(),"getItemGoal");
            targets.put(kind,new Target(id instanceof String s?s:"",number(read(e.getValue(),"getGoalNeeded")),number(read(e.getValue(),"getCurrentMeter"))));
        }
        return new Snapshot(scope,active,entries,targets);
    }
}
