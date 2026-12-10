package dev.dm.spotify;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

/** One cached GPU image. The background queue keeps only the latest pending preparation. */
final class InventoryImageLayer {
    static final Path FOLDER=FabricLoader.getInstance().getConfigDir().resolve("dm-inventory/images");
    private static final Identifier TEXTURE=Identifier.fromNamespaceAndPath("spotify_dm","inventory_image");
    private static final ThreadPoolExecutor WORKER=new ThreadPoolExecutor(1,1,0,TimeUnit.MILLISECONDS,new ArrayBlockingQueue<>(1),r->{var t=new Thread(r,"DM inventory image");t.setDaemon(true);return t;},new ThreadPoolExecutor.DiscardOldestPolicy());
    private static final AtomicLong revision=new AtomicLong();
    private record Request(String filename,int width,int height,boolean cover){}
    private static Request requested;
    private static boolean started,stopping,ready;
    private static int textureWidth,textureHeight;
    private static String status="Choose an image.",sourceStamp="";
    private static BufferedImage source;
    static String status(){return status;}
    static void initialize(Runnable prepare){
        ClientLifecycleEvents.CLIENT_STARTED.register(mc->{started=true;prepare.run();});
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc->{stopping=true;revision.incrementAndGet();WORKER.shutdownNow();});
    }
    static void ensureFolder()throws java.io.IOException{Files.createDirectories(FOLDER);}
    static List<String> files(){
        try{ensureFolder();try(var files=Files.list(FOLDER)){return files.filter(Files::isRegularFile).map(p->p.getFileName().toString()).filter(InventoryImageBaker::supported).limit(128).sorted(String.CASE_INSENSITIVE_ORDER).toList();}}
        catch(Exception e){status="Could not open the image folder.";return List.of();}
    }
    static void prepare(String filename,int width,int height,boolean cover,boolean force){
        if(!started||stopping)return;
        var request=new Request(filename,width,height,cover);if(!force&&request.equals(requested))return;requested=request;
        long current=revision.incrementAndGet();
        if(filename.isEmpty()){ready=false;status="Choose an image.";Minecraft.getInstance().getTextureManager().release(TEXTURE);if(WORKER.getPoolSize()>0)WORKER.execute(()->{source=null;sourceStamp="";});return;}
        status="Loading image…";
        WORKER.execute(()->{
            NativeImage prepared=null;
            try{
                if(stopping||current!=revision.get())return;
                Path file=InventoryImageBaker.resolve(FOLDER,filename);String stamp=file+"|"+Files.getLastModifiedTime(file)+"|"+Files.size(file);
                if(force||source==null||!stamp.equals(sourceStamp)){var loaded=InventoryImageBaker.read(file);source=loaded;sourceStamp=stamp;}
                var baked=InventoryImageBaker.bake(source,width,height,cover);
                if(stopping||current!=revision.get())return;
                prepared=new NativeImage(baked.getWidth(),baked.getHeight(),false);
                for(int y=0;y<baked.getHeight();y++)for(int x=0;x<baked.getWidth();x++)prepared.setPixel(x,y,baked.getRGB(x,y));
                NativeImage pixels=prepared;prepared=null;
                Minecraft.getInstance().execute(()->{
                    if(stopping||current!=revision.get()){pixels.close();return;}
                    DynamicTexture texture=null;
                    try{texture=new SmoothTexture(pixels);Minecraft.getInstance().getTextureManager().register(TEXTURE,texture);textureWidth=pixels.getWidth();textureHeight=pixels.getHeight();ready=true;status="Ready: "+filename;}
                    catch(RuntimeException e){if(texture!=null)texture.close();else pixels.close();status="Could not upload image.";}
                });
            }catch(Exception e){Minecraft.getInstance().execute(()->{if(!stopping&&current==revision.get())status=ready?"Could not load image; showing previous image.":"Could not load image. Choose another PNG/JPEG.";});}
            finally{if(prepared!=null)prepared.close();}
        });
    }
    static void draw(GuiGraphicsExtractor g,int width,int height,double opacity){
        if(!ready||opacity<=0)return;
        g.blit(RenderPipelines.GUI_TEXTURED,TEXTURE,0,0,0,0,width,height,textureWidth,textureHeight,textureWidth,textureHeight,((int)Math.round(opacity*255)<<24)|0xFFFFFF);
    }
    private static final class SmoothTexture extends DynamicTexture {
        SmoothTexture(NativeImage pixels){super(()->"DM inventory image",pixels);sampler=RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);}
    }
}
