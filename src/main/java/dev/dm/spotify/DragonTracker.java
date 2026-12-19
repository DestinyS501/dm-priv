package dev.dm.spotify;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.phys.Vec3;
import java.util.*;

public final class DragonTracker {
    enum Colour {
        RED(27,59,ChatFormatting.RED), ORANGE(85,56,ChatFormatting.GOLD),
        GREEN(27,94,ChatFormatting.GREEN), BLUE(84,94,ChatFormatting.AQUA), PURPLE(56,125,ChatFormatting.DARK_PURPLE);
        final double x,z; final ChatFormatting format;
        Colour(double x,double z,ChatFormatting format) { this.x=x; this.z=z; this.format=format; }
        String label() { return name().charAt(0) + name().substring(1).toLowerCase(Locale.ROOT); }
    }
    private record Tracked(Colour colour, DragonSplits splits) {}
    private static final Map<Integer,Tracked> dragons = new HashMap<>();
    private static Object level;
    private static boolean m7;
    private static int tick;
    private static Integer locked;
    private static Colour manual;

    static void initialize() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> tick());
    }
    static boolean enabled(){return ModulePreferences.enabled(ModulePreferences.Feature.M7_ARROWS);}
    static void toggle(){
        if(ModulePreferences.set(ModulePreferences.Feature.M7_ARROWS,!enabled())){
            dragons.clear();locked=null;manual=null;m7=false;tick=0;
        }
    }
    static void openTargets(){DmStudio.show(DragonTracker::targetPage);}
    private static FormPage targetPage(){
        return new FormPage("M7 arrow target","Which dragon the next arrow summary follows.",DmHome.Category.COMBAT,(p,w,i)->{
            w.header("Target");
            w.link("Automatic aim selection","Follows the dragon you are aiming at.",()->manual==null?"Active":"",()->{manual=null;locked=null;message("Automatic dragon targeting enabled.");p.back();});
            for(var colour:Colour.values()){
                var c=colour;
                w.link(c.label(),"For this dragon only; returns to automatic after its death.",()->manual==c?"Selected":"",()->{manual=c;locked=null;message("Target set to "+c.label()+" for this dragon. Returns to auto after its death.");p.back();});
            }
            i.header("About");
            i.note("Arrow summaries use sound-based inference with one-second splits and first-hit delay. They do not prove which player shot each arrow.");
        });
    }
    private static void syncWorld() {
        var mc=Minecraft.getInstance();
        if (mc.level != level) { dragons.clear(); locked=null; manual=null; m7=false; tick=0; level=mc.level; }
    }
    private static void checkFloor() {
        var mc=Minecraft.getInstance();
        if (mc.level==null) return;
        var scoreboard=mc.level.getScoreboard();
        var objective=scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
        if (objective==null) return;
        for (var score : scoreboard.listPlayerScores(objective)) {
            String line=PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(score.owner()),score.ownerName()).getString().replaceAll("§.", "");
            if (line.contains("The Catacombs") && line.contains("(M7)")) { m7=true; return; }
        }
    }
    static void refreshContext() { syncWorld(); if(!m7)checkFloor(); }
    static void clearTarget() { locked=null; manual=null; }
    static boolean inM7() { refreshContext();return m7; }
    static boolean active() {
        var mc=Minecraft.getInstance();
        if (!m7 || mc.player==null || mc.getCurrentServer()==null || !ChatLogic.hypixel(mc.getCurrentServer().ip)) return false;
        Boolean noammP5=NoammPhaseBridge.isP5();
        if(noammP5!=null)return noammP5;
        return mc.player.getY()<=45 && mc.player.getX()>0 && mc.player.getX()<130 && mc.player.getZ()>0 && mc.player.getZ()<160;
    }
    public static void spawn(ClientboundAddEntityPacket p) {
        if (!enabled() || p.getType()!=EntityTypes.ENDER_DRAGON) return;
        syncWorld(); checkFloor();
        if (!active() || p.getY()<5 || p.getY()>35) return;
        Colour closest=Arrays.stream(Colour.values()).min(Comparator.comparingDouble(c -> Math.hypot(c.x-p.getX(),c.z-p.getZ()))).orElseThrow();
        if (Math.hypot(closest.x-p.getX(),closest.z-p.getZ())>18) return;
        dragons.putIfAbsent(p.getId(),new Tracked(closest,new DragonSplits(System.nanoTime())));
    }
    private static void tick() {
        if (!enabled()) return;
        syncWorld();
        if (++tick%20==0) checkFloor();
        var mc=Minecraft.getInstance();
        if (mc.level==null) return;
        for (var entry : new ArrayList<>(dragons.entrySet())) {
            var entity=mc.level.getEntity(entry.getKey());
            if (entity instanceof EnderDragon dragon && (dragon.dragonDeathTime>0 || dragon.getHealth()<=0)) finish(entry.getKey());
            // Unloading isn't proof of death. Forget abandoned observations without a fabricated summary.
            else if (System.nanoTime()-entry.getValue().splits.start>300_000_000_000L) {
                dragons.remove(entry.getKey()); if (Objects.equals(locked,entry.getKey())) locked=null;
            }
        }
    }
    public static void removed(ClientboundRemoveEntitiesPacket p) {
        if (!enabled()) return;
        for(int id:p.entityIds()) {
            Tracked tracked=dragons.remove(id);
            if(tracked==null)continue;
            if(Objects.equals(locked,id))locked=null;
            if(manual==tracked.colour)manual=null;
            // Removal may mean unloading, not death: discard without a hit summary.
        }
    }
    static boolean reportsDeath(ClientboundSetEntityDataPacket p) {
        // LivingEntity health is metadata slot 9 in the supported Minecraft 26.2.
        // Read the packet even if vanilla no longer has the entity loaded.
        return p.packedItems().stream().anyMatch(v -> v.id()==9 && v.value() instanceof Float health && health<=0);
    }
    public static void metadata(ClientboundSetEntityDataPacket p) {
        if (!dragons.containsKey(p.id())) return;
        if(reportsDeath(p)) { finish(p.id()); return; }
        var mc=Minecraft.getInstance();
        if (mc.level!=null && mc.level.getEntity(p.id()) instanceof EnderDragon d && d.getHealth()<=0) finish(p.id());
    }
    public static void sound(ClientboundSoundPacket p) {
        if (!enabled()) return;
        syncWorld();
        if (!active() || !p.getSound().value().equals(SoundEvents.ARROW_HIT_PLAYER)
            || p.getSource()!=SoundSource.NEUTRAL || p.getVolume()!=1f) return;
        if (locked==null || !dragons.containsKey(locked)) locked=select();
        if (locked!=null) dragons.get(locked).splits.hit(System.nanoTime());
    }
    private static Integer select() {
        var mc=Minecraft.getInstance();
        Vec3 eye=mc.player.getEyePosition(), look=mc.player.getLookAngle();
        Integer best=null; double bestDot=Math.cos(Math.toRadians(40));
        for (var entry: dragons.entrySet()) {
            if (manual!=null && entry.getValue().colour!=manual) continue;
            if (!(mc.level.getEntity(entry.getKey()) instanceof EnderDragon d) || d.dragonDeathTime>0 || d.getHealth()<=0) continue;
            if (manual!=null) return entry.getKey();
            double dot=look.dot(d.position().add(0,3,0).subtract(eye).normalize());
            for (var part:d.getSubEntities()) dot=Math.max(dot,look.dot(part.getBoundingBox().getCenter().subtract(eye).normalize()));
            if (dot>bestDot) { bestDot=dot; best=entry.getKey(); }
        }
        return best;
    }
    private static void finish(int id) {
        Tracked tracked=dragons.remove(id);
        if (tracked==null) return;
        if (Objects.equals(locked,id)) locked=null;
        if (manual==tracked.colour) manual=null;
        long now=System.nanoTime();
        String summary=tracked.splits.finish(now);
        if (summary==null) return;
        summary+=" | First hit: "+tracked.splits.firstHitMillis()+"ms";
        DmChat.send(Component.literal(tracked.colour.label()+" Dragon: ").withStyle(tracked.colour.format)
            .append(Component.literal(summary).withStyle(ChatFormatting.WHITE)));
    }
    static void message(String text) {
        DmChat.send(text);
    }
}
