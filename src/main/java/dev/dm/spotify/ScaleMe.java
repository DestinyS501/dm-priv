package dev.dm.spotify;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

/** Local-player render state only: never changes the entity, attributes or packets. */
public final class ScaleMe {
    private static final Gson GSON=new GsonBuilder().setPrettyPrinting().create();
    static final class Settings {
        boolean enabled;
        double scale=1;
        boolean showName=true;
        void normalize(){scale=validScale(scale);}
    }
    private static Settings settings=new Settings();
    // Scoped around vanilla inventory render-state extraction, not around the whole screen.
    private static final ThreadLocal<Integer> inventoryPreviewDepth=ThreadLocal.withInitial(()->0);
    public static void beginInventoryPreview(){inventoryPreviewDepth.set(inventoryPreviewDepth.get()+1);}
    public static void endInventoryPreview(){
        int depth=inventoryPreviewDepth.get();
        inventoryPreviewDepth.set(Math.max(0,depth-1));
    }
    static boolean inventoryPreview(){return inventoryPreviewDepth.get()>0;}
    private ScaleMe(){}
    private static Path file(){return FabricLoader.getInstance().getConfigDir().resolve("dm-scale-me.json");}
    static void initialize(){
        try{
            if(Files.exists(file())){
                var loaded=GSON.fromJson(Files.readString(file()),Settings.class);
                if(loaded!=null){loaded.normalize();settings=loaded;}
            }
        }catch(IOException|RuntimeException ignored){ /* Leave the optional feature off on an invalid file. */ }
    }
    static double validScale(double value){return Double.isFinite(value)?Math.max(.25,Math.min(3,value)):1;}
    static boolean enabled(){return settings.enabled;}
    static void toggle(){settings.enabled=!settings.enabled;save();}
    static double scale(){return settings.scale;}
    static void scale(double value){double next=validScale(value);if(next!=settings.scale){settings.scale=next;save();}}
    static boolean showName(){return settings.showName;}
    static void showName(boolean value){if(value!=settings.showName){settings.showName=value;save();}}
    private static void save(){
        try{
            var path=file();Files.createDirectories(path.getParent());
            var temporary=path.resolveSibling(path.getFileName()+".tmp");
            Files.writeString(temporary,GSON.toJson(settings));
            Files.move(temporary,path,StandardCopyOption.REPLACE_EXISTING);
        }catch(IOException e){DmChat.send("Could not save Scale Me settings.");}
    }
    public static float factorFor(Avatar avatar){
        if(!settings.enabled||inventoryPreview())return 1;
        var mc=Minecraft.getInstance();
        return mc!=null&&mc.player!=null&&avatar==mc.player?(float)settings.scale:1;
    }
    public static boolean showOwnName(Avatar avatar){
        if(!settings.enabled||!settings.showName||inventoryPreview())return false;
        var mc=Minecraft.getInstance();
        return mc!=null&&mc.player!=null&&avatar==mc.player
            &&!mc.options.getCameraType().isFirstPerson()&&!mc.gui.hud.isHidden();
    }
    /** Vanilla re-extracts these fields each frame, so this never accumulates on reused states. */
    public static void transform(AvatarRenderState state,float factor){
        if(factor==1)return;
        state.scale*=factor;
        // Name text stays readable at its existing font size; only its head-relative anchor moves.
        if(state.nameTagAttachment!=null)state.nameTagAttachment=state.nameTagAttachment.scale(factor);
    }
    static void open(){
        FormPage.open("Scale Me","Your model and name height · visible only to you.",DmHome.Category.GENERAL,
            ScaleMe::enabled,ScaleMe::toggle,(page,work,info)->{
                work.header("Your size");
                work.slider("Model size",.25,3,.01,ScaleMe::scale,ScaleMe::scale,
                    value->String.format(Locale.ROOT,"%.0f%% (%.2f×)",value*100,value));
                work.button("Reset to 100%",DmUi.Kind.SECONDARY,()->{scale(1);page.refresh();});
                work.toggle("Always show my name","Show your name in third person.",ScaleMe::showName,
                    ()->showName(!showName()));
                info.header("Name placement");
                info.note("Your name follows the resized model, including when crouching. Its text stays the same readable size.");
                info.header("Visual only");
                info.note("Changes your third-person model on this client. The inventory preview stays fitted to its frame. Other players see your normal size. Your hitbox, reach and movement stay the same.");
            });
    }
}
