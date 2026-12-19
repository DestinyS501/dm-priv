package dev.dm.spotify;

import com.google.gson.GsonBuilder;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import java.nio.file.*;
import java.util.Locale;

/** IQ-style Fire Veil geometry, integrated into DM's shared renderer and plain-text HUD editor. */
public final class FireVeil {
    enum Shape { CIRCLE("Circle"),WALL("Wireframe wall"),NONE("Timer only");final String title;Shape(String title){this.title=title;} }
    static final class Settings {
        boolean enabled=false,timer=true,centered=true,throughWalls=false,hideFlames=true;
        Shape shape=Shape.CIRCLE;
        int color=0x69DCEC;
        double opacity=.8,width=2.5,x=.5,y=.61,scale=.8;
        void sanitize(){
            if(shape==null)shape=Shape.CIRCLE;color&=0xFFFFFF;
            opacity=finite(opacity,.8,.05,1);width=finite(width,2.5,1,5);
            x=finite(x,.5,0,1);y=finite(y,.61,0,1);scale=finite(scale,.8,.5,3);
        }
    }
    private static Settings settings=new Settings();
    private static final com.google.gson.Gson JSON=new GsonBuilder().setPrettyPrinting().create();
    static final FireVeilTimeline timeline=new FireVeilTimeline();
    private static final SlayerWorldDraw renderer=new SlayerWorldDraw();
    private static ClientLevel world;
    private static long previewUntil;
    private static final int HUD_H=12;
    private static long lastTextStep=Long.MIN_VALUE;
    private static String timeText="";
    private static Path file(){return FabricLoader.getInstance().getConfigDir().resolve("dm-fire-veil.json");}
    private static double finite(double n,double fallback,double min,double max){return Double.isFinite(n)?Math.clamp(n,min,max):fallback;}
    static boolean enabled(){return settings.enabled;}
    static void toggle(){settings.enabled=!settings.enabled;timeline.clear();previewUntil=0;save();}
    private static boolean hypixel(){var server=Minecraft.getInstance().getCurrentServer();return server!=null&&ChatLogic.hypixel(server.ip);}
    private static void sync(){var next=Minecraft.getInstance().level;if(world!=next){world=next;timeline.clear();previewUntil=0;}}
    static boolean item(ItemStack item){
        var data=item.get(DataComponents.CUSTOM_DATA);if(data==null)return false;
        var tag=data.copyTag();return "FIRE_VEIL_WAND".equals(tag.getStringOr("id",""))||"FIRE_VEIL_WAND".equals(tag.getCompoundOrEmpty("ExtraAttributes").getStringOr("id",""));
    }
    public static void message(String text,boolean overlay){
        if(!enabled())return;var mc=Minecraft.getInstance();if(mc.player==null||!hypixel())return;
        sync();timeline.message(text,overlay,System.nanoTime());
    }
    /** Runs before particle rendering filters, even when the particle setting is minimal. */
    public static boolean particle(ClientboundLevelParticlesPacket packet){
        var mc=Minecraft.getInstance();if(!enabled()||!mc.isSameThread()||mc.player==null||!hypixel())return false;
        if(packet.particle().getType()!=ParticleTypes.FLAME||Math.abs(packet.xMaxSpeed()-.55f)>.0001f)return false;
        var pos=mc.player.position();double x=packet.x()-pos.x,y=packet.y()-pos.y,z=packet.z()-pos.z;
        if(x*x+z*z>25||y< -1||y>3)return false;
        sync();long now=System.nanoTime();timeline.flame(now);
        return settings.hideFlames&&settings.shape!=Shape.NONE&&timeline.active(now);
    }
    static void initialize(){
        try{if(Files.exists(file())){var s=JSON.fromJson(Files.readString(file()),Settings.class);if(s!=null)settings=s;}}catch(Exception ignored){}
        settings.sanitize();renderer.initialize(FireVeil::renderWorld);
        ClientPlayConnectionEvents.DISCONNECT.register((handler,mc)->{world=null;timeline.clear();previewUntil=0;});
        UseItemCallback.EVENT.register((player,level,hand)->{
            if(enabled()&&player==Minecraft.getInstance().player&&item(player.getItemInHand(hand))&&hypixel()){sync();timeline.attempt(System.nanoTime());}
            return InteractionResult.PASS;
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("spotify_dm","fire_veil"),(g,d)->{
            var mc=Minecraft.getInstance();if(mc.player==null||mc.gui.hud.isHidden()||mc.gui.screen()!=null)return;
            if(!enabled()&&previewUntil==0)return;
            sync();long now=System.nanoTime();boolean preview=now<previewUntil;
            if(!preview&&(!enabled()||!hypixel()||!timeline.active(now)))return;
            if(settings.timer)drawTimer(g,preview?(previewUntil-now)/1e9:timeline.remaining(now));
        });
    }
    private static void renderWorld(){
        var mc=Minecraft.getInstance();if(mc.player==null||mc.gui.hud.isHidden()||(!enabled()&&previewUntil==0))return;
        sync();long now=System.nanoTime();boolean preview=now<previewUntil;
        if(settings.shape==Shape.NONE||!preview&&(!enabled()||!hypixel()||!timeline.active(now)))return;
        float partial=mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        var player=mc.player;
        var center=new Vec3(player.xo+(player.getX()-player.xo)*partial,player.yo+(player.getY()-player.yo)*partial+.02,player.zo+(player.getZ()-player.zo)*partial);
        renderer.veil(center,3.5,settings.shape==Shape.WALL,SlayerVisuals.argb(settings.color,settings.opacity),(float)settings.width,!settings.throughWalls);
    }
    private static int hudWidth(){var font=Minecraft.getInstance().font;return font==null?78:font.width("Fire Veil: 5.0s");}
    private static int left(int w){int width=hudWidth();return (int)Math.clamp(settings.centered?(w-width*settings.scale)/2:settings.x*w,0,Math.max(0,w-width*settings.scale));}
    private static int top(int h){return (int)Math.clamp(settings.y*h,0,Math.max(0,h-HUD_H*settings.scale));}
    static void preview(GuiGraphicsExtractor g){drawTimer(g,3.2);}
    private static void drawTimer(GuiGraphicsExtractor g,double seconds){
        long step=Math.max(1,(long)Math.ceil(seconds*10));
        if(step!=lastTextStep){lastTextStep=step;timeText=String.format(Locale.ROOT,"%.1fs",step/10d);}
        int color=seconds>3.75?0xFF91E9B0:seconds>2.5?0xFFFFDF77:seconds>1.25?0xFFFFAA55:0xFFFF7777;
        var pose=g.pose();pose.pushMatrix();
        try{
            pose.translate(left(g.guiWidth()),top(g.guiHeight()));pose.scale((float)settings.scale,(float)settings.scale);
            var font=Minecraft.getInstance().font;g.text(font,"Fire Veil:",0,2,0xFF69DCEC,true);g.text(font,timeText,font.width("Fire Veil: "),2,color,true);
        }finally{pose.popMatrix();}
    }
    static void openEditor(){HudStudio.open(model(),DmHome.Category.COMBAT);}
    static HudStudio.Model model(){return new HudStudio.Model(){
        public String title(){return "Fire Veil timer";}
        public String subtitle(){return "Plain text · drag to move · scroll to resize";}
        public int[] bounds(int w,int h){return new int[]{left(w),top(h),(int)Math.ceil(hudWidth()*settings.scale),(int)Math.ceil(HUD_H*settings.scale)};}
        public void moveTo(double l,double t,int w,int h){settings.centered=false;settings.x=Math.clamp(l,0,Math.max(0,w-hudWidth()*settings.scale))/Math.max(1,w);settings.y=Math.clamp(t,0,Math.max(0,h-HUD_H*settings.scale))/Math.max(1,h);}
        public double scale(){return settings.scale;}
        public void scale(double v){settings.scale=finite(v,.8,.5,3);}
        public boolean centerX(){return settings.centered;}
        public void centerX(boolean on,int w,int h){settings.x=left(w)/(double)Math.max(1,w);settings.centered=on;}
        public void reset(){settings.x=.5;settings.y=.61;settings.scale=.8;settings.centered=true;}
        public void draw(GuiGraphicsExtractor g){preview(g);}
        public void save(){FireVeil.save();}
        public java.util.function.BooleanSupplier enabled(){return FireVeil::enabled;}
        public Runnable toggle(){return FireVeil::toggle;}
        public void controls(DmStudio.Form f,HudStudio page){f.link("Display options","Circle, wall, colour and particle cleanup",null,()->page.open(FireVeil::options));}
        public String note(){return "Five-second active-duration estimate. No panel or background; hides when the veil expires.";}
    };}
    static void open(){DmStudio.show(FireVeil::options);}
    private static FormPage options(){return new FormPage("Fire Veil display","IQ-style 3.5-block circle or one-block-high wall.",DmHome.Category.COMBAT,(p,w,i)->{
        w.button("Move & resize timer",DmUi.Kind.PRIMARY,()->p.open(()->HudStudio.placement(model(),DmHome.Category.COMBAT)));
        w.choice("Display",java.util.List.of(Shape.values()),()->settings.shape,v->{settings.shape=v;save();},v->v.title);
        w.toggle("Timer HUD","Small plain-text remaining duration.",()->settings.timer,()->{settings.timer=!settings.timer;save();});
        w.link("Display colour",null,()->DmUi.hex(settings.color),()->ColorPage.open(p,"Fire Veil colour",settings.color,"Fire Veil",rgb->{settings.color=rgb;save();}));
        w.slider("Opacity",.05,1,.01,()->settings.opacity,v->{settings.opacity=v;save();},v->Math.round(v*100)+"%");
        w.slider("Line width",1,5,.1,()->settings.width,v->{settings.width=v;save();},v->String.format(Locale.ROOT,"%.1f",v));
        w.toggle("Through walls",null,()->settings.throughWalls,()->{settings.throughWalls=!settings.throughWalls;save();});
        w.toggle("Hide nearby veil flames","Only matching Fire Veil particles near you while tracked; timer-only mode keeps particles.",()->settings.hideFlames,()->{settings.hideFlames=!settings.hideFlames;save();});
        i.button("Preview for 5 seconds",DmUi.Kind.PRIMARY,()->{sync();previewUntil=System.nanoTime()+5_000_000_000L;Minecraft.getInstance().gui.setScreen(null);});
        i.note("Your own named ability message confirms a cast. Matching nearby veil flames can confirm a recent wand use. Right-click alone doesn't start the timer.");
        i.note("Active duration is a five-second estimate, not a TPS measurement. No scans or automatic casts.");
    }).feature(FireVeil::enabled,FireVeil::toggle);}
    private static void save(){
        settings.sanitize();try{Files.createDirectories(file().getParent());var tmp=file().resolveSibling("dm-fire-veil.json.tmp");Files.writeString(tmp,JSON.toJson(settings));Files.move(tmp,file(),StandardCopyOption.REPLACE_EXISTING);}
        catch(Exception e){DmChat.send("Could not save Fire Veil settings.");}
    }
}
