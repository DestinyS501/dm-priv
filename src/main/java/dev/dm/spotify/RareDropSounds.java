package dev.dm.spotify;

import com.google.gson.GsonBuilder;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import java.nio.file.*;
import java.util.*;

/** Local custom audio for actual SkyHanni tracker alerts. Does not replace SkyHanni or NoPo. */
public final class RareDropSounds {
    static final class Settings {
        boolean enabled=true,independent=true;
        double volume=.8;
        String audioFile="";
        void sanitize(){volume=WispLanternSound.volume(volume);audioFile=WispAudioFiles.selected(audioFile);}
    }
    private static Settings settings=new Settings();
    private static final com.google.gson.Gson JSON=new GsonBuilder().setPrettyPrinting().create();
    private static final RareDropGate gate=new RareDropGate();
    private static String importPath="",status="Choose or import an audio file to enable playback.";
    static Path folder(){return FabricLoader.getInstance().getConfigDir().resolve("dm-drop-sounds");}
    private static Path file(){return FabricLoader.getInstance().getConfigDir().resolve("dm-drop-sounds.json");}
    static boolean enabled(){return settings.enabled;}
    static void toggle(){settings.enabled=!settings.enabled;gate.clear();RareDropAudio.stop();save();}
    static void initialize(){
        try{if(Files.exists(file())){var loaded=JSON.fromJson(Files.readString(file()),Settings.class);if(loaded!=null)settings=loaded;}}catch(Exception ignored){}
        settings.sanitize();
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc->RareDropAudio.close());
        ClientPlayConnectionEvents.DISCONNECT.register((handler,mc)->{gate.clear();RareDropAudio.stop();});
    }
    public static void detected(String internalName){
        var mc=Minecraft.getInstance();
        if(!mc.isSameThread()){mc.execute(()->detected(internalName));return;}
        if(!settings.enabled||settings.audioFile.isEmpty()||mc.level==null||mc.player==null)return;
        if(gate.accept(internalName,System.nanoTime()))RareDropAudio.play(settings.audioFile,settings.volume,settings.independent);
    }
    private static void save(){
        settings.sanitize();
        try{Files.createDirectories(file().getParent());Path temp=file().resolveSibling("dm-drop-sounds.json.tmp");Files.writeString(temp,JSON.toJson(settings));Files.move(temp,file(),StandardCopyOption.REPLACE_EXISTING);}
        catch(Exception e){DmChat.send("Could not save rare-drop sound settings.");}
    }
    private static void importAudio(Path source,FormPage page){
        status="Importing audio…";page.refresh();
        RareDropAudio.importFile(source,name->{settings.audioFile=name;RareDropAudio.stop();save();status="Imported "+name+". Preview to listen.";if(Minecraft.getInstance().gui.screen()==page)page.refresh();},error->{status=error;if(Minecraft.getInstance().gui.screen()==page)page.refresh();});
    }
    static void open(){FormPage.show(RareDropSounds::page);}
    private static FormPage page(){return new FormPage("Rare drop sounds","SkyHanni rare-drop tracker alerts, with your own audio.",DmHome.Category.SLAYER,(p,w,i)->{
        w.header("Playback");
        w.toggle("Enabled",null,RareDropSounds::enabled,RareDropSounds::toggle);
        var choices=new ArrayList<String>();choices.add("");choices.addAll(WispAudioFiles.files(folder()));if(!choices.contains(settings.audioFile))choices.add(settings.audioFile);
        w.choice("Selected audio",choices,()->settings.audioFile,v->{settings.audioFile=v;gate.clear();RareDropAudio.stop();save();},v->v.isEmpty()?"None — choose a file":v);
        w.slider("Volume",0,1,.01,()->settings.volume,v->{settings.volume=v;RareDropAudio.stop();save();},v->Math.round(v*100)+"%");
        w.toggle("Independent volume","Uses this volume even when Minecraft is quiet; respects system mute and volume.",()->settings.independent,()->{settings.independent=!settings.independent;RareDropAudio.stop();save();});
        w.buttons("Preview sound",DmUi.Kind.SECONDARY,()->RareDropAudio.play(settings.audioFile,settings.volume,settings.independent),"Stop sound",DmUi.Kind.SECONDARY,RareDropAudio::stop);
        w.header("Import audio");
        w.field("File path",()->importPath,2048,s->true,s->importPath=s);
        w.button("Import file",DmUi.Kind.PRIMARY,()->{try{String path=importPath.strip();if(path.startsWith("\"")&&path.endsWith("\"")&&path.length()>1)path=path.substring(1,path.length()-1);if(path.startsWith("~/"))path=System.getProperty("user.home")+path.substring(1);importAudio(Path.of(path),p);}catch(Exception e){status="Enter a valid audio file path.";p.refresh();}});
        w.buttons("Open sounds folder",DmUi.Kind.SECONDARY,()->{try{Files.createDirectories(folder());org.lwjgl.sdl.SDLMisc.SDL_OpenURL(folder().toUri().toString());}catch(Exception e){DmChat.send("Could not open the sounds folder.");}},"Reload files",DmUi.Kind.SECONDARY,p::refresh);
        w.note("Drop a file onto this page, or paste its path. WAV, OGG and AIFF; MP3/M4A on macOS. Imports keep the first 5 seconds, up to 20 MB. Original files stay unchanged.");
        i.header("Status");i.note(status);
        i.note(FabricLoader.getInstance().isModLoaded("skyhanni")?"SkyHanni is installed. Uses its tracker rare-drop titles and minimum-value setting.":"SkyHanni is not installed. Preview works; automatic rare-drop playback needs SkyHanni.");
        i.note("Repeated tracker notifications for one pickup play once. NoPo's animation and the RNG 70% image remain unchanged. Custom audio stays local and is not included in exported jars.");
    }){@Override public void onFilesDrop(List<Path> paths){if(!paths.isEmpty())importAudio(paths.getFirst(),this);}};}
}
