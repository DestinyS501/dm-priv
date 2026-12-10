package dev.dm.spotify;

import com.google.gson.Gson;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import java.nio.file.*;
import java.util.*;

/**
 * Crystal Hollows landmarks for this lobby: sidebar areas you are
 * standing in, landmark NPCs seen in person (on screen, within name-tag range, clear line of sight), NPC dialogue
 * (recorded without a position), bounded loaded-chunk signature scans and the fixed Nucleus.
 * Cached labels optionally show through terrain; rendering never inspects the world.
 */
public final class HollowsStructures {
    private static final Path FILE=FabricLoader.getInstance().getConfigDir().resolve("dm-structures.json");
    private static final Gson JSON=new Gson();
    static final class Settings {
        boolean enabled=false,outline=true,background=true,throughWalls=false,blockScan=false;
        double scale=1.2,range=900;
        Set<String> hidden=new HashSet<>();
        // Retired 0.20.7 options, kept unchanged in the file so a downgrade restores them. Not used.
        Boolean distance;
    }
    private static Settings settings=new Settings();
    private static final HollowsMemory memory=new HollowsMemory();
    private static final HollowsSightings sightings=new HollowsSightings();
    private static final HollowsScanQueue scans=new HollowsScanQueue();
    private static final Map<Long,LevelChunk> chunks=new LinkedHashMap<>();
    private static final SlayerWorldDraw renderer=new SlayerWorldDraw();
    private static final Map<Integer,Entity> entities=new HashMap<>();
    private static final Set<Integer> dirtyEntities=new LinkedHashSet<>();
    private record DrawMarker(Component label,Vec3 position,AABB box,int color) {}
    private static volatile List<DrawMarker> visible=List.of();
    private static ClientLevel world;
    private static boolean initialized,inHollows;
    private static int ticks,warmup;
    private static Vec3 previous;
    private static int areaDelay;
    private static Object locationApi;
    private static Object hollowsIsland;
    private static java.lang.reflect.Method islandCheck;

    static void initialize(){
        try{if(Files.exists(FILE)){var value=JSON.fromJson(Files.readString(FILE),Settings.class);if(value!=null)settings=value;}}catch(Exception ignored){}
        settings.scale=number(settings.scale,.75,2.5,1.2);settings.range=number(settings.range,50,1200,900);
        if(settings.hidden==null)settings.hidden=new HashSet<>();
        locationApi=SlayerReflect.singleton("blackaddons","org.blackaddons.api.skyblock.LocationUtils");
        if(FabricLoader.getInstance().isModLoaded("skyhanni"))try{
            var type=Class.forName("at.hannibal2.skyhanni.data.IslandType");hollowsIsland=type.getField("CRYSTAL_HOLLOWS").get(null);islandCheck=type.getMethod("isInIsland");
        }catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){}
        renderer.initialize(HollowsStructures::draw);
        ClientChunkEvents.CHUNK_LOAD.register((level,chunk)->{
            sync(level);if(!scanBounds(chunk))return;
            chunks.put(chunk.getPos().pack(),chunk);if(wantsScan())enqueue(chunk);
        });
        ClientChunkEvents.CHUNK_UNLOAD.register((level,chunk)->{
            if(world!=level)return;long key=chunk.getPos().pack();
            if(chunks.get(key)==chunk){chunks.remove(key);scans.remove(key);}
        });
        ClientEntityEvents.ENTITY_LOAD.register((entity,level)->{sync(level);if(entity instanceof ArmorStand||entity instanceof Mob){entities.put(entity.getId(),entity);dirtyEntities.add(entity.getId());}});
        ClientEntityEvents.ENTITY_UNLOAD.register((entity,level)->{if(world==level&&entities.get(entity.getId())==entity){entities.remove(entity.getId());dirtyEntities.remove(entity.getId());sightings.remove(entity.getId());}});
        ClientTickEvents.END_CLIENT_TICK.register(HollowsStructures::tick);
        initialized=true;
    }
    private static double number(double n,double min,double max,double fallback){return Double.isFinite(n)?Math.max(min,Math.min(max,n)):fallback;}
    private static boolean skyHanniHollows(){try{return islandCheck!=null&&Boolean.TRUE.equals(islandCheck.invoke(hollowsIsland));}catch(ReflectiveOperationException|RuntimeException|LinkageError ignored){return false;}}
    private static void sync(ClientLevel level){
        if(world==level)return;
        world=level;memory.session(level,"");entities.clear();dirtyEntities.clear();sightings.clear();scans.clear();chunks.clear();visible=List.of();
        inHollows=false;ticks=0;warmup=20;previous=null;areaDelay=50;
    }
    public static void metadata(int id){
        if(!initialized)return;
        var mc=Minecraft.getInstance();sync(mc.level);
        if(entities.containsKey(id))dirtyEntities.add(id);
    }
    private static boolean wantsScan(){return settings.enabled&&settings.blockScan&&inHollows;}
    private static boolean scanBounds(LevelChunk chunk){
        int x=chunk.getPos().x()*16,z=chunk.getPos().z()*16;
        return x<=823&&x+15>=202&&z<=823&&z+15>=202;
    }
    private static void enqueue(LevelChunk chunk){
        scans.offer(chunk.getPos().pack(),chunk,()->{
            var enabled=EnumSet.allOf(HollowsLandmark.class);enabled.removeIf(kind->settings.hidden.contains(kind.name()));
            return new HollowsScanner(new HollowsScanner.View(){
                public int chunkX(){return chunk.getPos().x();}
                public int chunkZ(){return chunk.getPos().z();}
                public int minSection(){return Math.floorDiv(chunk.getMinY(),16);}
                public int sectionCount(){return chunk.getSections().length;}
                public boolean candidates(int section,java.util.function.Predicate<BlockState> predicate){
                    var data=chunk.getSection(section);return !data.hasOnlyAir()&&data.maybeHas(predicate);
                }
                public BlockState block(int x,int y,int z){return chunk.getSection(Math.floorDiv(y,16)-minSection()).getBlockState(x,y&15,z);}
            },enabled::contains);
        });
    }
    private static void enqueueLoaded(){
        if(!wantsScan())return;
        var player=Minecraft.getInstance().player;
        var at=player==null?Vec3.ZERO:player.position();
        chunks.values().stream().sorted(Comparator.comparingDouble(c->{
            double dx=c.getPos().x()*16+8-at.x,dz=c.getPos().z()*16+8-at.z;return dx*dx+dz*dz;
        })).forEach(HollowsStructures::enqueue);
    }
    /** Raw, non-overlay server chat. Dialogue records contact only; it never uses your position. */
    public static void chat(String text){
        if(!initialized||!inHollows||!settings.enabled||warmup>0)return;
        for(String line:text.split("\\R")){
            var kind=HollowsLandmark.dialogue(line);
            if(kind!=null&&!settings.hidden.contains(kind.name()))memory.observe(kind,null,HollowsMemory.Evidence.HEARD);
        }
    }
    private static void tick(Minecraft mc){
        sync(mc.level);
        if(world==null||mc.player==null)return;
        if(warmup>0)warmup--;
        if(areaDelay>0)areaDelay--;
        if(previous!=null&&previous.distanceToSqr(mc.player.position())>32*32)areaDelay=50;
        previous=mc.player.position();
        if(++ticks%10==0){
            var context=SlayerContext.get();Object apiArea=SlayerReflect.get(locationApi,"getArea");
            boolean next=context.skyblock()&&(skyHanniHollows()||apiArea instanceof String s&&s.equals("Crystal Hollows")
                ||context.lines().stream().anyMatch(s->HollowsLandmark.key(s).equals("crystalhollows")));
            boolean newSession=memory.session(world,HollowsLandmark.server(context.lines()));
            boolean refill=newSession||next&&!inHollows;
            if(newSession){warmup=40;visible=List.of();sightings.clear();scans.clear();dirtyEntities.addAll(entities.keySet());}
            if(next&&!inHollows)dirtyEntities.addAll(entities.keySet());
            if(!next&&inHollows){memory.clear();sightings.clear();scans.clear();visible=List.of();}
            inHollows=next;
            if(refill)enqueueLoaded();
            if(inHollows&&settings.enabled&&warmup==0){
                memory.observe(HollowsLandmark.NUCLEUS,new Vec3(513,106,513),HollowsMemory.Evidence.FIXED);
                if(areaDelay==0)for(String line:context.lines()){
                    var kind=HollowsLandmark.area(line);
                    if(kind!=null)memory.observe(kind,mc.player.position(),HollowsMemory.Evidence.AREA);
                    memory.region(HollowsLandmark.region(line));
                }
            }
        }
        // Begin as soon as the island is recognized; NPC/sidebar warmup does not delay terrain scans.
        if(wantsScan())scans.step(found->memory.observe(found.kind(),found.position(),HollowsMemory.Evidence.SCAN));
        if(!settings.enabled||!inHollows||warmup>0){visible=List.of();return;}
        // Name changes arrive through entity data; only matching landmark names are kept.
        int entityBudget=64;var dirty=dirtyEntities.iterator();
        while(entityBudget-->0&&dirty.hasNext()){
            int id=dirty.next();dirty.remove();Entity entity=entities.get(id);
            if(entity==null||entity.isRemoved()||world.getEntity(id)!=entity||!entity.hasCustomName()){sightings.remove(id);continue;}
            var kind=HollowsLandmark.npc(entity.getCustomName().getString());
            sightings.offer(id,kind!=null&&!settings.hidden.contains(kind.name())?kind:null);
        }
        if(ticks%5==0&&sightings.size()>0&&viewing(mc))sightings.step(4,probe(mc),(kind,at)->memory.observe(kind,at,HollowsMemory.Evidence.NPC));
        if(ticks%5==0)refresh(mc);
    }
    private static Vec3 vec(org.joml.Vector3fc v){return new Vec3(v.x(),v.y(),v.z());}
    /** The game view right now: no menu, HUD shown. Only then can anything count as seen. */
    private static boolean viewing(Minecraft mc){return mc.gui.screen()==null&&!mc.gui.hud.isHidden();}
    private static HollowsSightings.Probe probe(Minecraft mc){
        var player=mc.player;var camera=mc.gameRenderer.mainCamera();var eye=camera.position();
        Vec3 forward=vec(camera.forwardVector()),up=vec(camera.upVector()),left=vec(camera.leftVector());
        double fov=mc.options.fov().get(),aspect=mc.getWindow().getWidth()/(double)Math.max(1,mc.getWindow().getHeight());
        boolean viewing=viewing(mc);
        return new HollowsSightings.Probe(){
            public Vec3 position(int id){
                Entity e=entities.get(id);
                return e==null||e.isRemoved()||world.getEntity(id)!=e||!e.hasCustomName()?null:e.position();
            }
            public double distanceSquared(Vec3 at){return at.distanceToSqr(eye);}
            public boolean visible(int id){
                Entity e=entities.get(id);if(e==null||!viewing)return false;
                // The name must actually be drawn: a visible name tag, or a visible named mob.
                if(!e.isCustomNameVisible()&&e.isInvisibleTo(player))return false;
                double top=e.getBoundingBox().maxY+0.5;
                for(Vec3 target:new Vec3[]{new Vec3(e.getX(),top,e.getZ()),e.getBoundingBox().getCenter()}){
                    if(!HollowsSightings.inView(eye,forward,up,left,target,fov,aspect))continue;
                    var hit=world.clip(new ClipContext(eye,target,ClipContext.Block.VISUAL,ClipContext.Fluid.NONE,player));
                    if(hit.getType()==HitResult.Type.MISS)return true;
                }
                return false;
            }
        };
    }
    private static String evidenceNote(HollowsMemory.Evidence evidence){
        return switch(evidence){case AREA->" (area)";case HEARD->" (heard)";case SCAN->" (scan)";default->"";};
    }
    private static void refresh(Minecraft mc){
        var result=new ArrayList<DrawMarker>();var me=mc.player.position();
        memory.markers().stream().filter(m->m.located()&&!settings.hidden.contains(m.kind().name())&&m.position().distanceToSqr(me)<=settings.range*settings.range)
            .sorted(Comparator.comparingDouble(m->m.position().distanceToSqr(me))).limit(16).forEach(m->{
                String note=m.kind()==HollowsLandmark.CORLEONE&&m.evidence()==HollowsMemory.Evidence.SCAN?" (room)":evidenceNote(m.evidence());
                String title=m.kind().title+(m.number()>1?" #"+m.number():"")+note;
                var p=m.position();result.add(new DrawMarker(Component.literal(title).withStyle(ChatFormatting.BOLD),p.add(0,2,0),new AABB(p.x-.65,p.y-.1,p.z-.65,p.x+.65,p.y+1.4,p.z+.65),m.kind().color));
            });
        visible=List.copyOf(result);
    }
    private static void draw(){
        var mc=Minecraft.getInstance();
        if(!settings.enabled||!inHollows||warmup>0||mc.level!=world||mc.player==null||mc.gui.hud.isHidden()||mc.gui.screen()!=null)return;
        for(var marker:visible)drawMarker(marker);
    }
    private static void drawMarker(DrawMarker marker){
        boolean depth=!settings.throughWalls;
        if(settings.outline)renderer.draw(marker.box,0xFF000000|marker.color,0,2.5f,depth,true,false,false);
        renderer.label(marker.label,marker.position,0xFF000000|marker.color,settings.background?0xCF101724:0,(float)settings.scale,depth);
    }
    static boolean enabled(){return settings.enabled;}
    static void enabled(boolean on){settings.enabled=on;if(on){dirtyEntities.addAll(entities.keySet());enqueueLoaded();}else{sightings.clear();scans.clear();visible=List.of();}save();}
    static boolean blockScan(){return settings.blockScan;}
    static void blockScan(boolean on){settings.blockScan=on;scans.clear();if(on)enqueueLoaded();save();}
    static void rescan(){scans.clear();enqueueLoaded();}
    static boolean outline(){return settings.outline;}
    static boolean throughWalls(){return settings.throughWalls;}
    static void throughWalls(boolean on){settings.throughWalls=on;save();}
    static void outline(boolean on){settings.outline=on;save();}
    static boolean background(){return settings.background;}
    static void background(boolean on){settings.background=on;save();}
    static double scale(){return settings.scale;}
    static void scale(double value){settings.scale=number(value,.75,2.5,1.2);save();}
    static double range(){return settings.range;}
    static void range(double value){settings.range=number(value,50,1200,900);save();}
    static boolean shown(HollowsLandmark kind){return !settings.hidden.contains(kind.name());}
    static void shown(HollowsLandmark kind,boolean on){if(on)settings.hidden.remove(kind.name());else settings.hidden.add(kind.name());if(on)dirtyEntities.addAll(entities.keySet());rescan();save();}
    static void resetSurvey(){memory.clear();sightings.clear();visible=List.of();dirtyEntities.addAll(entities.keySet());rescan();}
    /** One recorded landmark (or the visited-regions summary) for the /dm list. */
    record Record(String label,String where,String how,int color) {}
    static List<Record> records(){
        var list=new ArrayList<Record>();
        String status=!settings.enabled?"Landmarks disabled":!settings.blockScan?"Scan disabled":!inHollows?"Waiting for Crystal Hollows"
            :scans.pending()>0?scans.pending()+" chunks queued · "+scans.completed()+" checked":scans.completed()+" chunks checked";
        list.add(new Record("Terrain scan",status,"checks newly received chunks automatically",0xB2BFCF));
        for(var m:memory.markers()){
            String where=m.located()?(int)Math.floor(m.position().x)+", "+(int)Math.floor(m.position().y)+", "+(int)Math.floor(m.position().z):"Location not seen";
            String how=switch(m.evidence()){case FIXED->"fixed position";case NPC->"NPC seen";case SCAN->m.kind()==HollowsLandmark.CORLEONE?"room pattern; boss presence unconfirmed":"loaded terrain pattern";case AREA->"where you stood in the area";case HEARD->"NPC dialogue only";};
            list.add(new Record(m.kind().title+(m.number()>1?" #"+m.number():""),where,how,m.kind().color));
        }
        var regions=memory.regions();
        if(!regions.isEmpty())list.add(new Record("Regions visited",String.join(", ",regions),"no point marker",0xB2BFCF));
        return list;
    }
    static void save(){try{var tmp=FILE.resolveSibling("dm-structures.json.tmp");Files.writeString(tmp,JSON.toJson(settings));Files.move(tmp,FILE,StandardCopyOption.REPLACE_EXISTING);}catch(Exception ignored){DmChat.send("Could not save landmark settings.");}}
    static void open(){DmHome.open("hollows");}
}
