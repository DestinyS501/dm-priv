package dev.dm.spotify;

import com.google.gson.GsonBuilder;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import java.nio.file.*;
import java.util.Locale;

public final class RagnarokHud {
    static final class Settings {
        boolean enabled=false,background=true,showReady=true,centered=true;
        double x=.5,y=.68,scale=1;
        void sanitize(){x=finite(x,.5,0,1);y=finite(y,.68,0,1);scale=finite(scale,1,.5,3);}
    }
    private static Settings settings=new Settings();
    static final RagnarokCooldown clock=new RagnarokCooldown();
    private static final int WIDTH=132,HEIGHT=24;
    private static final com.google.gson.Gson JSON=new GsonBuilder().setPrettyPrinting().create();
    private static Path file(){return FabricLoader.getInstance().getConfigDir().resolve("dm-ragnarok.json");}
    private static double finite(double v,double fallback,double lo,double hi){return Double.isFinite(v)?Math.clamp(v,lo,hi):fallback;}
    static boolean enabled(){return settings.enabled;}
    static void toggle(){settings.enabled=!settings.enabled;clock.clear();save();}
    static boolean item(ItemStack stack){
        var data=stack.get(DataComponents.CUSTOM_DATA);
        if(data==null)return false;
        var tag=data.copyTag();
        return "RAGNAROCK_AXE".equals(tag.getStringOr("id",""))||"RAGNAROCK_AXE".equals(tag.getCompoundOrEmpty("ExtraAttributes").getStringOr("id",""));
    }
    private static boolean hypixel(){var s=Minecraft.getInstance().getCurrentServer();return s!=null&&ChatLogic.hypixel(s.ip);}
    public static void message(String text,boolean overlay){
        var mc=Minecraft.getInstance();
        if(!enabled()||mc.player==null||!hypixel())return;
        clock.observe(text,overlay,item(mc.player.getMainHandItem())||item(mc.player.getOffhandItem()),System.nanoTime());
    }
    static void initialize(){
        try{if(Files.exists(file())){var s=JSON.fromJson(Files.readString(file()),Settings.class);if(s!=null)settings=s;}}catch(Exception ignored){}
        settings.sanitize();
        ClientPlayConnectionEvents.DISCONNECT.register((handler,mc)->clock.clear());
        UseItemCallback.EVENT.register((player,level,hand)->{
            if(enabled()&&player==Minecraft.getInstance().player&&hypixel()&&item(player.getItemInHand(hand)))clock.attempt(System.nanoTime());
            return InteractionResult.PASS;
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("spotify_dm","ragnarok"),(g,d)->{
            var mc=Minecraft.getInstance();
            if(!enabled()||mc.player==null||mc.gui.hud.isHidden()||mc.gui.screen()!=null||!hypixel()||!clock.known())return;
            if(!settings.showReady&&clock.remaining(System.nanoTime())<=0)return;
            draw(g,false);
        });
    }
    private static void save(){
        settings.sanitize();try{Files.createDirectories(file().getParent());var tmp=file().resolveSibling("dm-ragnarok.json.tmp");Files.writeString(tmp,JSON.toJson(settings));Files.move(tmp,file(),StandardCopyOption.REPLACE_EXISTING);}
        catch(Exception e){DmChat.send("Could not save Ragnarok timer settings.");}
    }
    static void openEditor(){HudStudio.open(model(),DmHome.Category.COMBAT);}
    static void preview(GuiGraphicsExtractor g){draw(g,true);}
    private static int left(int w){return (int)Math.clamp(settings.centered?(w-WIDTH*settings.scale)/2:settings.x*w,0,Math.max(0,w-WIDTH*settings.scale));}
    private static int top(int h){return (int)Math.clamp(settings.y*h,0,Math.max(0,h-HEIGHT*settings.scale));}
    private static void draw(GuiGraphicsExtractor g,boolean sample){
        double remaining=sample?12.4:clock.remaining(System.nanoTime());boolean ready=remaining<=0;
        int accent=ready?0xFF91E9B0:0xFF69DCEC;
        var pose=g.pose();pose.pushMatrix();
        try{
            pose.translate(left(g.guiWidth()),top(g.guiHeight()));pose.scale((float)settings.scale,(float)settings.scale);
            if(settings.background)DmUi.round(g,0,0,WIDTH,HEIGHT,0xB3161922);
            String label="Ragnarok: "+(ready?"READY":String.format(Locale.ROOT,"%.1fs",remaining));
            g.text(Minecraft.getInstance().font,label,7,5,accent);
            g.fill(7,17,WIDTH-7,19,0x665B6478);
            int filled=(int)Math.round((WIDTH-14)*(1-remaining/RagnarokCooldown.SECONDS));
            if(filled>0)g.fill(7,17,7+filled,19,accent);
        }finally{pose.popMatrix();}
    }
    static HudStudio.Model model(){return new HudStudio.Model(){
        public String title(){return "Ragnarok Axe cooldown";}
        public int[] bounds(int w,int h){return new int[]{left(w),top(h),(int)Math.ceil(WIDTH*settings.scale),(int)Math.ceil(HEIGHT*settings.scale)};}
        public void moveTo(double l,double t,int w,int h){settings.centered=false;settings.x=Math.clamp(l,0,Math.max(0,w-WIDTH*settings.scale))/Math.max(1,w);settings.y=Math.clamp(t,0,Math.max(0,h-HEIGHT*settings.scale))/Math.max(1,h);}
        public double scale(){return settings.scale;}
        public void scale(double v){settings.scale=finite(v,1,.5,3);}
        public boolean centerX(){return settings.centered;}
        public void centerX(boolean on,int w,int h){settings.x=left(w)/(double)Math.max(1,w);settings.centered=on;}
        public void reset(){settings.x=.5;settings.y=.68;settings.scale=1;settings.centered=true;}
        public void draw(GuiGraphicsExtractor g){preview(g);}
        public void save(){RagnarokHud.save();}
        public java.util.function.BooleanSupplier enabled(){return RagnarokHud::enabled;}
        public Runnable toggle(){return RagnarokHud::toggle;}
        public void controls(DmStudio.Form f,HudStudio page){
            f.toggle("Dark background",null,()->settings.background,()->{settings.background=!settings.background;save();});
            f.toggle("Show READY","Keep visible after a tracked cooldown finishes.",()->settings.showReady,()->{settings.showReady=!settings.showReady;save();});
        }
        public String note(){return "20-second estimate from your server ability cue. Hidden until the first confirmed use; right-click alone never starts it.";}
    };}
}
