package dev.dm.spotify;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import java.lang.reflect.Method;
import java.util.*;
import java.util.regex.Pattern;

final class SlayerTargets {
    enum Kind { BOSS, MINI, DEMON }
    record Target(Entity entity,Kind kind,boolean owned,String name,int phase,List<Component> lines) {}
    /** names/attachedNames are the API's EntityDuck companion and its getAttachedNames method, resolved once (null if absent). */
    private record Source(Object api,Object names,Method attachedNames) {}
    private static final Pattern TIMER=Pattern.compile(".*\\b\\d{1,2}:\\d{2}\\b.*");
    static boolean timerLabel(String text){return TIMER.matcher(text).matches();}
    private List<Source> sources;
    private static Object cachedWorld;
    private static long cachedFrame=-1;
    private static List<Target> cached=List.of();
    static void clearCache(){cachedWorld=null;cachedFrame=-1;cached=List.of();}
    private void initialize(){
        if(sources!=null)return;
        sources=new ArrayList<>();
        for(String mod:List.of("athen","ionic")){
            String base="foo.starred."+mod;
            Object api=SlayerReflect.singleton(mod,base+(mod.equals("athen")?".api.slayers.SlayerAPI":".api.slayer.SlayerAPI"));
            if(api==null)continue;
            Object names=null;Method attached=null;
            try{
                var companion=Class.forName(base+".ducks.entity.generic.EntityDuck$Companion");
                names=Class.forName(base+".ducks.entity.generic.EntityDuck").getField("Companion").get(null);
                attached=companion.getMethod("getAttachedNames",Entity.class);
            }catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){names=null;attached=null;}
            sources.add(new Source(api,names,attached));
        }
    }
    /** Only the APIs' explicitly owned target. No fallback scan or inference from proximity. */
    Entity ownedBoss(){
        initialize();
        for(var source:sources){var info=SlayerReflect.get(source.api,"getSlayer");
            if(SlayerReflect.bool(info,"getOwned")&&SlayerReflect.get(info,"getEntity") instanceof Entity e&&live(e))return e;
        }
        return null;
    }
    List<Target> read(){
        var mc=Minecraft.getInstance();if(mc.level==null)return List.of();
        if(cachedWorld==mc.level&&cachedFrame==SlayerContext.frame())return cached;
        cachedWorld=mc.level;cachedFrame=SlayerContext.frame();
        initialize();var targets=new LinkedHashMap<Integer,Target>();boolean hasApi=false;
        for(var source:sources){
            Object own=SlayerReflect.get(source.api,"getSlayer");
            add(targets,source,own);
            Object map=SlayerReflect.get(source.api,"getBosses");
            if(map instanceof Map<?,?> entries){hasApi=true;try{for(Object value:new ArrayList<>(entries.values()))add(targets,source,value);}catch(RuntimeException ignored){}}
        }
        if(!hasApi)fallback(targets,true);
        return cached=List.copyOf(targets.values());
    }
    private static boolean live(Entity entity){var mc=Minecraft.getInstance();return entity!=null&&mc.level!=null&&entity.level()==mc.level&&mc.level.getEntity(entity.getId())==entity&&entity.isAlive()&&!entity.isRemoved();}
    private static void add(Map<Integer,Target> targets,Source source,Object info){
        if(info==null||!(SlayerReflect.get(info,"getEntity") instanceof Entity entity)||!live(entity)||targets.containsKey(entity.getId()))return;
        Object type=SlayerReflect.get(info,"getType");if(type==null)return;
        String category=type.getClass().getSimpleName();Kind kind=category.contains("Mini")?Kind.MINI:category.contains("Demon")?Kind.DEMON:Kind.BOSS;
        String name=String.valueOf(SlayerReflect.get(type,"getDisplay"));
        if(name.equals("null"))name=entity.getName().getString();
        Object phase=SlayerReflect.get(info,"getPhase");
        var lines=new ArrayList<Component>();
        if(source.attachedNames!=null)try{
            Object attached=source.attachedNames.invoke(source.names,entity);
            if(attached instanceof List<?> list)for(Object component:list)if(component instanceof Component c&&!SlayerData.clean(c.getString()).endsWith("'s SLAYER BOSS"))lines.add(c);
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){}
        if(lines.isEmpty())lines.addAll(nearbyLines(entity));
        targets.put(entity.getId(),new Target(entity,kind,SlayerReflect.bool(info,"getOwned"),SlayerData.clean(name),phase instanceof Number n?n.intValue():0,List.copyOf(lines)));
    }
    private static List<Component> nearbyLines(Entity entity){
        var lines=new ArrayList<Component>();
        for(var label:entity.level().getEntities(entity,entity.getBoundingBox().inflate(0.6,3,0.6),e->e instanceof ArmorStand&&e.hasCustomName())){
            var c=label.getCustomName();String text=SlayerData.clean(c.getString());
            if(text.endsWith("'s SLAYER BOSS"))continue;
            if(timerLabel(text)||text.contains("❤")||text.contains("♥")||text.contains("Hits"))lines.add(c);
        }
        return List.copyOf(lines);
    }
    private static final Set<String> MINIS=Set.of("Revenant Sycophant","Revenant Champion","Deformed Revenant","Atoned Champion","Atoned Revenant","Tarantula Vermin","Tarantula Beast","Mutant Tarantula","Primordial Jockey","Primordial Viscount","Pack Enforcer","Sven Follower","Sven Alpha","Primal Soul","Voidling Devotee","Voidling Radical","Voidcrazed Maniac","Flare Demon","Kindleheart Demon","Burningsoul Demon");
    static boolean minibossName(String name){String plain=SlayerData.clean(name);return MINIS.stream().anyMatch(plain::contains);}
    private static void fallback(Map<Integer,Target> targets,boolean allowBoss){
        var mc=Minecraft.getInstance();String username=mc.getUser().getName();
        for(Entity label:mc.level.entitiesForRendering()){
            if(!(label instanceof ArmorStand)||!label.hasCustomName())continue;
            String name=SlayerData.clean(label.getCustomName().getString());
            boolean boss=allowBoss&&name.endsWith("'s SLAYER BOSS"),mini=minibossName(name);
            if(!boss&&!mini)continue;
            boolean owned=name.equals(username+"'s SLAYER BOSS");
            Entity closest=null;double best=Double.MAX_VALUE;
            for(Entity entity:mc.level.getEntities(label,label.getBoundingBox().inflate(1.4,4,1.4),e->e instanceof Mob&&e.isAlive()&&!e.isRemoved())){
                double dy=label.getY()-entity.getY();if(dy<0||dy>4)continue;
                double dx=entity.getX()-label.getX(),dz=entity.getZ()-label.getZ(),score=dx*dx+dz*dz+0.1*dy*dy;
                if(score<best){best=score;closest=entity;}
            }
            if(closest!=null&&!targets.containsKey(closest.getId()))targets.put(closest.getId(),new Target(closest,mini?Kind.MINI:Kind.BOSS,owned,mini?name:"Slayer Boss",0,mini?List.of(label.getCustomName()):nearbyLines(closest)));
        }
    }
}
