package dev.dm.spotify;

import net.fabricmc.loader.api.FabricLoader;
import java.lang.reflect.Method;
import java.util.*;

/** Optional, version-tolerant access to the installed Slayer APIs. No private mod state is changed. */
final class SlayerReflect {
    private record Key(Class<?> type,String method) {}
    private static final Map<Key,Method> methods=new HashMap<>();
    static Object singleton(String mod,String name){
        if(!FabricLoader.getInstance().isModLoaded(mod))return null;
        try{return Class.forName(name).getField("INSTANCE").get(null);}catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){return null;}
    }
    static Object get(Object value,String method){
        if(value==null)return null;
        try{
            var key=new Key(value.getClass(),method);var m=methods.get(key);
            if(m==null){m=value.getClass().getMethod(method);methods.put(key,m);}
            return m.invoke(value);
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){return null;}
    }
    static boolean bool(Object value,String method){return Boolean.TRUE.equals(get(value,method));}
}
