package dev.dm.spotify;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enderman;
import java.util.*;

/** Shared personal-boss identity for katana and laser colour. No phase-skip schedule or overlay. */
public final class VoidgloomBoss {
    static final VoidgloomClock clock=new VoidgloomClock();
    private static final SlayerTargets ownedTargets=new SlayerTargets();
    private static final Map<Integer,Integer> pending=new LinkedHashMap<>();
    private static Object world;
    private static Enderman boss;
    private static boolean seeded,collecting,ended;
    private static int ticks;
    private static boolean tracking(){return KatanaAbility.enabled()||EmanLasers.enabled()||VoidgloomLaserTimer.enabled();}
    private static boolean context(){var q=SlayerContext.get();return q.skyblock()&&q.quest()&&q.kind()==SlayerData.Kind.ENDERMAN&&(q.tier()==4||KatanaAbility.enabled());}
    private static boolean fighting(){return context()&&SlayerContext.get().lines().stream().anyMatch(s->s.contains("Slay the boss!"));}
    private static String name(Entity e){return e.hasCustomName()?SlayerData.clean(e.getCustomName().getString()):"";}
    private static boolean own(String s){return s.equals(Minecraft.getInstance().getUser().getName()+"'s SLAYER BOSS");}
    private static boolean live(Entity e){var mc=Minecraft.getInstance();return e!=null&&mc.level!=null&&e.level()==mc.level&&mc.level.getEntity(e.getId())==e&&!e.isRemoved()&&e.isAlive();}
    static int ownedBossId(){sync();var mc=Minecraft.getInstance();return tracking()&&!ended&&fighting()&&mc.player!=null&&mc.player.isAlive()&&live(boss)&&boss.distanceToSqr(mc.player)<=64*64?boss.getId():-1;}
    private static void clearFight(){boss=null;pending.clear();seeded=false;VoidgloomLaserTimer.clear();}
    private static void sync(){var level=Minecraft.getInstance().level;if(world!=level){world=level;clearFight();clock.clear();ended=collecting=false;}}
    public static void time(long tick){
        var mc=Minecraft.getInstance();if(!tracking()||!mc.isSameThread()||mc.level==null)return;
        sync();var server=mc.getCurrentServer();if(server!=null&&ChatLogic.hypixel(server.ip)&&clock.sample(tick,System.nanoTime())){clearFight();ended=false;}
    }
    public static void metadata(int id){
        var mc=Minecraft.getInstance();if(!tracking()||!mc.isSameThread()||mc.level==null||mc.player==null)return;
        sync();if(ended||live(boss)||!fighting())return;
        if(!(mc.level.getEntity(id) instanceof ArmorStand label)||!label.hasCustomName()||label.distanceToSqr(mc.player)>64*64)return;
        String n=name(label);if(!own(n)&&!n.contains("Voidgloom Seraph"))return;
        if(pending.size()>=32&&!pending.containsKey(id)){if(!own(n))return;pending.remove(pending.keySet().iterator().next());}
        pending.put(id,ticks+100);
    }
    private static void discover(){
        var mc=Minecraft.getInstance();
        for(var it=pending.entrySet().iterator();it.hasNext();){
            var next=it.next();var e=mc.level.getEntity(next.getKey());
            if(next.getValue()<ticks||!live(e)){it.remove();continue;}
            if(!own(name(e)))continue;
            for(var label:mc.level.getEntities(e,e.getBoundingBox().inflate(.4,3,.4),v->v instanceof ArmorStand&&v.hasCustomName())){
                if(!name(label).contains("Voidgloom Seraph"))continue;
                var bodies=mc.level.getEntities(label,label.getBoundingBox().inflate(.4,3,.4),v->v instanceof Enderman&&v.isAlive()&&!v.isRemoved());
                var found=bodies.stream().filter(v->Math.abs(v.getX()-e.getX())<=.65&&Math.abs(v.getZ()-e.getZ())<=.65)
                    .min(Comparator.comparingDouble(label::distanceToSqr)).orElse(null);
                if(found!=null){boss=(Enderman)found;pending.clear();return;}
            }
        }
    }
    public static void message(String text,boolean overlay){
        var mc=Minecraft.getInstance();if(overlay||!tracking()||!mc.isSameThread()||mc.player==null||!context())return;
        sync();String plain=SlayerData.clean(text);
        if(plain.equals("SLAYER QUEST STARTED!")){clearFight();ended=false;}
        else if(plain.equals("NICE! SLAYER BOSS SLAIN!")||plain.equals("SLAYER QUEST FAILED!")||plain.equals("Your Slayer Quest has been cancelled!")||plain.startsWith("YOU COCOONED YOUR SLAYER BOSS")){clearFight();ended=true;}
    }
    private static void tick(){
        sync();var mc=Minecraft.getInstance();if(!tracking()||mc.level==null||mc.player==null)return;
        if(!fighting()){if(collecting){clearFight();collecting=false;}ended=false;return;}
        collecting=true;if(ended)return;
        if(!mc.player.isAlive()){clearFight();ended=true;return;}
        ticks++;
        if(!seeded){seeded=true;for(var e:mc.level.getEntities(mc.player,mc.player.getBoundingBox().inflate(64),e->e instanceof ArmorStand&&e.hasCustomName()))metadata(e.getId());}
        if(!live(boss)){if(boss!=null){clearFight();ended=true;return;}if(ticks%5==0){
            discover();
            if(!live(boss)&&ownedTargets.ownedBoss() instanceof Enderman found&&found.distanceToSqr(mc.player)<=64*64){boss=found;pending.clear();}
        }}
        if(live(boss)&&boss.distanceToSqr(mc.player)>64*64){clearFight();ended=true;}
        if(VoidgloomLaserTimer.enabled()){
            if(!live(boss)||SlayerContext.get().tier()!=4||!clock.ready()){VoidgloomLaserTimer.clear();return;}
            var mount=boss.getVehicle();
            VoidgloomLaserTimer.observe(boss.getId(),live(mount)?mount.getId():-1,live(mount)?mount.tickCount:0,clock.at(System.nanoTime()));
        }
    }
    static void initialize(){
        ClientTickEvents.END_CLIENT_TICK.register(mc->tick());
        ClientEntityEvents.ENTITY_LOAD.register((e,l)->{if(e instanceof ArmorStand)metadata(e.getId());});
        ClientPlayConnectionEvents.DISCONNECT.register((h,mc)->{world=null;clearFight();clock.clear();ended=collecting=false;});
    }
}
