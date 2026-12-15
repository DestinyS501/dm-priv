package dev.dm.spotify;

import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;
import javax.sound.sampled.*;
import java.nio.file.Path;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.function.Consumer;

/** Dedicated cached clip, isolated from lantern and Rag audio. All device/file work is off-thread. */
final class RareDropAudio {
    private static final ExecutorService worker=Executors.newSingleThreadExecutor(r->{var t=new Thread(r,"DM rare-drop audio");t.setDaemon(true);return t;});
    private static final AtomicLong revision=new AtomicLong();
    private static final AtomicBoolean importing=new AtomicBoolean();
    private static Clip clip;
    private static String loaded="",failed="";
    static void play(String selected,double volume,boolean independent){
        String name=WispAudioFiles.selected(selected);stop();
        var mc=Minecraft.getInstance();
        double gain=WispLanternSound.volume(volume)*(independent?1:mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).get());
        if(name.isEmpty()||gain<=0||worker.isShutdown())return;
        long ticket=revision.get();
        worker.execute(()->{
            if(ticket!=revision.get())return;
            try{
                if(clip==null||!loaded.equals(name)){
                    if(clip!=null){clip.close();clip=null;}
                    try(var input=WispAudioFiles.decode(RareDropSounds.folder().resolve(name))){
                        var opened=AudioSystem.getClip();try{opened.open(input);}catch(Exception e){opened.close();throw e;}clip=opened;
                    }
                    loaded=name;
                }
                if(ticket!=revision.get())return;
                if(!clip.isControlSupported(FloatControl.Type.MASTER_GAIN))throw new LineUnavailableException("Audio device has no gain control");
                {
                    var control=(FloatControl)clip.getControl(FloatControl.Type.MASTER_GAIN);
                    control.setValue((float)Math.clamp(20*Math.log10(gain),control.getMinimum(),control.getMaximum()));
                }
                clip.stop();clip.setFramePosition(0);clip.start();failed="";
            }catch(Exception|LinkageError e){
                if(!name.equals(failed)){
                    failed=name;
                    mc.execute(()->{if(ticket==revision.get())DmChat.send("Could not play rare-drop audio. Choose a working WAV/OGG file in DM → Tools → Rare drop sounds.");});
                }
            }
        });
    }
    static void importFile(Path source,Consumer<String> done,Consumer<String> error){
        if(worker.isShutdown()||!importing.compareAndSet(false,true)){error.accept("An audio import is already running.");return;}
        worker.execute(()->{
            String result=null,problem=null;
            try{result=WispAudioFiles.importFile(source,RareDropSounds.folder());}catch(Exception e){problem=e.getMessage()==null?"Could not import audio.":e.getMessage();}
            importing.set(false);String name=result,message=problem;
            Minecraft.getInstance().execute(()->{if(name!=null)done.accept(name);else error.accept(message);});
        });
    }
    static void stop(){revision.incrementAndGet();if(!worker.isShutdown())worker.execute(()->{if(clip!=null)clip.stop();});}
    static void close(){stop();if(!worker.isShutdown()){worker.execute(()->{if(clip!=null){clip.close();clip=null;}});worker.shutdown();}}
}
