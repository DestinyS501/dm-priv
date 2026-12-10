package dev.dm.spotify;

import com.google.gson.Gson;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import java.nio.file.*;
import java.util.*;

/** Loaded entities only. Equipment packets update a small cache; rendering never scans the world. */
public final class CorpseEsp {
    private static final Path FILE=FabricLoader.getInstance().getConfigDir().resolve("dm-corpses.json");
    private static final Gson JSON=new Gson();
    private static final SlayerWorldDraw renderer=new SlayerWorldDraw();
    static final class Settings {
        boolean enabled=false,throughWalls=true,distance=false,labelBackground=true,outline=true,fill=true;
        double scale=1.2,fillOpacity=.2;
    }
    private static Settings settings=new Settings();
    private record Target(ArmorStand entity,FrozenCorpse kind,Component title) {}
    private static final Map<Integer,ArmorStand> stands=new HashMap<>();
    private static final Set<Integer> dirty=new LinkedHashSet<>();
    private static final Map<Integer,Target> targets=new HashMap<>();
    private static volatile List<Target> visible=List.of();
    private static ClientLevel world;
    private static boolean initialized,inShaft;
    private static int ticks;
    private static Object locationApi;

    static void initialize(){
        try{if(Files.exists(FILE)){var loaded=JSON.fromJson(Files.readString(FILE),Settings.class);if(loaded!=null)settings=loaded;}}catch(Exception ignored){}
        settings.scale=Double.isFinite(settings.scale)?Math.max(.75,Math.min(2.5,settings.scale)):1.2;
        settings.fillOpacity=Double.isFinite(settings.fillOpacity)?Math.max(0,Math.min(.6,settings.fillOpacity)):.2;
        locationApi=SlayerReflect.singleton("blackaddons","org.blackaddons.api.skyblock.LocationUtils");
        MineshaftLocation.initialize();
        renderer.initialize(CorpseEsp::draw);
        ClientEntityEvents.ENTITY_LOAD.register((entity,level)->{
            sync(level);
            if(entity instanceof ArmorStand stand){stands.put(entity.getId(),stand);dirty.add(entity.getId());}
        });
        ClientEntityEvents.ENTITY_UNLOAD.register((entity,level)->{
            if(world!=level)return;
            stands.remove(entity.getId());dirty.remove(entity.getId());
            if(targets.remove(entity.getId())!=null)publish();
        });
        ClientTickEvents.END_CLIENT_TICK.register(CorpseEsp::tick);
        initialized=true;
    }
    private static void sync(ClientLevel level){
        if(world==level)return;
        world=level;stands.clear();dirty.clear();targets.clear();visible=List.of();inShaft=false;ticks=0;
    }
    private static boolean live(ArmorStand stand){return world!=null&&stand.level()==world&&world.getEntity(stand.getId())==stand&&!stand.isRemoved()&&stand.isAlive();}
    public static void equipment(ClientboundSetEquipmentPacket packet){
        if(!initialized)return;
        var mc=Minecraft.getInstance();sync(mc.level);
        if(world==null||!settings.enabled||packet.getSlots().stream().noneMatch(p->p.getFirst()==EquipmentSlot.HEAD))return;
        if(world.getEntity(packet.getEntity()) instanceof ArmorStand stand){stands.put(stand.getId(),stand);dirty.add(stand.getId());}
    }
    private static void tick(Minecraft mc){
        sync(mc.level);
        if(!settings.enabled||mc.level==null||mc.player==null){if(!visible.isEmpty()){targets.clear();publish();}return;}
        if(++ticks%10==0){
            var info=SlayerContext.get();
            Object area=SlayerReflect.get(locationApi,"getArea");
            Boolean official=MineshaftLocation.current(mc);
            boolean next=official!=null?official:info.skyblock()&&(FrozenCorpse.mineshaftArea(area instanceof String s?s:"")
                ||info.lines().stream().anyMatch(FrozenCorpse::mineshaftArea));
            if(next&&!inShaft)dirty.addAll(stands.keySet());
            inShaft=next;
            if(!inShaft&&!targets.isEmpty()){targets.clear();publish();}
        }
        if(!inShaft)return;
        boolean changed=targets.values().removeIf(t->!live(t.entity));
        // Spread equipment processing over ticks when a populated chunk first arrives.
        var pending=dirty.iterator();int budget=64;
        while(budget-->0&&pending.hasNext()){
            int id=pending.next();pending.remove();var stand=stands.get(id);
            var kind=stand!=null&&live(stand)?FrozenCorpse.fromHelmet(stand.getItemBySlot(EquipmentSlot.HEAD)):null;
            if(kind==null){changed|=targets.remove(id)!=null;continue;}
            var prior=targets.get(id);
            if(prior==null||prior.entity!=stand||prior.kind!=kind){targets.put(id,new Target(stand,kind,Component.literal(kind.title).withStyle(ChatFormatting.BOLD)));changed=true;}
        }
        if(changed)publish();
    }
    private static void publish(){visible=List.copyOf(targets.values());}
    private static void draw(){
        var mc=Minecraft.getInstance();
        if(!settings.enabled||!inShaft||mc.level!=world||mc.player==null||mc.gui.hud.isHidden()||mc.gui.screen()!=null)return;
        for(var target:visible){
            if(!live(target.entity))continue;
            var bounds=CorpseHighlight.bounds(target.entity.getBoundingBox(),target.entity.position());
            if(bounds==null)continue;
            var pos=new net.minecraft.world.phys.Vec3(bounds.getCenter().x,bounds.maxY+.2,bounds.getCenter().z);
            renderer.draw(bounds,0xFF000000|target.kind.color,SlayerVisuals.argb(target.kind.color,settings.fillOpacity),3f,
                !settings.throughWalls,settings.outline,settings.fill,false);
            Component title=target.title;
            if(settings.distance)title=title.copy().append(Component.literal(" · "+Math.round(mc.player.position().distanceTo(pos))+"m"));
            renderer.label(title,pos,0xFF000000|target.kind.color,settings.labelBackground?0xD0101724:0,(float)settings.scale,!settings.throughWalls);
        }
    }
    static boolean enabled(){return settings.enabled;}
    static void toggle(){enable(!settings.enabled);}
    private static void enable(boolean value){settings.enabled=value;if(value)dirty.addAll(stands.keySet());else{targets.clear();publish();}save();}
    private static void save(){try{var tmp=FILE.resolveSibling("dm-corpses.json.tmp");Files.writeString(tmp,JSON.toJson(settings));Files.move(tmp,FILE,StandardCopyOption.REPLACE_EXISTING);}catch(Exception ignored){DmChat.send("Could not save corpse label settings.");}}
    static void open(){
        FormPage.open("Corpse labels","Lapis, Tungsten, Umber and Vanguard corpses in Mineshafts.",DmHome.Category.MINING,CorpseEsp::enabled,CorpseEsp::toggle,(page,w,i)->{
            w.header("Labels");
            w.toggle("Through walls","Tags and outlines show through terrain.",()->settings.throughWalls,()->{settings.throughWalls=!settings.throughWalls;save();});
            w.toggle("Distance","Adds the distance after each tag.",()->settings.distance,()->{settings.distance=!settings.distance;save();});
            w.toggle("Label background","Dark backing behind each tag.",()->settings.labelBackground,()->{settings.labelBackground=!settings.labelBackground;save();});
            w.slider("Label size",.75,2.5,.05,()->settings.scale,v->{settings.scale=v;save();},v->Math.round(v*100)+"%");
            w.header("Corpse highlight");
            w.toggle("Outline","Bright outline in the corpse's colour.",()->settings.outline,()->{settings.outline=!settings.outline;save();});
            w.toggle("Fill","Light transparent fill.",()->settings.fill,()->{settings.fill=!settings.fill;save();});
            w.slider("Fill opacity",0,.6,.01,()->settings.fillOpacity,v->{settings.fillOpacity=v;save();},v->Math.round(v*100)+"%");
            i.header("Corpse types");
            for(var kind:FrozenCorpse.values())i.custom(14,(g,x,y,width,mx,my)->{g.fill(x,y+2,x+8,y+10,0xFF000000|kind.color);DmUi.text(g,kind.title,x+14,y+2,0xFF000000|kind.color);});
            i.gap(4);i.note("Only corpses the server has loaded can be shown.");
            i.custom(14,(g,x,y,width,mx,my)->DmUi.text(g,inShaft?"Location: Mineshaft":"Location: outside Mineshaft",x,y+2,inShaft?DmUi.OK:DmUi.FAINT));
            i.custom(14,(g,x,y,width,mx,my)->DmUi.text(g,"Detected corpses: "+visible.size(),x,y+2,DmUi.MUTED));
            if(!renderer.available())i.wrapped("World renderer unavailable: install Athen or Ionic (Parallax).",i.width,0xFFFF8888);
        });
    }
}
