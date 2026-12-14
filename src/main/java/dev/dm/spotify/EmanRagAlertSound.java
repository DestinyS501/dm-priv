package dev.dm.spotify;

import java.io.BufferedInputStream;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;
import javax.sound.sampled.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/** Cached original two-tone chime; device/file work never runs on the game thread. */
final class EmanRagAlertSound {
    private static final ExecutorService worker=Executors.newSingleThreadExecutor(r->{var t=new Thread(r,"DM Rag alert");t.setDaemon(true);return t;});
    private static final AtomicLong revision=new AtomicLong();
    private static Clip clip;
    private static SimpleSoundInstance game;
    static double volume(double value){return EmanSkipState.finite(value,.7,0,1);}
    static void play(double value,boolean independent){
        double gain=volume(value);if(gain<=0||worker.isShutdown())return;
        long ticket=revision.incrementAndGet();
        if(!independent){game(gain);return;}
        worker.execute(()->{
            if(ticket!=revision.get())return;
            try{
                if(clip==null){
                    try(var bytes=EmanRagAlertSound.class.getResourceAsStream("/assets/spotify_dm/sounds/rag_ready.wav")){
                        if(bytes==null)throw new IllegalStateException("Missing Rag chime");
                        try(var audio=AudioSystem.getAudioInputStream(new BufferedInputStream(bytes))){
                            var opened=AudioSystem.getClip();try{opened.open(audio);}catch(Exception e){opened.close();throw e;}clip=opened;
                        }
                    }
                }
                if(ticket!=revision.get())return;
                if(!clip.isControlSupported(FloatControl.Type.MASTER_GAIN))throw new IllegalStateException("Independent gain unavailable");
                var control=(FloatControl)clip.getControl(FloatControl.Type.MASTER_GAIN);
                control.setValue((float)Math.clamp(20*Math.log10(gain),control.getMinimum(),control.getMaximum()));
                clip.stop();clip.setFramePosition(0);clip.start();
            }catch(Exception|LinkageError failure){Minecraft.getInstance().execute(()->{if(ticket==revision.get())game(gain);});}
        });
    }
    private static void game(double gain){
        var mc=Minecraft.getInstance();if(game!=null)mc.getSoundManager().stop(game);
        game=SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL.value(),1.5f,(float)gain);mc.getSoundManager().play(game);
    }
    static void stop(){
        revision.incrementAndGet();var mc=Minecraft.getInstance();if(game!=null&&mc!=null){mc.getSoundManager().stop(game);game=null;}
        if(!worker.isShutdown())worker.execute(()->{if(clip!=null)clip.stop();});
    }
    static void close(){stop();if(!worker.isShutdown()){worker.execute(()->{if(clip!=null){clip.close();clip=null;}});worker.shutdown();}}
}
