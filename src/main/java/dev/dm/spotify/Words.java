package dev.dm.spotify;

import com.google.gson.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.*;
import net.minecraft.util.FormattedCharSequence;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;

/** Visual words are local render preferences; no messages, item data or commands are rewritten. */
public final class Words {
    static final class Settings {
        boolean enabled=false,importedSkyHanni=false;
        List<WordRule> rules=new ArrayList<>();
        void sanitize(){if(rules==null)rules=new ArrayList<>();var ids=new HashSet<String>();rules=new ArrayList<>(rules.stream().filter(Objects::nonNull).peek(WordRule::sanitize).filter(r->ids.add(r.id)).limit(WordEngine.MAX_RULES).toList());}
    }
    private static final Gson JSON=new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static Settings settings=new Settings();
    private static volatile WordEngine engine=new WordEngine(List.of());
    private static volatile long revision;
    private static volatile boolean initialized,runtimeEnabled;
    private static final ThreadLocal<Integer> muted=ThreadLocal.withInitial(()->0);
    private static final ExecutorService disk=Executors.newSingleThreadExecutor(r->{var t=new Thread(r,"DM words settings");t.setDaemon(true);return t;});
    private static Path file;private static volatile String status="";private static volatile boolean preserveUnreadable;
    private Words(){}
    static boolean enabled(){return settings.enabled;}
    public static long revision(){return revision;}
    public static long cacheRevision(){return (revision<<1)|(muted.get()>0?1:0);}
    public static boolean ownsExternal(){return initialized&&runtimeEnabled;}
    public static boolean active(){if(!ownsExternal()||engine.empty()||muted.get()!=0)return false;var mc=Minecraft.getInstance();return mc==null||mc.gui==null||!WordsPages.contains(mc.gui.screen());}
    public static void mute(){muted.set(muted.get()+1);}
    public static void unmute(){int n=muted.get();if(n<=1)muted.remove();else muted.set(n-1);}
    public static <T> T without(Supplier<T> task){mute();try{return task.get();}finally{unmute();}}
    public static FormattedText text(FormattedText input){return text(input,Style.EMPTY);}
    public static FormattedText text(FormattedText input,Style style){return active()?engine.text(input,style):input;}
    public static FormattedText mark(FormattedText line,FormattedText parent){return WordEngine.mark(line,parent);}
    public static FormattedCharSequence ordered(FormattedText input,Function<FormattedText,FormattedCharSequence> order){if(!active()&&!(input instanceof WordEngine.DisplayText))return order.apply(input);return WordEngine.ordered(text(input),order);}
    public static FormattedCharSequence sequence(FormattedCharSequence input){return active()?engine.sequence(input):input;}
    static List<WordRule> rules(){return settings.rules.stream().map(WordRule::copy).toList();}
    static String status(){return status;}
    static void toggle(){settings.enabled=!settings.enabled;changed();}
    static boolean put(WordRule draft){
        draft=draft.copy();draft.sanitize();if(draft.find.isEmpty()){status="Enter the word or phrase to find.";return false;}
        for(int i=0;i<settings.rules.size();i++)if(settings.rules.get(i).id.equals(draft.id)){settings.rules.set(i,draft);changed();return true;}
        if(settings.rules.size()>=WordEngine.MAX_RULES){status="The 128-rule limit is reached.";return false;}
        if(settings.rules.isEmpty())settings.enabled=true;settings.rules.add(draft);changed();return true;
    }
    static void remove(String id){settings.rules.removeIf(r->r.id.equals(id));changed();}
    static void toggleRule(String id){for(var r:settings.rules)if(r.id.equals(id)){r.enabled=!r.enabled;changed();return;}}
    private static void changed(){settings.sanitize();engine=new WordEngine(settings.rules);runtimeEnabled=settings.enabled;revision++;save();var mc=Minecraft.getInstance();if(mc!=null&&mc.gui!=null&&mc.gui.hud!=null)mc.gui.hud.getChat().rescaleChat();}
    static int importSkyHanni(){
        try{
            var path=FabricLoader.getInstance().getConfigDir().resolve("skyhanni/visual_words.json");
            if(!Files.isRegularFile(path)||Files.size(path)>1_000_000){status="No readable SkyHanni visual_words.json found.";return 0;}
            var imported=WordImport.parse(Files.readString(path));int count=WordImport.merge(settings.rules,imported.rules());settings.importedSkyHanni=true;if(count>0)settings.enabled=true;status=count==0?"No new SkyHanni rules to import.":"Imported "+count+" SkyHanni rules.";if(imported.skipped()>0)status+=" Skipped "+imported.skipped()+" invalid, oversized or colour-qualified finds.";changed();return count;
        }catch(Exception e){status="The SkyHanni word file could not be imported. Your existing rules are unchanged.";return 0;}
    }
    static void initialize(){
        file=FabricLoader.getInstance().getConfigDir().resolve("dm-words.json");boolean exists=Files.exists(file);
        try{if(exists){if(Files.size(file)>1_000_000)throw new java.io.IOException("Settings are oversized");var read=JSON.fromJson(Files.readString(file),Settings.class);if(read==null)throw new java.io.IOException("Empty word settings");settings=read;}}catch(Exception e){preserveUnreadable=true;status="Word settings could not be read. They will be backed up before you save changes.";}
        settings.sanitize();engine=new WordEngine(settings.rules);runtimeEnabled=settings.enabled;initialized=true;revision++;
        if(!exists)importSkyHanni();
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc->{disk.shutdown();try{disk.awaitTermination(2,TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}});
    }
    private static void save(){
        if(file==null||disk.isShutdown())return;String body=JSON.toJson(settings);
        disk.execute(()->{try{writeSettings(file,body,preserveUnreadable);preserveUnreadable=false;}catch(Exception e){status="Word settings could not be saved. Your previous file was preserved.";System.getLogger("DM words").log(System.Logger.Level.WARNING,"Could not save visual word settings");}});
    }
    static void writeSettings(Path path,String body,boolean preserve)throws java.io.IOException{
        Files.createDirectories(path.getParent());
        if(preserve&&Files.exists(path)){
            var backup=path.resolveSibling(path.getFileName()+".bad-"+System.currentTimeMillis());
            Files.move(path,backup); // If backup fails, do not overwrite the unreadable original.
        }
        var tmp=path.resolveSibling(path.getFileName()+".tmp");Files.writeString(tmp,body);
        try{Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING);}
    }
    static void open(){WordsPages.open();}
}
