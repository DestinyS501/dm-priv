package dev.dm.spotify;

import com.google.gson.Gson;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import java.nio.file.*;
import java.util.*;

public final class SlayerSpawnMarker {
    static final class Settings {
        boolean enabled=false,ring=true,beacon=true,throughWalls=false;
        double radius=.9,height=3,opacity=.85,duration=3;
        int cyan=0x69DCEC,green=0x91E9B0;
    }
    private static final Gson JSON=new Gson();
    private static final Path FILE=FabricLoader.getInstance().getConfigDir().resolve("dm-slayer-spawn-marker.json");
    private static Settings settings=new Settings();
    private static final SlayerSpawnTimeline.Marker timeline=new SlayerSpawnTimeline.Marker();
    private static final SlayerSpawnLocation state=timeline.location;
    private static final SlayerTargets targets=new SlayerTargets();
    private static final SlayerWorldDraw renderer=new SlayerWorldDraw();
    private static final Map<Integer,Long> hits=new HashMap<>();
    private static Object world;
    private static boolean quest;
    private static int ticks;
    private static long previewUntil;
    private static Vec3 previewPoint;
    private static SlayerSpawnLocation.Point point(Vec3 p){return new SlayerSpawnLocation.Point(p.x,p.y,p.z);}
    private static void sync(){var level=Minecraft.getInstance().level;if(world!=level){world=level;clear();}}
    static void clear(){timeline.clear();hits.clear();quest=false;previewPoint=null;previewUntil=0;}
    private static List<String> sidebar(){
        return SlayerContext.get().lines();
    }
    static void chat(String text){
        if(!settings.enabled)return;
        sync();
        if(timeline.chat(text,System.nanoTime()))hits.clear();
    }
    public static void scoreboard(){
        if(!settings.enabled)return;
        sync();var lines=sidebar();quest=lines.stream().map(SlayerData::clean).anyMatch("Slayer Quest"::equals);
        timeline.sidebar(lines,System.nanoTime());
    }
    public static void particle(ClientboundLevelParticlesPacket packet){
        var mc=Minecraft.getInstance();if(!mc.isSameThread())return;
        sync();if(!settings.enabled||!quest||mc.player==null)return;
        var type=packet.particle().getType();int kind=type==ParticleTypes.ENCHANT?1:type==ParticleTypes.WITCH?2:type==ParticleTypes.ENTITY_EFFECT?4:0;
        if(kind==0)return;
        Vec3 pos=new Vec3(packet.x(),packet.y(),packet.z());if(mc.player.position().distanceToSqr(pos)>32*32)return;
        state.particle(point(pos),kind,System.nanoTime());
    }
    public static void damage(ClientboundDamageEventPacket p){
        var mc=Minecraft.getInstance();if(!mc.isSameThread()||!settings.enabled||!quest||mc.player==null)return;
        if(p.sourceCauseId()==mc.player.getId()||p.sourceDirectId()==mc.player.getId())hits.put(p.entityId(),System.nanoTime());
    }
    public static void entityEvent(ClientboundEntityEventPacket p){
        var mc=Minecraft.getInstance();if(!mc.isSameThread()||mc.level==null||p.getEventId()!=3)return;death(p.getEntity(mc.level));
    }
    public static void metadata(ClientboundSetEntityDataPacket p){
        var mc=Minecraft.getInstance();if(mc.level!=null){var e=mc.level.getEntity(p.id());if(e instanceof LivingEntity l&&l.getHealth()<=0)death(e);}
    }
    private static void death(Entity e){
        var mc=Minecraft.getInstance();if(!settings.enabled||!quest||!(e instanceof Mob)||mc.player==null||mc.player.distanceToSqr(e)>32*32)return;
        long now=System.nanoTime();state.death(e.getId(),point(e.position()),now-hits.getOrDefault(e.getId(),Long.MIN_VALUE/2)<3_000_000_000L,now);
    }
    static void initialize(){
        try{if(Files.exists(FILE)){var s=JSON.fromJson(Files.readString(FILE),Settings.class);if(s!=null)settings=s;}}catch(Exception ignored){}
        settings.radius=valid(settings.radius,.4,2,.9);settings.height=valid(settings.height,1,6,3);settings.opacity=valid(settings.opacity,0,1,.85);
        settings.duration=valid(settings.duration,.5,10,3);state.hold((long)(settings.duration*1e9));
        renderer.initialize(SlayerSpawnMarker::render);
        AttackEntityCallback.EVENT.register((player,level,hand,entity,hit)->{if(settings.enabled&&level.isClientSide()&&player==Minecraft.getInstance().player&&quest)hits.put(entity.getId(),System.nanoTime());return InteractionResult.PASS;});
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if(!settings.enabled)return;
            scoreboard();long now=System.nanoTime();hits.values().removeIf(t->now-t>3_000_000_000L);
            if(++ticks%2==0&&state.waiting(now)&&quest)for(var target:targets.read())if(target.kind()==SlayerTargets.Kind.BOSS&&target.owned()){state.boss(point(target.entity().position()),now);break;}
        });
    }
    static void preview(){var mc=Minecraft.getInstance();if(mc.player==null)return;previewPoint=mc.player.position().add(mc.player.getLookAngle().multiply(1,0,1).normalize().scale(4));previewUntil=System.nanoTime()+5_000_000_000L;}
    private static void render(){
        var mc=Minecraft.getInstance();long now=System.nanoTime();if(!settings.enabled||world!=mc.level||mc.level==null||mc.player==null||mc.gui.hud.isHidden())return;
        var p=state.point(now);boolean preview=previewPoint!=null&&now<previewUntil;
        if(!quest&&!preview)return;
        if(p==null&&!preview)return;
        Vec3 pos=preview?previewPoint:new Vec3(p.x(),p.y(),p.z());double alpha=settings.opacity*(preview?1:state.opacity(now));
        renderer.marker(pos.add(0,.055,0),settings.radius,settings.height,settings.cyan,settings.green,alpha,(Math.sin(now/330_000_000.0)+1)/2,!settings.throughWalls,settings.ring,settings.beacon);
    }
    static double duration(){return settings.duration;}
    static void duration(double seconds){settings.duration=Math.round(valid(seconds,.5,10,3)*10)/10.0;state.hold((long)(settings.duration*1e9));save();}
    static boolean enabled(){return settings.enabled;}
    static void toggle(){settings.enabled=!settings.enabled;clear();save();}
    static void open(){
        FormPage.open("Spawn ring and beacon","Marks where your boss spawned, even with particles off.",DmHome.Category.SLAYER,()->settings.enabled,SlayerSpawnMarker::toggle,(p,w,i)->{
            w.header("Shape");
            w.toggle("Spawn ring",null,()->settings.ring,()->flip(()->settings.ring,v->settings.ring=v));
            w.toggle("Short beacon",null,()->settings.beacon,()->flip(()->settings.beacon,v->settings.beacon=v));
            w.toggle("Through walls",null,()->settings.throughWalls,()->flip(()->settings.throughWalls,v->settings.throughWalls=v));
            w.slider("Ring radius",.4,2,.01,()->settings.radius,v->{settings.radius=v;save();},v->String.format(java.util.Locale.ROOT,"%.2f",v));
            w.slider("Beacon height",1,6,.1,()->settings.height,v->{settings.height=v;save();},v->String.format(java.util.Locale.ROOT,"%.1f",v));
            w.slider("Opacity",0,1,.01,()->settings.opacity,v->{settings.opacity=v;save();},v->Math.round(v*100)+"%");
            w.slider("Display time",.5,10,.1,SlayerSpawnMarker::duration,SlayerSpawnMarker::duration,v->String.format(java.util.Locale.ROOT,"%.1f s",v));
            w.header("Colours");
            w.link("Cyan",null,()->DmUi.hex(settings.cyan),()->ColorPage.open(p,"Spawn marker cyan",settings.cyan,"RING",v->{settings.cyan=v;save();}));
            w.link("Green",null,()->DmUi.hex(settings.green),()->ColorPage.open(p,"Spawn marker green",settings.green,"BEACON",v->{settings.green=v;save();}));
            i.header("Preview");
            i.custom(78,(g,x,y,width,mx,my)->sketch(g,x,y+2,width,72));
            i.button("Show in game for 5 s",DmUi.Kind.PRIMARY,()->{preview();Minecraft.getInstance().gui.setScreen(null);});
            if(!renderer.available())i.wrapped("3D renderer unavailable: install Athen or Ionic (Parallax).",i.width,0xFFFF8888);
        });
    }
    private static double valid(double n,double min,double max,double fallback){return Double.isFinite(n)?Math.max(min,Math.min(max,n)):fallback;}
    private static void save(){try{Files.createDirectories(FILE.getParent());var tmp=FILE.resolveSibling("dm-slayer-spawn-marker.json.tmp");Files.writeString(tmp,JSON.toJson(settings));Files.move(tmp,FILE,StandardCopyOption.REPLACE_EXISTING);}catch(Exception e){DmChat.send("Could not save spawn marker settings.");}}
    private static void flip(java.util.function.BooleanSupplier get,java.util.function.Consumer<Boolean> set){set.accept(!get.getAsBoolean());save();}
    /** Flat 2D impression of the ring and beacon in the saved colours, over DM's scenery. */
    private static void sketch(GuiGraphicsExtractor g,int x,int y,int w,int h){
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,DmStage.SCENERY,x,y,40,70,w,h,w,h,320,180);
        int cx=x+w/2,base=y+h-14,rx=(int)Math.round(10+settings.radius*10),ry=Math.max(3,rx/3);
        int alpha=(int)Math.round(settings.opacity*255);
        if(settings.beacon){int bh=(int)Math.round(settings.height*9);for(int i=0;i<bh;i++){double t=i/(double)Math.max(1,bh);int c=mixRgb(settings.cyan,settings.green,t);g.fill(cx-2,base-i,cx+3,base-i+1,((int)(alpha*(1-t*0.7))<<24)|c);}}
        if(settings.ring)for(int a=0;a<72;a++){double r=a*Math.PI/36;int px=cx+(int)Math.round(Math.cos(r)*rx),py=base+(int)Math.round(Math.sin(r)*ry);g.fill(px,py,px+1,py+1,(alpha<<24)|mixRgb(settings.cyan,settings.green,(Math.sin(r)+1)/2));}
        DmUi.roundOutline(g,x-1,y-1,w+2,h+2,DmUi.LINE);
    }
    private static int mixRgb(int a,int b,double t){int r=0;for(int sh:new int[]{16,8,0})r|=(int)Math.round(((a>>sh)&255)*(1-t)+((b>>sh)&255)*t)<<sh;return r;}
}
