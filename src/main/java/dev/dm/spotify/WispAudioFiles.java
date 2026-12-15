package dev.dm.spotify;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.sounds.JOrbisAudioStream;
import javax.sound.sampled.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Bounded, local-only audio imports. Call decoding on the audio worker, never a game tick. */
final class WispAudioFiles {
    static final int SECONDS=5;
    static final long MAX_BYTES=20L*1024*1024;
    static Path folder(){return FabricLoader.getInstance().getConfigDir().resolve("dm-lantern-sounds");}
    static String selected(String name){
        if(name==null||name.isBlank())return "";
        try{var p=Path.of(name);return !p.isAbsolute()&&p.getNameCount()==1&&!name.equals(".")&&!name.equals("..")&&!name.contains("/")&&!name.contains("\\")?name:"";}catch(InvalidPathException e){return "";}
    }
    static boolean supported(String name){return name.toLowerCase(Locale.ROOT).matches(".*\\.(wav|wave|aif|aiff|ogg|mp3|m4a)");}
    static List<String> files(){return files(folder());}
    static List<String> files(Path directory){
        try{Files.createDirectories(directory);try(var paths=Files.list(directory)){return paths.filter(p->Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)&&supported(p.getFileName().toString())).map(p->p.getFileName().toString()).sorted(String.CASE_INSENSITIVE_ORDER).limit(100).toList();}}catch(IOException e){return List.of();}
    }
    static AudioInputStream decode(Path path)throws Exception{
        if(!Files.isRegularFile(path)||Files.size(path)>MAX_BYTES)throw new IOException("Choose a regular audio file smaller than 20 MB.");
        String name=path.getFileName().toString().toLowerCase(Locale.ROOT);
        if(!supported(name))throw new IOException("Use WAV, OGG or AIFF; MP3/M4A import is also supported on macOS.");
        if(name.endsWith(".mp3")||name.endsWith(".m4a")){
            if(!System.getProperty("os.name","").toLowerCase(Locale.ROOT).contains("mac"))throw new IOException("For this system, export your music as WAV or OGG first.");
            Path converted=Files.createTempFile("dm-lantern-",".wav"),log=Files.createTempFile("dm-lantern-",".log");
            try{
                var proc=new ProcessBuilder("/usr/bin/afconvert","-f","WAVE","-d","LEI16",path.toAbsolutePath().toString(),converted.toString()).redirectErrorStream(true).redirectOutput(log.toFile()).start();
                if(!proc.waitFor(45,TimeUnit.SECONDS)){proc.destroyForcibly().waitFor();throw new IOException("Audio conversion timed out. Try WAV or OGG.");}
                if(proc.exitValue()!=0)throw new IOException("Could not decode this music file. Try WAV or OGG.");
                return pcm(converted);
            }finally{Files.deleteIfExists(converted);Files.deleteIfExists(log);}
        }
        return pcm(path);
    }
    private static AudioInputStream pcm(Path path)throws Exception{
        if(path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".ogg")){
            try(var source=new JOrbisAudioStream(Files.newInputStream(path))){
                var format=source.getFormat();validate(format);var data=source.read(bytes(format));byte[] samples=new byte[Math.min(data.remaining(),bytes(format))];data.get(samples);return memory(format,samples);
            }
        }
        try(var source=AudioSystem.getAudioInputStream(path.toFile())){
            var original=source.getFormat();validate(original);
            var format=new AudioFormat(original.getSampleRate(),16,original.getChannels(),true,false);
            try(var input=AudioSystem.getAudioInputStream(format,source)){return memory(format,input.readNBytes(bytes(format)));}
        }
    }
    private static void validate(AudioFormat f)throws IOException{if(!Float.isFinite(f.getSampleRate())||f.getSampleRate()<8000||f.getSampleRate()>192000||f.getChannels()<1||f.getChannels()>2)throw new IOException("Use mono/stereo audio between 8 and 192 kHz.");}
    private static int bytes(AudioFormat f){return (int)(f.getSampleRate()*f.getFrameSize()*SECONDS);}
    private static AudioInputStream memory(AudioFormat f,byte[] data)throws IOException{int length=data.length-data.length%f.getFrameSize();if(length==0)throw new IOException("The audio file has no playable samples.");return new AudioInputStream(new ByteArrayInputStream(data,0,length),f,length/f.getFrameSize());}
    static String importFile(Path source)throws Exception{return importFile(source,folder());}
    static String importFile(Path source,Path directory)throws Exception{
        try(var audio=decode(source)){
            Files.createDirectories(directory);String stem=source.getFileName().toString().replaceFirst("\\.[^.]+$","").replaceAll("[^\\p{L}\\p{N} _-]","_");if(stem.isBlank())stem="Custom alert";if(stem.length()>80)stem=stem.substring(0,80);
            Path destination=directory.resolve(stem+".wav");for(int n=2;Files.exists(destination);n++)destination=directory.resolve(stem+" ("+n+").wav");
            Path temp=Files.createTempFile(directory,"import-",".tmp");try{AudioSystem.write(audio,AudioFileFormat.Type.WAVE,temp.toFile());Files.move(temp,destination);}finally{Files.deleteIfExists(temp);}return destination.getFileName().toString();
        }
    }
}
