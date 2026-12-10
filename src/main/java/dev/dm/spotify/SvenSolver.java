/* SPDX-License-Identifier: LGPL-3.0-only
 * Sven solver adapted from Siroz555/CaribouStonks (see META-INF/licenses/CaribouStonks.txt).
 * DM integration, ownership checks and bounded discovery, 2026.
 */
package dev.dm.spotify;

import com.google.gson.Gson;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import java.nio.file.*;
import java.util.*;

/** Visual guidance for your own T5 Sven. Discovery uses named-entity events and local spatial queries. */
public final class SvenSolver {
    static final class Settings { boolean enabled=false,outline=true,tracer=true;int color=0xFF656F;double width=3; }
    private static final Path FILE=FabricLoader.getInstance().getConfigDir().resolve("dm-sven.json");
    private static final Gson JSON=new Gson();
    private static Settings settings=new Settings();
    private static final SvenEvidence scores=new SvenEvidence();
    private static final Map<SvenEvidence.Chief,Entity> chiefs=new EnumMap<>(SvenEvidence.Chief.class);
    private static final Map<Integer,Integer> pending=new LinkedHashMap<>();
    private static final SlayerWorldDraw draw=new SlayerWorldDraw();
    private static Object world;
    private static Entity boss,target;
    private static ArmorStand bossTag;
    private static boolean collecting,active,seeded,ended;
    private static int ticks;

    static void initialize(){
        try{if(Files.exists(FILE)){var s=JSON.fromJson(Files.readString(FILE),Settings.class);if(s!=null)settings=s;}}catch(Exception ignored){}
        settings.color&=0xFFFFFF;settings.width=Double.isFinite(settings.width)?Math.clamp(settings.width,.5,6):3;
        draw.initialize(SvenSolver::render);
        ClientTickEvents.END_CLIENT_TICK.register(mc->tick());
        ClientEntityEvents.ENTITY_LOAD.register((e,level)->{if(e instanceof ArmorStand)metadata(e.getId());});
        ClientEntityEvents.ENTITY_UNLOAD.register((e,level)->{pending.remove(e.getId());chiefs.values().removeIf(v->v==e);if(e==boss)clearFight();if(e==target)target=null;});
    }
    static boolean enabled(){return settings.enabled;}
    static void toggle(){settings.enabled=!settings.enabled;reset();save();}
    private static void save(){try{Files.createDirectories(FILE.getParent());var tmp=FILE.resolveSibling("dm-sven.json.tmp");Files.writeString(tmp,JSON.toJson(settings));Files.move(tmp,FILE,StandardCopyOption.REPLACE_EXISTING);}catch(Exception e){DmChat.send("Could not save Sven settings.");}}
    private static void clearFight(){boss=null;bossTag=null;target=null;chiefs.clear();scores.clear();}
    private static void reset(){clearFight();pending.clear();collecting=false;active=false;seeded=false;ended=false;}
    private static boolean live(Entity e){var mc=Minecraft.getInstance();return e!=null&&mc.level!=null&&e.level()==mc.level&&mc.level.getEntity(e.getId())==e&&!e.isRemoved()&&e.isAlive();}
    private static String name(Entity e){return e.hasCustomName()?SlayerData.clean(e.getCustomName().getString()):"";}
    /** Metadata packets arrive after names are applied; no complete-world entity scan is used. */
    public static void metadata(int id){
        var mc=Minecraft.getInstance();if(!settings.enabled||!mc.isSameThread()||mc.level==null||!SvenRules.quest(SlayerContext.get()))return;
        var e=mc.level.getEntity(id);if(!(e instanceof ArmorStand)||!e.hasCustomName())return;
        String n=name(e);
        if(SvenEvidence.Chief.parse(n)==null&&!SvenRules.ownBossLabel(n,mc.getUser().getName()))return;
        if(pending.size()<32)pending.put(id,ticks+200);
    }
    static void chat(String text){
        if(!settings.enabled)return;
        String s=SlayerData.clean(text);
        if(s.equals("SLAYER QUEST STARTED!")){ended=false;clearFight();pending.clear();seeded=false;}
        else if(s.equals("NICE! SLAYER BOSS SLAIN!")||s.startsWith("YOU COCOONED YOUR SLAYER BOSS")||s.equals("SLAYER QUEST FAILED!")||s.equals("Your Slayer Quest has been cancelled!")||s.equals("SLAYER QUEST COMPLETE!")){ended=true;clearFight();pending.clear();}
    }
    private static void tick(){
        var mc=Minecraft.getInstance();if(world!=mc.level){world=mc.level;reset();}
        if(!settings.enabled||mc.player==null||mc.level==null)return;
        var q=SlayerContext.get();
        if(!SvenRules.quest(q)){if(collecting||ended)reset();return;}
        collecting=true;
        boolean fighting=q.lines().stream().anyMatch(s->s.contains("Slay the boss!"));
        if(!fighting){if(active){clearFight();pending.clear();seeded=false;}active=false;ended=false;return;}
        active=true;if(ended)return;
        // One local seed on enable/join/fight start, to cover entities loaded before the toggle.
        if(!seeded){seeded=true;for(var e:mc.level.getEntities(mc.player,mc.player.getBoundingBox().inflate(64),e->e instanceof ArmorStand&&e.hasCustomName()))metadata(e.getId());}
        if(++ticks%5==0)discover();
        if(!live(boss)){target=null;if(boss!=null)clearFight();return;}
        chiefs.values().removeIf(e->!live(e));
        var samples=new ArrayList<SvenEvidence.Sample>(4);
        for(var e:chiefs.values())samples.add(new SvenEvidence.Sample(e.getId(),e.getX(),e.getY(),e.getZ(),e instanceof LivingEntity l&&l.getHealth()<=1));
        Vec3 anchor=live(bossTag)?bossTag.position():boss.position();
        scores.tick(boss.isInvisible(),samples,anchor.x,anchor.z);
        target=boss.isInvisible()?(scores.target()==null?null:mc.level.getEntity(scores.target())):boss;
    }
    private static void discover(){
        var mc=Minecraft.getInstance();String user=mc.getUser().getName();
        // Retry unresolved labels when the body/owner arrives later, at most 32 labels, 4 times/s.
        for(var it=pending.entrySet().iterator();it.hasNext();){
            var entry=it.next();if(entry.getValue()<ticks){it.remove();continue;}
            var e=mc.level.getEntity(entry.getKey());if(!(e instanceof ArmorStand label)||!live(e)){it.remove();continue;}
            String n=name(label);var kind=SvenEvidence.Chief.parse(n);
            if(kind==null){
                if(!SvenRules.ownBossLabel(n,user)){it.remove();continue;}
                if(live(boss)){it.remove();continue;}
                for(var tag:mc.level.getEntities(label,label.getBoundingBox().inflate(.1,1.5,.1),v->v instanceof ArmorStand&&v.hasCustomName())){
                    String text=name(tag);if(!text.contains("Sven Packmaster")&&!text.contains("Packmaster Soul"))continue;
                    var found=mc.level.getEntities(tag,tag.getBoundingBox().inflate(0,1.5,0),v->v instanceof Wolf&&v.isAlive()&&!v.isRemoved());
                    Entity nearest=found.stream().min(Comparator.comparingDouble(tag::distanceToSqr)).orElse(null);
                    if(nearest!=null){boss=nearest;bossTag=(ArmorStand)tag;scores.clear();break;}
                }
                if(boss!=null)it.remove();
            }else{
                if(chiefs.containsKey(kind)){it.remove();continue;}
                if(boss==null)continue;
                boolean owned=mc.level.getEntities(label,label.getBoundingBox().inflate(.1,1.5,.1),v->v instanceof ArmorStand&&v.hasCustomName()).stream().anyMatch(v->SvenRules.ownerName(name(v),user));
                if(!owned)continue;
                var bodies=mc.level.getEntities(label,label.getBoundingBox().inflate(0,1.5,0),v->v instanceof Mob&&v!=boss&&v.isAlive()&&!v.isRemoved()&&!chiefs.containsValue(v));
                Entity nearest=bodies.stream().min(Comparator.comparingDouble(label::distanceToSqr)).orElse(null);
                if(nearest!=null){chiefs.put(kind,nearest);it.remove();}
            }
        }
    }
    public static void particle(ClientboundLevelParticlesPacket p){
        var mc=Minecraft.getInstance();if(!settings.enabled||!active||ended||!mc.isSameThread()||world!=mc.level||!live(boss)||!boss.isInvisible()||p.particle().getType()!=ParticleTypes.SOUL)return;
        scores.soul(p.count(),p.x(),p.y(),p.z());
    }
    /** Read-only render hooks: never change entity flags or send packets. */
    public static boolean highlighted(Entity e){return settings.enabled&&settings.outline&&active&&!ended&&e==target&&live(e)&&!Minecraft.getInstance().gui.hud.isHidden();}
    public static int color(){return settings.color;}
    static Entity target(){return target;}
    private static void render(){
        var mc=Minecraft.getInstance();if(!settings.enabled||!settings.tracer||!active||ended||!live(target)||mc.gui.hud.isHidden())return;
        float partial=mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        var bounds=SlayerRenderBounds.interpolate(target.getBoundingBox(),new Vec3(target.xo,target.yo,target.zo),target.position(),partial);
        draw.draw(bounds,0xFF000000|settings.color,0,(float)settings.width,false,false,false,true);
    }
    static void open(){
        FormPage.open("T5 Sven solver","Find the possessed Alpha Chief during your own Sven Tier V fight.",DmHome.Category.SLAYER,SvenSolver::enabled,SvenSolver::toggle,(p,w,i)->{
            w.header("Visual guidance");
            w.toggle("Target outline","Minecraft's glowing model outline, coloured for the selected target.",()->settings.outline,()->{settings.outline=!settings.outline;save();});
            w.toggle("Target tracer","Line from your crosshair to the centre of the target.",()->settings.tracer,()->{settings.tracer=!settings.tracer;save();});
            w.link("Target colour",null,()->DmUi.hex(settings.color),()->ColorPage.open(p,"Sven target colour",settings.color,"TARGET",v->{settings.color=v;save();}));
            w.slider("Tracer width",.5,6,.1,()->settings.width,v->{settings.width=v;save();},v->String.format(Locale.ROOT,"%.1f",v));
            i.header("How it works");
            i.wrapped("Visible Sven: highlight Sven. During possession: follow his floating name tag and SOUL cues to the Alpha Chief. Stunned chiefs are ignored.",i.width,DmUi.TEXT);
            i.gap(8);i.wrapped("Works with visual particles turned down. Your own T5 quest only. No clicks, movement or attacks are automated.",i.width,DmUi.MUTED);
            i.gap(8);i.wrapped("Adapted from CaribouStonks by Siroz555. Source and LGPL notices are included in the jar.",i.width,DmUi.FAINT);
        });
    }
}
