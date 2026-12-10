package dev.dm.spotify;

import com.google.gson.GsonBuilder;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.decoration.ArmorStand;
import java.nio.file.*;
import java.util.*;

/** One expiry title for the last in-range Will-o'-wisp. No repeated entity or inventory scan. */
public final class WispLantern {
    static final class Settings {
        boolean enabled=false,centered=true,subtitle=true,sound=true,independentSound=true;
        double x=.5,y=.43,scale=2,duration=3,volume=1;
        String audioFile="";
        int color=0xFFBC66;
        void sanitize(){x=valid(x,.5,0,1);y=valid(y,.43,0,1);scale=valid(scale,2,.5,4);duration=valid(duration,3,.5,10);volume=WispLanternSound.volume(volume);audioFile=WispAudioFiles.selected(audioFile);color&=0xFFFFFF;}
    }
    private static Settings settings=new Settings();
    static final WispLanternState state=new WispLanternState();
    private static final Map<Integer,ArmorStand> labels=new LinkedHashMap<>();
    private static final com.google.gson.Gson JSON=new GsonBuilder().setPrettyPrinting().create();
    private static final Component TITLE=Component.literal("Will-o'-wisp expired!");
    private static final String SUBTITLE="Place a new lantern";
    private static Object world;
    private static boolean seeded;
    private static int ticks;
    private static long alertUntil,previewUntil;
    private static Path file(){return FabricLoader.getInstance().getConfigDir().resolve("dm-wisp-lantern.json");}
    private static double valid(double n,double fallback,double lo,double hi){return Double.isFinite(n)?Math.clamp(n,lo,hi):fallback;}
    static boolean enabled(){return settings.enabled;}
    static void toggle(){settings.enabled=!settings.enabled;clear();save();}
    static void clear(){labels.clear();state.clear();seeded=false;alertUntil=previewUntil=0;WispLanternSound.stop();}
    private static void sync(){var level=Minecraft.getInstance().level;if(world!=level){world=level;clear();}}
    private static boolean mineshaft(){return SlayerContext.get().lines().stream().anyMatch(s->s.contains("Mineshaft"));}
    private static boolean nearby(ArmorStand e){var player=Minecraft.getInstance().player;return player!=null&&(mineshaft()||player.distanceToSqr(e)<=30*30);}
    public static void metadata(int id){
        var mc=Minecraft.getInstance();if(!settings.enabled||!mc.isSameThread()||mc.level==null||mc.player==null)return;
        sync();if(!SlayerContext.get().skyblock())return;
        if(!(mc.level.getEntity(id) instanceof ArmorStand e)||!e.hasCustomName()||!nearby(e))return;
        int seconds=WispLanternState.seconds(e.getCustomName().getString());
        if(seconds<0){if(labels.remove(id)!=null)state.forget(id);return;}
        if(!labels.containsKey(id)&&labels.size()>=16)return;
        labels.put(id,e);state.observe(id,seconds);
        if(seconds>0){if(alertUntil>0)WispLanternSound.stop();alertUntil=0;}
    }
    public static void time(long tick){
        if(!settings.enabled)return;
        sync();var mc=Minecraft.getInstance();var server=mc.getCurrentServer();
        if(mc.level!=null&&server!=null&&ChatLogic.hypixel(server.ip))state.time(tick);
    }
    private static void tick(){
        sync();var mc=Minecraft.getInstance();if(!settings.enabled||mc.level==null||mc.player==null)return;
        if(!SlayerContext.get().skyblock()){
            boolean tracking=seeded||!labels.isEmpty()||alertUntil>0;
            if(tracking){labels.clear();state.clear();seeded=false;alertUntil=0;if(System.nanoTime()>=previewUntil)WispLanternSound.stop();}
            return;
        }
        if(!seeded){
            seeded=true;
            for(var e:mc.level.getEntities(mc.player,mc.player.getBoundingBox().inflate(mineshaft()?128:30),e->e instanceof ArmorStand&&e.hasCustomName()))metadata(e.getId());
        }
        if(++ticks%5!=0)return;
        var inRange=new HashSet<Integer>();
        for(var it=labels.entrySet().iterator();it.hasNext();){
            var entry=it.next();var e=entry.getValue();
            boolean live=mc.level.getEntity(e.getId())==e&&!e.isRemoved()&&e.isAlive();
            // An unload far from expiry is not evidence of expiry (chunks, distance, removal, etc.).
            if(!nearby(e)||(!live&&(state.lastSeconds(entry.getKey())>3||state.settled(entry.getKey())))){
                state.forget(entry.getKey());it.remove();continue;
            }
            inRange.add(entry.getKey());
        }
        if(state.poll(inRange,System.nanoTime())){alertUntil=System.nanoTime()+(long)(settings.duration*1e9);playAlertSound();}
    }
    static boolean showing(){return System.nanoTime()<Math.max(alertUntil,previewUntil);}
    static void initialize(){
        try{if(Files.exists(file())){var s=JSON.fromJson(Files.readString(file()),Settings.class);if(s!=null)settings=s;}}catch(Exception ignored){}
        settings.sanitize();
        ClientTickEvents.END_CLIENT_TICK.register(mc->tick());
        ClientPlayConnectionEvents.DISCONNECT.register((handler,mc)->{world=null;clear();});
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc->WispLanternSound.close());
        ClientEntityEvents.ENTITY_LOAD.register((e,level)->{if(e instanceof ArmorStand)metadata(e.getId());});
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("spotify_dm","wisp_expired"),(g,d)->{
            var mc=Minecraft.getInstance();
            if(mc.player==null||mc.gui.hud.isHidden()||mc.gui.screen() instanceof DmStudio||!showing())return;
            if(System.nanoTime()>=previewUntil&&(!settings.enabled||world!=mc.level||!SlayerContext.get().skyblock()))return;
            draw(g);
        });
    }
    private static void save(){
        settings.sanitize();try{Files.createDirectories(file().getParent());var tmp=file().resolveSibling("dm-wisp-lantern.json.tmp");Files.writeString(tmp,JSON.toJson(settings));Files.move(tmp,file(),StandardCopyOption.REPLACE_EXISTING);}
        catch(Exception e){DmChat.send("Could not save lantern title settings.");}
    }
    static void preview(GuiGraphicsExtractor g){draw(g);}
    private static void playAlertSound(){if(settings.sound)WispLanternSound.play(settings.volume,settings.independentSound,settings.audioFile);}
    static void preview(){previewUntil=System.nanoTime()+(long)(settings.duration*1e9);playAlertSound();Minecraft.getInstance().gui.setScreen(null);}
    private record Bounds(int x,int y,int width,int height,double scale,int textWidth) {}
    private static Bounds bounds(int width,int height){
        var font=Minecraft.getInstance().font;
        int baseWidth=Math.max(font.width(TITLE),settings.subtitle?(int)Math.ceil(font.width(SUBTITLE)*.6):0);
        int baseHeight=font.lineHeight+(settings.subtitle?8:0);
        double scale=Math.min(settings.scale,Math.min(Math.max(1,width-12)/(double)baseWidth,Math.max(1,height-12)/(double)baseHeight));
        int w=(int)Math.ceil(baseWidth*scale),h=(int)Math.ceil(baseHeight*scale);
        int x=settings.centered?(width-w)/2:(int)Math.clamp(settings.x*width,0,Math.max(0,width-w));
        int y=(int)Math.clamp(settings.y*height,0,Math.max(0,height-h));
        return new Bounds(x,y,w,h,scale,baseWidth);
    }
    private static void draw(GuiGraphicsExtractor g){
        var b=bounds(g.guiWidth(),g.guiHeight());var pose=g.pose();var font=Minecraft.getInstance().font;
        pose.pushMatrix();try{
            pose.translate(b.x,b.y);pose.scale((float)b.scale,(float)b.scale);
            g.text(font,TITLE,(b.textWidth-font.width(TITLE))/2,0,0xFF000000|settings.color,true);
            if(settings.subtitle){pose.translate(0,font.lineHeight+2);pose.scale(.6f,.6f);g.text(font,SUBTITLE,(int)((b.textWidth/.6-font.width(SUBTITLE))/2),0,0xFFEAF3F6,true);}
        }finally{pose.popMatrix();}
    }
    private static String importPath="",audioStatus="Choose Bonk or import a local audio file.";
    private static void importAudio(Path source,FormPage page){
        audioStatus="Importing audio…";page.refresh();
        WispLanternSound.importFile(source,name->{settings.audioFile=name;WispLanternSound.stop();save();audioStatus="Imported "+name+". Preview to listen.";if(Minecraft.getInstance().gui.screen()==page)page.refresh();},error->{audioStatus=error;if(Minecraft.getInstance().gui.screen()==page)page.refresh();});
    }
    private static FormPage audioPage(){return new FormPage("Lantern alert audio","Drop a music file here, or paste its path and import.",DmHome.Category.MINING,(p,w,i)->{
        var choices=new ArrayList<String>();choices.add("");choices.addAll(WispAudioFiles.files());if(!choices.contains(settings.audioFile))choices.add(settings.audioFile);
        w.header("Sound");
        w.choice("Selected audio",choices,()->settings.audioFile,v->{settings.audioFile=v;WispLanternSound.stop();save();},v->v.isEmpty()?"Bonk (built-in)":v);
        w.button("Preview selected sound",DmUi.Kind.SECONDARY,()->WispLanternSound.play(settings.volume,settings.independentSound,settings.audioFile));
        w.header("Import music");
        w.field("File path",()->importPath,2048,s->true,s->importPath=s);
        w.button("Import file",DmUi.Kind.PRIMARY,()->{try{String path=importPath.strip();if(path.startsWith("\"")&&path.endsWith("\"")&&path.length()>1)path=path.substring(1,path.length()-1);if(path.startsWith("~/"))path=System.getProperty("user.home")+path.substring(1);importAudio(Path.of(path),p);}catch(Exception e){audioStatus="Enter a valid audio file path.";p.refresh();}});
        w.buttons("Open sounds folder",DmUi.Kind.SECONDARY,()->{try{Files.createDirectories(WispAudioFiles.folder());org.lwjgl.sdl.SDLMisc.SDL_OpenURL(WispAudioFiles.folder().toUri().toString());}catch(Exception e){DmChat.send("Could not open the sounds folder.");}},"Reload files",DmUi.Kind.SECONDARY,p::refresh);
        w.note("WAV, OGG and AIFF; MP3/M4A on macOS. Imports keep the first 5 seconds. Maximum source size: 20 MB. Your original file stays unchanged.");
        i.header("Status");i.note(audioStatus);i.note("Audio stays on your computer. Custom files are not included when exporting the DM jar. Use the same volume and mute controls as Bonk.");
    }){@Override public void onFilesDrop(java.util.List<Path> paths){if(!paths.isEmpty())importAudio(paths.getFirst(),this);}};}
    static void open(){HudStudio.open(model(),DmHome.Category.MINING);}
    static HudStudio.Model model(){return new HudStudio.Model(){
        public String title(){return "Will-o'-wisp expiry title";}
        public String subtitle(){return "SCT-style size · drag to move · scroll smoothly to resize";}
        public int[] bounds(int w,int h){var b=WispLantern.bounds(w,h);return new int[]{b.x,b.y,b.width,b.height};}
        public void moveTo(double left,double top,int w,int h){var b=WispLantern.bounds(w,h);settings.x=Math.clamp(left,0,Math.max(0,w-b.width))/Math.max(1,w);settings.y=Math.clamp(top,0,Math.max(0,h-b.height))/Math.max(1,h);}
        public double scale(){return settings.scale;}
        public void scale(double v){settings.scale=valid(v,2,.5,4);}
        public double maxScale(){return 4;}
        public boolean centerX(){return settings.centered;}
        public void centerX(boolean on,int w,int h){if(!on)settings.x=(double)WispLantern.bounds(w,h).x/Math.max(1,w);settings.centered=on;}
        public void reset(){settings.x=.5;settings.y=.43;settings.scale=2;settings.centered=true;}
        public void draw(GuiGraphicsExtractor g){WispLantern.draw(g);}
        public void save(){WispLantern.save();}
        public java.util.function.BooleanSupplier enabled(){return WispLantern::enabled;}
        public Runnable toggle(){return WispLantern::toggle;}
        public void controls(DmStudio.Form f,HudStudio page){
            f.header("Expiry reminder");
            f.toggle("Smaller instruction",null,()->settings.subtitle,()->{settings.subtitle=!settings.subtitle;save();page.refresh();});
            f.slider("Display time",.5,10,.1,()->settings.duration,v->{settings.duration=v;save();},v->String.format(Locale.ROOT,"%.1f s",v));
            f.link("Title colour",null,()->DmUi.hex(settings.color),()->ColorPage.open(page,"Lantern title colour",settings.color,"EXPIRED",rgb->{settings.color=rgb;save();}));
            f.header("Alert sound");
            f.link("Choose / import audio","Bonk or a local music file",()->settings.audioFile.isEmpty()?"Bonk":settings.audioFile,()->page.open(WispLantern::audioPage));
            f.toggle("Alert sound","Bonk or your own music, once per expiry.",()->settings.sound,()->{settings.sound=!settings.sound;if(!settings.sound)WispLanternSound.stop();save();});
            f.toggle("Independent volume","Plays at system volume, independently of Minecraft's quiet game channels.",()->settings.independentSound,()->{settings.independentSound=!settings.independentSound;WispLanternSound.stop();save();});
            f.slider("Sound volume",0,1,.01,()->settings.volume,v->{settings.volume=WispLanternSound.volume(v);if(settings.volume<=0)WispLanternSound.stop();save();},v->Math.round(v*100)+"%");
            f.button("Preview sound",DmUi.Kind.SECONDARY,()->WispLanternSound.play(settings.volume,settings.independentSound,settings.audioFile));
            f.button("Preview title + sound",DmUi.Kind.SECONDARY,WispLantern::preview);
        }
        public String note(){return "Uses the server's Will-o'-wisp countdown. Independent sound stays audible when Minecraft is quiet; the volume slider and mute toggle control it. Turn Independent volume off to follow game Master volume. No automatic placement.";}
    };}
}
