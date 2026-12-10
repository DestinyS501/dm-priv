package dev.dm.spotify;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import javax.sound.sampled.*;
import java.io.BufferedInputStream;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

/** One cached local impact. Audio-device work stays off the game thread. */
final class WispLanternSound {
    private static SimpleSoundInstance current;
    private static final ExecutorService worker=Executors.newSingleThreadExecutor(r->{var t=new Thread(r,"DM lantern sound");t.setDaemon(true);return t;});
    private static final AtomicLong revision=new AtomicLong();
    private static volatile Clip clip;
    private static String clipName="";
    private static final java.util.concurrent.atomic.AtomicBoolean importing=new java.util.concurrent.atomic.AtomicBoolean();
    private static volatile String backend="idle";
    static double volume(double value){return Double.isFinite(value)?Math.clamp(value,0,1):1;}
    static Identifier id(){return Identifier.fromNamespaceAndPath("spotify_dm","lantern_bonk");}
    static SimpleSoundInstance instance(double value){return new SimpleSoundInstance(id(),SoundSource.MASTER,(float)volume(value),1,SoundInstance.createUnseededRandom(),false,0,SoundInstance.Attenuation.NONE,0,0,0,true);}
    static String backend(){return backend;}
    static boolean play(double value,boolean independent){return play(value,independent,"");}
    static boolean play(double value,boolean independent,String selected){
        stop();
        if(volume(value)<=0||worker.isShutdown())return false;
        var mc=Minecraft.getInstance();if(mc==null||mc.getSoundManager()==null)return false;
        long ticket=revision.get();String custom=WispAudioFiles.selected(selected);
        if(!independent&&custom.isEmpty()){game(volume(value));return true;}
        double gain=volume(value)*(independent?1:mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).get());
        if(gain<=0)return false;
        backend="queued";
        worker.execute(()->{
            if(ticket!=revision.get())return;
            try{
                if(clip==null||!clipName.equals(custom)){
                    if(clip!=null){clip.close();clip=null;}
                    if(!custom.isEmpty()){
                        try(var input=WispAudioFiles.decode(WispAudioFiles.folder().resolve(custom))){
                            var opened=AudioSystem.getClip();try{opened.open(input);}catch(Exception e){opened.close();throw e;}clip=opened;
                        }
                    }else try(var bytes=WispLanternSound.class.getResourceAsStream("/assets/spotify_dm/sounds/lantern_bonk.wav")){
                        if(bytes==null)throw new IllegalStateException("Missing lantern audio");
                        try(var input=AudioSystem.getAudioInputStream(new BufferedInputStream(bytes))){
                            var opened=AudioSystem.getClip();try{opened.open(input);}catch(Exception e){opened.close();throw e;}clip=opened;
                        }
                    }
                    clipName=custom;
                }
                if(ticket!=revision.get())return;
                var control=(FloatControl)clip.getControl(FloatControl.Type.MASTER_GAIN);
                control.setValue((float)Math.clamp(20*Math.log10(gain),control.getMinimum(),control.getMaximum()));
                clip.stop();clip.setFramePosition(0);clip.start();backend="independent";
            }catch(Exception|LinkageError failure){
                // On a runtime without a Java audio device, keep the ordinary game-sound fallback.
                mc.execute(()->{if(ticket==revision.get()){game(volume(value));if(!custom.isEmpty())DmChat.send("Could not play custom lantern audio; using Bonk. Check the selected file.");}});
            }
        });
        return true;
    }
    static void importFile(java.nio.file.Path source,java.util.function.Consumer<String> done,java.util.function.Consumer<String> error){
        if(worker.isShutdown()||!importing.compareAndSet(false,true)){error.accept("An audio import is already running.");return;}
        worker.execute(()->{
            String name=null,message=null;
            try{name=WispAudioFiles.importFile(source);}catch(Exception e){message=e.getMessage()==null?"Could not import audio.":e.getMessage();}
            importing.set(false);String result=name,problem=message;
            Minecraft.getInstance().execute(()->{if(result!=null)done.accept(result);else error.accept(problem);});
        });
    }
    private static void game(double gain){
        current=instance(gain);Minecraft.getInstance().getSoundManager().play(current);backend="game";
    }
    static void stop(){
        revision.incrementAndGet();
        backend="idle";
        if(current!=null){var mc=Minecraft.getInstance();if(mc!=null&&mc.getSoundManager()!=null)mc.getSoundManager().stop(current);current=null;}
        if(clip!=null&&!worker.isShutdown())worker.execute(()->{if(clip!=null)clip.stop();});
    }
    static void close(){
        stop();if(!worker.isShutdown()){worker.execute(()->{if(clip!=null){clip.close();clip=null;}});worker.shutdown();}
    }
}
