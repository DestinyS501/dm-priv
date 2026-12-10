package dev.dm.spotify;

import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import java.nio.file.*;
import java.util.Locale;

/** DM-owned edge overlay, passively triggered when RFU displays its rare-creature alert. */
public final class RareSeaPulse {
    static final class Settings {
        boolean enabled=false;
        double duration=1,brightness=1,width=1;
        void sanitize(){duration=RareCatchPulse.finite(duration,1,.4,2.5);brightness=RareCatchPulse.finite(brightness,1,.15,1);width=RareCatchPulse.finite(width,1,.4,1.6);}
    }
    private static Settings settings=new Settings();
    private static final com.google.gson.Gson JSON=new GsonBuilder().setPrettyPrinting().create();
    static final RareCatchPulse pulse=new RareCatchPulse();
    private static final Identifier[][] textures=new Identifier[2][4];
    private static boolean ready;
    private static Object world;
    static boolean enabled(){return settings.enabled;}
    static void toggle(){settings.enabled=!settings.enabled;clear();save();}
    static Path file(){return FabricLoader.getInstance().getConfigDir().resolve("dm-rare-sea-pulse.json");}
    static void initialize(){
        try{if(Files.exists(file())){var loaded=JSON.fromJson(Files.readString(file()),Settings.class);if(loaded!=null)settings=loaded;}}catch(Exception ignored){}
        settings.sanitize();
        ClientLifecycleEvents.CLIENT_STARTED.register(mc->prepareTextures());
        ClientPlayConnectionEvents.DISCONNECT.register((h,mc)->clear());
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("spotify_dm","rare_sea_pulse"),(g,d)->{
            var mc=Minecraft.getInstance();if(world!=mc.level){world=mc.level;pulse.clear();}
            long now=System.nanoTime();if(!ready||mc.player==null||mc.gui.hud.isHidden()||mc.gui.screen()!=null||!pulse.active(now))return;
            draw(g,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),pulse.opacity(now)*settings.brightness,pulse.liquid());
        });
    }
    static void trigger(RareCatchPulse.Liquid liquid,boolean preview){
        if(!settings.enabled&&!preview)return;
        var mc=Minecraft.getInstance();if(mc.level==null)return;
        world=mc.level;pulse.start(System.nanoTime(),settings.duration,liquid);
    }
    static void clear(){pulse.clear();world=null;RfuRareBridge.clear();}
    static void preview(RareCatchPulse.Liquid liquid){
        Minecraft.getInstance().gui.setScreen(null);
        if(!RfuRareBridge.preview(liquid==RareCatchPulse.Liquid.LAVA?"Lord Jawbus":"Yeti",liquid==RareCatchPulse.Liquid.LAVA?"§d":"§6"))trigger(liquid,true);
    }
    private static void prepareTextures(){
        var mc=Minecraft.getInstance();
        for(var liquid:RareCatchPulse.Liquid.values())for(int edge=0;edge<4;edge++){
            boolean horizontal=edge<2,reverse=(edge&1)==1;
            var image=new NativeImage(horizontal?256:1,horizontal?1:256,false);
            for(int n=0;n<256;n++)image.setPixel(horizontal?n:0,horizontal?0:n,RareCatchPulse.pixel((reverse?255-n:n)/255.,liquid));
            var id=Identifier.fromNamespaceAndPath("spotify_dm","rare_pulse_"+liquid.name().toLowerCase(Locale.ROOT)+"_"+edge);
            mc.getTextureManager().register(id,new SmoothTexture(image));textures[liquid.ordinal()][edge]=id;
        }
        ready=true;
    }
    private static void draw(GuiGraphicsExtractor g,int w,int h,double opacity,RareCatchPulse.Liquid liquid){
        int side=RareCatchPulse.sideDepth(w,settings.width),vertical=RareCatchPulse.verticalDepth(h,settings.width);
        int tint=((int)Math.round(opacity*.96*255)<<24)|0xFFFFFF;
        var t=textures[liquid.ordinal()];
        blit(g,t[0],0,0,side,h,256,1,tint);blit(g,t[1],w-side,0,side,h,256,1,tint);
        blit(g,t[2],0,0,w,vertical,1,256,tint);blit(g,t[3],0,h-vertical,w,vertical,1,256,tint);
        int core=((int)Math.round(opacity*255)<<24)|(liquid==RareCatchPulse.Liquid.LAVA?0xFFF1CF:0xCAFFFF);
        g.fill(0,0,2,h,core);g.fill(w-2,0,w,h,core);g.fill(0,0,w,2,core);g.fill(0,h-2,w,h,core);
    }
    private static void blit(GuiGraphicsExtractor g,Identifier id,int x,int y,int w,int h,int tw,int th,int tint){g.blit(RenderPipelines.GUI_TEXTURED,id,x,y,0,0,w,h,tw,th,tw,th,tint);}
    private static final class SmoothTexture extends DynamicTexture {
        SmoothTexture(NativeImage image){super(()->"DM rare catch pulse",image);sampler=RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);}
    }
    static void open(){DmStudio.show(()->new FormPage("Rare sea-creature pulse","A narrow neon pulse around the screen edges. Your centre stays clear.",DmHome.Category.FISHING,(p,w,i)->{
        w.slider("Duration",.4,2.5,.05,()->settings.duration,v->{settings.duration=v;save();},v->String.format(Locale.ROOT,"%.2f s",v));
        w.slider("Brightness",.15,1,.01,()->settings.brightness,v->{settings.brightness=v;save();},v->Math.round(v*100)+"%");
        w.slider("Edge width",.4,1.6,.01,()->settings.width,v->{settings.width=v;save();},v->Math.round(v*100)+"%");
        i.button("Preview water",DmUi.Kind.PRIMARY,()->preview(RareCatchPulse.Liquid.WATER));
        i.button("Preview lava",DmUi.Kind.SECONDARY,()->preview(RareCatchPulse.Liquid.LAVA));
        i.note(RfuRareBridge.installed()?"Triggered by RFU's rare sea-creature title. Enable rare alerts in RFU too. Its title and sound stay unchanged.":"RFU is not installed. Previews work; automatic rare alerts need RFU.");
        i.note("One smooth pulse, no flashing or extra sound. Water is cyan; lava is orange. Unknown creatures use cyan.");
    }).feature(RareSeaPulse::enabled,RareSeaPulse::toggle));}
    private static void save(){settings.sanitize();try{Files.createDirectories(file().getParent());var tmp=file().resolveSibling("dm-rare-sea-pulse.json.tmp");Files.writeString(tmp,JSON.toJson(settings));Files.move(tmp,file(),StandardCopyOption.REPLACE_EXISTING);}catch(Exception e){DmChat.send("Could not save rare pulse settings.");}}
}
