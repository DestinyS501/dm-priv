package dev.dm.spotify;

import net.fabricmc.loader.api.FabricLoader;
import java.lang.reflect.Array;
import java.util.*;

/** Optional RFU adapter. Reads public metadata, tags queue identities, never edits RFU settings. */
public final class RfuRareBridge {
    private record Scope(boolean rare,boolean preview,RareCatchPulse.Liquid liquid){}
    private record Tag(Scope context,long since,Object world){}
    private static final ThreadLocal<Scope> scope=new ThreadLocal<>(),pending=new ThreadLocal<>();
    private static final ThreadLocal<Boolean> preview=ThreadLocal.withInitial(()->false);
    private static final Map<Object,Tag> queued=new IdentityHashMap<>();
    static boolean installed(){return FabricLoader.getInstance().isModLoaded("rfu");}
    /** Capture the raw placeholders before formatting, including templates with no creature name. */
    public static void capture(Object owner,Object placeholders){
        pending.remove();boolean forced=preview.get();if(!RareSeaPulse.enabled()&&!forced)return;
        Object config=SlayerReflect.singleton("rfu","cloud.glitchdev.rfu.config.categories.SeaCreatureConfig");
        if(owner!=SlayerReflect.get(config,"getRareSc"))return;
        String name="";
        if(placeholders instanceof Object[] pairs)for(Object pair:pairs){
            if("name".equals(SlayerReflect.get(pair,"getFirst"))){Object value=SlayerReflect.get(pair,"getSecond");if(value instanceof String s)name=s;break;}
        }
        pending.set(new Scope(true,forced,liquid(name)));
    }
    static RareCatchPulse.Liquid liquid(String name){
        try{
            Object companion=Class.forName("cloud.glitchdev.rfu.constants.fishing.SeaCreatures").getField("Companion").get(null);
            Object entries=SlayerReflect.get(companion,"getEntries");
            if(entries instanceof Collection<?> creatures)for(Object creature:creatures){
                if(name.equals(SlayerReflect.get(creature,"getScDisplayName"))){return "LAVA".equals(String.valueOf(SlayerReflect.get(creature,"getLiquidType")))?RareCatchPulse.Liquid.LAVA:RareCatchPulse.Liquid.WATER;}
            }
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){}
        return RareCatchPulse.Liquid.WATER;
    }
    public static Object enter(){Scope old=scope.get();scope.set(pending.get());pending.remove();return old;}
    public static void leave(Object previous){if(previous==null)scope.remove();else scope.set((Scope)previous);}
    public static synchronized void created(Object title){
        Scope context=scope.get();if(context==null||!context.rare)return;
        long now=System.nanoTime();queued.entrySet().removeIf(e->now-e.getValue().since>120_000_000_000L);
        if(queued.size()>=64)queued.clear();queued.put(title,new Tag(context,now,net.minecraft.client.Minecraft.getInstance().level));
    }
    /** This callback runs on Minecraft's thread when RFU actually displays the queued title. */
    public static synchronized void displaying(Object title){
        Tag tag=queued.remove(title);if(tag==null||System.nanoTime()-tag.since>120_000_000_000L||tag.world!=net.minecraft.client.Minecraft.getInstance().level)return;
        RareSeaPulse.trigger(tag.context.liquid,tag.context.preview);
    }
    static synchronized void clear(){queued.clear();scope.remove();pending.remove();preview.remove();}
    /** Only a local preview of RFU's title; its sound/party announcement path is never invoked. */
    static boolean preview(String name,String color){
        if(!installed())return false;
        try{
            Object settings=SlayerReflect.get(SlayerReflect.singleton("rfu","cloud.glitchdev.rfu.config.categories.SeaCreatureConfig"),"getRareSc");if(settings==null)return false;
            var pair=Class.forName("kotlin.Pair");var constructor=pair.getConstructor(Object.class,Object.class);
            String[][] values={{"name",name},{"color",color},{"style",color},{"plural",name+"s"},{"article","a"},{"article_upper","A"},{"mob",name},{"mobs",name}};
            Object args=Array.newInstance(pair,values.length);for(int n=0;n<values.length;n++)Array.set(args,n,constructor.newInstance(values[n][0],values[n][1]));
            Class<?> base=Class.forName("cloud.glitchdev.rfu.config.TitleSettings"),condition=Class.forName("kotlin.jvm.functions.Function0");
            var method=base.getMethod("show$default",base,args.getClass(),condition,int.class,Object.class);
            preview.set(true);try{method.invoke(null,settings,args,null,2,null);}finally{preview.remove();}
            return true;
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){return false;}
    }
}
