package dev.dm.spotify;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.concurrent.*;

/**
 * Album artwork for the card-style Spotify HUDs. One texture, replaced when the track's
 * artwork URL changes. Download and decode run on a single background thread that keeps only the
 * newest request; the client thread only uploads the finished 256×256 image. Only Spotify's image
 * CDN is contacted (no credentials are sent). Failures fall back to a plain tile and are not
 * retried for a minute. Rendering never decodes or resizes anything.
 */
final class SpotifyArtwork {
    private static final Identifier TEXTURE=Identifier.fromNamespaceAndPath("spotify_dm","spotify_artwork");
    private static final int SIZE=256,MAX_BYTES=2_000_000;
    private static final ThreadPoolExecutor WORKER=new ThreadPoolExecutor(1,1,0,TimeUnit.MILLISECONDS,new ArrayBlockingQueue<>(1),
        r->{var t=new Thread(r,"DM Spotify artwork");t.setDaemon(true);return t;},new ThreadPoolExecutor.DiscardOldestPolicy());
    private static final HttpClient HTTP=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NEVER).build();
    private static final ArtworkRequestState requests=new ArtworkRequestState();
    private static String loaded="";
    private static boolean ready;
    private static int[] palette=SpotifyArtworkPalette.FALLBACK;
    static int[] palette(String url){return ready(url)?palette:SpotifyArtworkPalette.FALLBACK;}
    static Identifier texture(){return TEXTURE;}
    static void initialize(){ClientLifecycleEvents.CLIENT_STOPPING.register(mc->{requests.stop();WORKER.shutdownNow();});}

    /** Cheap to call every frame: only a changed, valid URL starts work. */
    static void request(String url){
        long now=System.nanoTime();
        if(!requests.needs(url,now)||!ChatLogic.artworkUrl(url)||!requests.begin(url,now))return;
        try{WORKER.execute(()->load(url));}catch(RejectedExecutionException ignored){requests.fail(url,System.nanoTime());}
    }
    static boolean ready(String url){return ready&&url!=null&&url.equals(loaded);}

    private static void load(String url){
        NativeImage prepared=null;
        try{
            if(!requests.current(url))return;
            var response=HTTP.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10)).GET().build(),HttpResponse.BodyHandlers.ofByteArray());
            if(response.statusCode()!=200||response.body().length>MAX_BYTES)throw new java.io.IOException("Artwork unavailable");
            BufferedImage source=javax.imageio.ImageIO.read(new ByteArrayInputStream(response.body()));
            if(source==null)throw new java.io.IOException("Unreadable artwork");
            int[] colors=SpotifyArtworkPalette.sample(source);
            var scaled=new BufferedImage(SIZE,SIZE,BufferedImage.TYPE_INT_ARGB);var gr=scaled.createGraphics();
            try{gr.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);gr.setRenderingHint(RenderingHints.KEY_RENDERING,RenderingHints.VALUE_RENDER_QUALITY);
                // Centre-crop to a square, as album art is square but not guaranteed to be.
                int side=Math.min(source.getWidth(),source.getHeight()),sx=(source.getWidth()-side)/2,sy=(source.getHeight()-side)/2;
                gr.drawImage(source,0,0,SIZE,SIZE,sx,sy,sx+side,sy+side,null);}
            finally{gr.dispose();}
            if(!requests.current(url))return;
            prepared=new NativeImage(SIZE,SIZE,false);
            for(int y=0;y<SIZE;y++)for(int x=0;x<SIZE;x++)prepared.setPixel(x,y,scaled.getRGB(x,y));
            NativeImage pixels=prepared;prepared=null;
            try{Minecraft.getInstance().execute(()->{
                if(!requests.current(url)){pixels.close();return;}
                DynamicTexture texture=null;
                try{texture=new Smooth(pixels);Minecraft.getInstance().getTextureManager().register(TEXTURE,texture);palette=colors;loaded=url;ready=true;}
                catch(RuntimeException e){if(texture!=null)texture.close();else pixels.close();requests.fail(url,System.nanoTime());}
            });}catch(RuntimeException failure){pixels.close();throw failure;}
        }catch(Exception e){
            requests.fail(url,System.nanoTime());
        }finally{if(prepared!=null)prepared.close();}
    }
    /** Artwork when it is loaded for this URL, otherwise a tile in the HUD's accent colour with a note glyph. */
    static void draw(GuiGraphicsExtractor g,String url,int x,int y,int size,int accent){
        if(ready(url)){g.blit(RenderPipelines.GUI_TEXTURED,TEXTURE,x,y,0,0,size,size,SIZE,SIZE,SIZE,SIZE);return;}
        int base=0xFF000000|((accent>>16&255)/3)<<16|((accent>>8&255)/3)<<8|((accent&255)/3);
        g.fill(x,y,x+size,y+size,base);
        g.fill(x,y,x+size,y+1,0x22FFFFFF);
        var font=Minecraft.getInstance().font;
        var pose=g.pose();pose.pushMatrix();float k=Math.max(1,size/12f);pose.translate(x+size/2f,y+size/2f);pose.scale(k,k);
        g.text(font,"♪",-font.width("♪")/2,-4,0xFF000000|accent,false);pose.popMatrix();
    }
    private static final class Smooth extends DynamicTexture {
        Smooth(NativeImage pixels){super(()->"DM Spotify artwork",pixels);sampler=RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);}
    }
}
