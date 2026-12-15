package dev.dm.spotify;

import java.nio.file.*;
import javax.sound.sampled.*;

final class RareDropChecks {
    private static int checks;
    private static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    static int run(){
        var gate=new RareDropGate();long sec=1_000_000_000L;
        check(!gate.accept(null,0)&&!gate.accept("",0),"missing item never alerts");
        check(gate.accept("JUDGEMENT_CORE",sec),"first pickup alerts");
        check(!gate.accept("JUDGEMENT_CORE",sec+100_000_000),"second tracker for one pickup is deduplicated");
        check(gate.accept("WARDEN_HEART",sec+100_000_000),"different pickup remains independent");
        check(!gate.accept("JUDGEMENT_CORE",sec+749_999_999),"duplicates never extend their original suppression window");
        check(gate.accept("JUDGEMENT_CORE",sec+750_000_000),"later legitimate pickup can alert again");
        gate.clear();check(gate.accept("JUDGEMENT_CORE",sec),"disconnect/reset clears suppression");
        boolean distinct=true;for(int n=0;n<40;n++)distinct&=gate.accept("ITEM_"+n,sec+n);
        check(distinct,"bounded cache accepts distinct pickups");
        check(gate.accept("JUDGEMENT_CORE",sec+10),"old entries are evicted");
        var settings=new RareDropSounds.Settings();settings.audioFile="../private.wav";settings.volume=Double.NaN;settings.sanitize();
        check(settings.audioFile.isEmpty()&&Double.isFinite(settings.volume),"invalid saved paths and gain are sanitized");
        var saved=new com.google.gson.Gson().fromJson("{\"enabled\":false,\"independent\":false,\"volume\":0.37,\"audioFile\":\"My song.wav\"}",RareDropSounds.Settings.class);saved.sanitize();
        check(!saved.enabled&&!saved.independent&&saved.volume==.37&&saved.audioFile.equals("My song.wav"),"custom audio preferences survive loading");
        Path temp=null;
        try{
            temp=Files.createTempDirectory("dm-drop-audio-check-");
            Path source=temp.resolve("test.wav"),destination=temp.resolve("sounds");
            var format=new AudioFormat(8000,16,1,true,false);
            try(var audio=new AudioInputStream(new java.io.ByteArrayInputStream(new byte[8000*2*7]),format,8000*7)){
                AudioSystem.write(audio,AudioFileFormat.Type.WAVE,source.toFile());
            }
            long original=Files.size(source);
            String name=WispAudioFiles.importFile(source,destination);
            try(var audio=AudioSystem.getAudioInputStream(destination.resolve(name).toFile())){
                check(audio.getFrameLength()==8000*5,"import caps a seven-second source to five seconds");
            }
            check(Files.size(source)==original,"import leaves original media unchanged");
            String second=WispAudioFiles.importFile(source,destination);
            check(!second.equals(name)&&Files.exists(destination.resolve(name)),"re-import does not overwrite another sound");
            check(WispAudioFiles.files(destination).size()==2,"dedicated sound folder lists imported files");
            try{WispAudioFiles.importFile(temp.resolve("missing.wav"),destination);throw new AssertionError("missing file accepted");}
            catch(java.io.IOException expected){checks++;}
        }catch(Exception e){throw new AssertionError("headless audio import checks",e);}
        finally{if(temp!=null)try(var paths=Files.walk(temp)){for(var p:paths.sorted(java.util.Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}catch(Exception ignored){}}
        return checks;
    }
}
