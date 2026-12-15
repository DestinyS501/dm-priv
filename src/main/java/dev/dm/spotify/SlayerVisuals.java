package dev.dm.spotify;

import com.google.gson.Gson;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.nio.file.*;
import java.util.*;
import java.util.function.*;

final class SlayerVisuals {
    private static final int WHITE=0xFFEAF3F6,MUTED=0xFFB2BFCF,CYAN=0xFF69DCEC,GREEN=0xFF91E9B0;
    private static final Path FILE=FabricLoader.getInstance().getConfigDir().resolve("dm-slayer-visuals.json");
    private static final Gson JSON=new Gson();
    static final class Settings {
        boolean enabled=false,outline=true,tracer=true,minis=true,miniTracer=false,demons=true,ownOnly=true,throughWalls=false,fill=false;
        double fillOpacity=0.2,outlineOpacity=1,width=2;
        int bossColor=0x69DCEC,miniColor=0xB88CFF;
        boolean hud=true,health=true,timer=true,phase=true,distance=true;
        double x=0.025,y=0.18,scale=1;
    }
    private static Settings settings=new Settings();
    private static final SlayerTargets source=new SlayerTargets();
    private static final SlayerWorldDraw renderer=new SlayerWorldDraw();
    private static volatile List<SlayerTargets.Target> targets=List.of();
    private static SlayerTargets.Target own;
    private static Object world;
    private static long fightSince;
    private static int ticks;
    private static boolean inSkyblock(){
        return SlayerContext.get().skyblock();
    }
    static void initialize(){
        try{if(Files.exists(FILE)){var loaded=JSON.fromJson(Files.readString(FILE),Settings.class);if(loaded!=null)settings=loaded;}}catch(Exception ignored){}
        settings.fillOpacity=clamp(settings.fillOpacity,0,1,0.2);settings.outlineOpacity=clamp(settings.outlineOpacity,0,1,1);
        settings.width=clamp(settings.width,0.5,6,2);settings.scale=clamp(settings.scale,0.5,3,1);settings.x=clamp(settings.x,0,1,0.025);settings.y=clamp(settings.y,0,1,0.18);
        renderer.initialize(SlayerVisuals::renderWorld);
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if(world!=mc.level){world=mc.level;targets=List.of();own=null;fightSince=0;}
            if(++ticks%2!=0)return;
            if(!settings.enabled||!(settings.hud||settings.outline||settings.tracer||settings.minis||settings.demons||settings.fill)||!inSkyblock()){targets=List.of();own=null;fightSince=0;return;}
            targets=source.read();
            var next=targets.stream().filter(t->t.kind()==SlayerTargets.Kind.BOSS&&live(t.entity())&&(t.owned()||!settings.ownOnly))
                .min(Comparator.comparingDouble(t->(t.owned()?0:1e9)+mc.player.distanceToSqr(t.entity()))).orElse(null);
            if(next==null){own=null;fightSince=0;}
            else{if(own==null||own.entity()!=next.entity())fightSince=System.nanoTime();own=next;}
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("spotify_dm","slayer_boss"),(g,d)->{
            var mc=Minecraft.getInstance();if(!settings.enabled||!settings.hud||own==null||!live(own.entity())||mc.gui.hud.isHidden()||mc.gui.screen()!=null)return;
            drawHud(g,hudLines());
        });
    }
    static boolean enabled(){return settings.enabled;}
    static void toggle(){settings.enabled=!settings.enabled;save();}

    private static boolean live(Entity e){var mc=Minecraft.getInstance();return e!=null&&mc.level!=null&&e.level()==mc.level&&mc.level.getEntity(e.getId())==e&&!e.isRemoved()&&e.isAlive();}
    static int argb(int rgb,double opacity){return ((int)Math.round(Math.max(0,Math.min(1,opacity))*255)<<24)|(rgb&0xFFFFFF);}
    private static void renderWorld(){
        var mc=Minecraft.getInstance();if(!settings.enabled||mc.level==null||mc.player==null||mc.gui.hud.isHidden())return;
        float partial=mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        for(var t:targets){
            var e=t.entity();if(!live(e))continue;
            boolean boss=t.kind()==SlayerTargets.Kind.BOSS;
            if(boss&&settings.ownOnly&&!t.owned()||!boss&&(t.kind()==SlayerTargets.Kind.DEMON?!settings.demons:!settings.minis))continue;
            boolean inactiveBlaze=boss&&(e instanceof net.minecraft.world.entity.monster.Blaze||t.name().contains("Inferno Demonlord"))&&e.isInvisible();
            var bounds=e.getBoundingBox();
            if(!SlayerRenderBounds.drawable(inactiveBlaze,e.position(),mc.player.position(),bounds))continue;
            int rgb=boss?settings.bossColor:settings.miniColor;
            AABB b=SlayerRenderBounds.interpolate(bounds,new Vec3(e.xo,e.yo,e.zo),e.position(),partial).inflate(0.025,0,0.025);
            renderer.draw(b,argb(rgb,settings.outlineOpacity),argb(rgb,settings.fillOpacity),(float)settings.width,!settings.throughWalls,
                boss?settings.outline:settings.minis||settings.demons,settings.fill,boss?settings.tracer:settings.miniTracer);
        }
    }
    private static List<Component> hudLines(){
        if(own==null)return examples();
        var lines=new ArrayList<Component>();boolean named=false,timed=false;
        for(var c:own.lines()){
            String plain=SlayerData.clean(c.getString());
            if(plain.isBlank()||plain.endsWith("'s SLAYER BOSS"))continue;
            boolean clock=plain.matches(".*\\b\\d{1,2}:\\d{2}\\b.*");
            if(clock){if(settings.timer){lines.add(c);timed=true;}continue;}
            if(settings.health){lines.add(c);named=true;}
            if(lines.size()>=4)break;
        }
        if(!named)lines.addFirst(Component.literal(own.name()).withStyle(s->s.withColor(settings.bossColor)));
        if(settings.timer&&!timed&&fightSince>0)lines.add(Component.literal("Fight: "+SlayerRate.duration((System.nanoTime()-fightSince)/1e9)).withStyle(s->s.withColor(0xB2BFCF)));
        var info=new ArrayList<String>();if(settings.phase&&own.phase()>0)info.add("Phase "+own.phase());
        if(settings.distance&&Minecraft.getInstance().player!=null)info.add(String.format(Locale.US,"%.1fm",Minecraft.getInstance().player.position().distanceTo(own.entity().getBoundingBox().getCenter())));
        if(!info.isEmpty())lines.add(Component.literal(String.join(" · ",info)).withStyle(s->s.withColor(0x91E9B0)));
        return List.copyOf(lines);
    }
    private static List<Component> examples(){return List.of(Component.literal("Atoned Horror  8.4M❤").withStyle(s->s.withColor(settings.bossColor)),Component.literal("02:57").withStyle(s->s.withColor(0xEAF3F6)),Component.literal("Phase 1 · 4.2m").withStyle(s->s.withColor(0x91E9B0)));}
    private record Rect(int x,int y,int width,int height) {}
    private static Rect rect(int width,int height,List<Component> lines){
        int w=lines.stream().mapToInt(Minecraft.getInstance().font::width).max().orElse(1),h=lines.size()*12;
        return new Rect((int)Math.max(0,Math.min(settings.x*width,width-w*settings.scale)),(int)Math.max(0,Math.min(settings.y*height,height-h*settings.scale)),w,h);
    }
    private static void drawHud(GuiGraphicsExtractor g,List<Component> lines){
        var r=rect(g.guiWidth(),g.guiHeight(),lines);var pose=g.pose();pose.pushMatrix();pose.translate(r.x,r.y);pose.scale((float)settings.scale,(float)settings.scale);
        int max=Math.max(1,(int)((g.guiWidth()-r.x-8)/settings.scale)),y=0;
        for(var line:lines){Component text=Minecraft.getInstance().font.width(line)>max?Component.literal(Minecraft.getInstance().font.plainSubstrByWidth(line.getString(),Math.max(0,max-8))+"…"):line;g.text(Minecraft.getInstance().font,text,0,y,WHITE);y+=12;}
        pose.popMatrix();
    }
    private static double clamp(double value,double min,double max,double fallback){return Double.isFinite(value)?Math.max(min,Math.min(max,value)):fallback;}
    private static void save(){try{Files.createDirectories(FILE.getParent());var tmp=FILE.resolveSibling("dm-slayer-visuals.json.tmp");Files.writeString(tmp,JSON.toJson(settings));Files.move(tmp,FILE,StandardCopyOption.REPLACE_EXISTING);}catch(Exception ignored){DmChat.send("Could not save Slayer visual settings.");}}
    // ---- studio pages ----------------------------------------------------------------------------
    private static int tab;
    private static final java.util.List<String> TABS=java.util.List.of("Targets","Style","Boss HUD","Ionic");
    static void open(){open(0);}
    static void openIonic(){open(3);}
    private static void open(int page){
        tab=page;
        FormPage.open("Slayer highlights","Boss, miniboss and demon outlines, tracers and the boss HUD.",DmHome.Category.SLAYER,()->settings.enabled,()->{settings.enabled=!settings.enabled;save();},(p,w,i)->{
            w.add(22,null,(x,y,width)->new DmUi.Tabs(x,y+1,Math.min(width,320),TABS,()->tab,t->{tab=t;p.refresh();}),0,true);
            if(tab==0){
                w.header("Bosses");
                toggle(w,"Boss outline","Outline your boss.",()->settings.outline,v->settings.outline=v);
                toggle(w,"Boss tracer","Line from the crosshair to your boss.",()->settings.tracer,v->settings.tracer=v);
                toggle(w,"Own bosses only","Ignore other players' bosses.",()->settings.ownOnly,v->settings.ownOnly=v);
                w.header("Minibosses and demons");
                toggle(w,"Minibosses","Outline minibosses.",()->settings.minis,v->settings.minis=v);
                toggle(w,"Miniboss tracer",null,()->settings.miniTracer,v->settings.miniTracer=v);
                toggle(w,"Blaze demons","Outline Inferno demons.",()->settings.demons,v->settings.demons=v);
                w.header("Drawing");
                toggle(w,"Through walls",null,()->settings.throughWalls,v->settings.throughWalls=v);
                toggle(w,"Fill","Translucent fill inside outlines.",()->settings.fill,v->settings.fill=v);
            }else if(tab==1){
                w.header("Colours");
                w.link("Boss colour",null,()->DmUi.hex(settings.bossColor),()->ColorPage.open(p,"Boss highlight colour",settings.bossColor,"BOSS",v->{settings.bossColor=v;save();}));
                w.link("Miniboss / demon colour",null,()->DmUi.hex(settings.miniColor),()->ColorPage.open(p,"Miniboss and demon colour",settings.miniColor,"MINIBOSS",v->{settings.miniColor=v;save();}));
                w.header("Lines");
                w.slider("Fill opacity",0,1,.01,()->settings.fillOpacity,v->{settings.fillOpacity=v;save();},v->Math.round(v*100)+"%");
                w.slider("Outline opacity",0,1,.01,()->settings.outlineOpacity,v->{settings.outlineOpacity=v;save();},v->Math.round(v*100)+"%");
                w.slider("Line width",.5,6,.1,()->settings.width,v->{settings.width=v;save();},v->String.format(Locale.ROOT,"%.1f",v));
            }else if(tab==2){
                w.header("Boss HUD");
                toggle(w,"Boss HUD","Your boss's health, timer, phase and distance.",()->settings.hud,v->settings.hud=v);
                toggle(w,"Health and name",null,()->settings.health,v->settings.health=v);
                toggle(w,"Server timer",null,()->settings.timer,v->settings.timer=v);
                toggle(w,"Phase",null,()->settings.phase,v->settings.phase=v);
                toggle(w,"Distance",null,()->settings.distance,v->settings.distance=v);
                w.link("Move & resize","Drag the boss HUD on the preview.",null,()->p.open(()->HudStudio.placement(hudModel(),p.section)));
            }else{
                w.header("Ionic Slayer helpers");
                for(var feature:IonicSlayerControls.FEATURES){
                    if(IonicSlayerControls.enabled(feature)==null){w.custom(14,(g,x,y,width,mx,my)->DmUi.text(g,feature.name()+": unavailable",x,y+3,DmUi.FAINT));continue;}
                    // Read once per layout; reflection is not repeated every frame.
                    boolean[] on={Boolean.TRUE.equals(IonicSlayerControls.enabled(feature))};
                    w.toggle(feature.name(),feature.description(),()->on[0],()->{if(!IonicSlayerControls.toggle(feature))DmChat.send("This Ionic feature is unavailable.");on[0]=Boolean.TRUE.equals(IonicSlayerControls.enabled(feature));});
                }
                w.button("Open Ionic's own settings",DmUi.Kind.SECONDARY,IonicSlayerControls::openSettings);
            }
            i.header("Quick actions");
            i.button("Use DM highlights",DmUi.Kind.PRIMARY,()->{settings.enabled=true;IonicSlayerControls.disableOriginalHighlights();save();DmChat.send("DM highlights enabled; original highlights disabled where available.");p.refresh();});
            i.link("Spawn ring and beacon",null,null,SlayerSpawnMarker::open);
            i.gap(4);
            i.custom(14,(g,x,y,width,mx,my)->{g.fill(x,y+2,x+8,y+10,0xFF000000|settings.bossColor);DmUi.text(g,"Boss",x+14,y+2,DmUi.TEXT);});
            i.custom(14,(g,x,y,width,mx,my)->{g.fill(x,y+2,x+8,y+10,0xFF000000|settings.miniColor);DmUi.text(g,"Miniboss / demon",x+14,y+2,DmUi.TEXT);});
            if(!renderer.available())i.wrapped("3D renderer unavailable: install Athen or Ionic (Parallax).",i.width,0xFFFF8888);
        });
    }
    private static void toggle(DmStudio.Form w,String label,String help,BooleanSupplier get,Consumer<Boolean> set){w.toggle(label,help,get,()->{set.accept(!get.getAsBoolean());save();});}
    static HudStudio.Model hudModel(){
        return new HudStudio.Model(){
            List<Component> lines(){return own==null?examples():hudLines();}
            public String title(){return "Boss HUD";}
            public String subtitle(){return own==null?"Example values · your boss's live values appear during a fight":"Live values · drag on the preview · scroll to resize";}
            public int[] bounds(int w,int h){var r=rect(w,h,lines());return new int[]{r.x,r.y,(int)Math.ceil(r.width*settings.scale),(int)Math.ceil(r.height*settings.scale)};}
            public void moveTo(double l,double t,int w,int h){var r=rect(w,h,lines());settings.x=Math.max(0,Math.min(l,w-r.width*settings.scale))/Math.max(1,w);settings.y=Math.max(0,Math.min(t,h-r.height*settings.scale))/Math.max(1,h);}
            public double scale(){return settings.scale;}
            public void scale(double v){settings.scale=clamp(v,0.5,3,1);}
            public boolean canCenterX(){return false;}
            public boolean centerX(){return false;}
            public void centerX(boolean on,int w,int h){}
            public void reset(){settings.x=0.025;settings.y=0.18;settings.scale=1;}
            public void draw(GuiGraphicsExtractor g){drawHud(g,lines());}
            public void save(){SlayerVisuals.save();}
            public BooleanSupplier enabled(){return ()->settings.hud;}
            public Runnable toggle(){return ()->{settings.hud=!settings.hud;save();};}
        };
    }
}
