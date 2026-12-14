package dev.dm.spotify;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonInfo;
import java.nio.file.*;
import java.io.IOException;
import java.util.*;

/** Event-driven shortcuts. An indexed lookup per input, no per-frame binding scan or command queue. */
public final class CommandBindings {
    static final int MAX=128;
    static final class Settings { boolean enabled;List<CommandBinding> bindings=new ArrayList<>(); }
    private static final Gson JSON=new GsonBuilder().setPrettyPrinting().create();
    private static final CommandBinding.Engine engine=new CommandBinding.Engine();
    private static Settings settings=new Settings();
    private CommandBindings(){}
    private static Path file(){return FabricLoader.getInstance().getConfigDir().resolve("dm-command-keybinds.json");}
    static void initialize(){
        try{
            if(Files.exists(file())&&Files.size(file())<=262144){
                var loaded=JSON.fromJson(Files.readString(file()),Settings.class);
                if(loaded!=null){
                    var cleaned=new ArrayList<CommandBinding>();var ids=new HashSet<String>();
                    if(loaded.bindings!=null)for(var entry:loaded.bindings){
                        var b=normalize(entry);if(b!=null&&ids.add(b.id()))cleaned.add(b);
                        if(cleaned.size()>=MAX)break;
                    }
                    loaded.bindings=cleaned;settings=loaded;
                }
            }
        }catch(IOException|RuntimeException ignored){ /* Invalid files leave the optional module off. */ }
        engine.configure(entries());
        ClientPlayConnectionEvents.DISCONNECT.register((handler,mc)->{engine.clear();CommandIslandContext.clear();});
        ClientPlayConnectionEvents.JOIN.register((handler,sender,mc)->{engine.clear();CommandIslandContext.clear();});
        ClientTickEvents.END_CLIENT_TICK.register(mc->{if(engine.held()&&!mc.isWindowActive())engine.clear();});
    }
    private static boolean validKey(String key){
        if(key==null||key.length()>80)return false;
        try{return !InputConstants.getKey(key).equals(InputConstants.UNKNOWN);}catch(RuntimeException e){return false;}
    }
    private static CommandBinding normalize(CommandBinding b){
        if(b==null||b.where()==null||b.id()==null||b.id().length()>64||!validKey(b.key()))return null;
        String command=CommandBinding.command(b.command());if(command==null)return null;
        String name=ChatLogic.toolLabel(b.name(),48);if(name.isBlank())name=ChatLogic.toolLabel(command,48);
        return new CommandBinding(b.id(),name,command,b.key(),b.modifiers()&15,b.where(),b.hypixelOnly(),b.enabled(),b.islands());
    }
    static boolean enabled(){return settings.enabled;}
    static List<CommandBinding> entries(){return List.copyOf(settings.bindings);}
    static void toggle(){if(save(!settings.enabled,entries()))engine.clear();}
    static String put(CommandBinding draft){
        var b=normalize(draft);if(b==null)return "Enter one command and choose a key.";
        var list=new ArrayList<>(entries());int index=-1;
        for(int i=0;i<list.size();i++)if(list.get(i).id().equals(b.id()))index=i;
        if(index<0&&list.size()>=MAX)return "The list is full (128 bindings).";
        for(var other:list)if(!other.id().equals(b.id())&&other.enabled()&&b.enabled()
            &&other.key().equals(b.key())&&other.modifiers()==b.modifiers()&&(other.where().mask&b.where().mask)!=0&&CommandIsland.overlap(other.islands(),b.islands()))
            return "That combination is already assigned: "+other.name();
        if(index<0)list.add(b);else list.set(index,b);
        return save(settings.enabled,list)?null:"Could not save command keybinds.";
    }
    static void toggle(CommandBinding b){
        String error=put(new CommandBinding(b.id(),b.name(),b.command(),b.key(),b.modifiers(),b.where(),b.hypixelOnly(),!b.enabled(),b.islands()));
        if(error!=null)DmChat.send(error);
    }
    static boolean remove(String id){return save(settings.enabled,entries().stream().filter(b->!b.id().equals(id)).toList());}
    private static boolean save(boolean enabled,List<CommandBinding> entries){
        var next=new Settings();next.enabled=enabled;next.bindings=new ArrayList<>(entries);
        try{
            var p=file();Files.createDirectories(p.getParent());var temp=p.resolveSibling(p.getFileName()+".tmp");
            Files.writeString(temp,JSON.toJson(next));Files.move(temp,p,StandardCopyOption.REPLACE_EXISTING);
            settings=next;engine.configure(entries);return true;
        }catch(IOException e){DmChat.send("Could not save command keybinds.");return false;}
    }
    static boolean typing(GuiEventListener listener){
        if(listener instanceof EditBox box&&box.isFocused())return true;
        return listener instanceof ContainerEventHandler container&&container.getFocused()!=null&&typing(container.getFocused());
    }
    private static int context(Minecraft mc){
        var screen=mc.gui.screen();
        if(screen==null)return 1;
        return screen instanceof AbstractContainerScreen<?> &&!typing(screen)?2:0;
    }
    private static boolean input(long window,String key,int modifiers,int action){
        if(!settings.enabled&&!engine.held())return false;
        var mc=Minecraft.getInstance();if(mc==null||mc.gui==null||window!=mc.getWindow().handle())return false;
        var server=mc.getCurrentServer();boolean hypixel=server!=null&&ChatLogic.hypixel(server.ip);
        String island=action==1&&settings.enabled&&hypixel&&engine.needsIsland(key)?CommandIslandContext.current():"";
        var result=engine.input(key,modifiers,action,settings.enabled,mc.player!=null&&mc.getConnection()!=null&&mc.isWindowActive(),context(mc),hypixel,island);
        if(result.command()!=null){
            // Fabric routes client commands here too; server commands use the ordinary game path.
            mc.getConnection().sendCommand(result.command());
        }
        return result.consume();
    }
    public static boolean keyboard(long window,int action,KeyEvent event){return input(window,InputConstants.getKey(event).getName(),modifiers(event.modifiers()),action);}
    public static boolean mouse(long window,MouseButtonInfo event,int action){return input(window,InputConstants.Type.MOUSE.getOrCreate(event.button()).getName(),modifiers(event.modifiers()),action);}
    // Persist the existing four-bit DM format while SDL uses separate left/right modifier bits.
    static int modifiers(int nativeMask){
        return ((nativeMask&InputConstants.MOD_SHIFT)!=0?1:0)|((nativeMask&InputConstants.MOD_CONTROL)!=0?2:0)
            |((nativeMask&InputConstants.MOD_ALT)!=0?4:0)|((nativeMask&InputConstants.MOD_SUPER)!=0?8:0);
    }
    static String keyName(String key,int modifiers){
        var text=new StringBuilder();if((modifiers&2)!=0)text.append("Ctrl + ");if((modifiers&4)!=0)text.append("Alt + ");
        if((modifiers&1)!=0)text.append("Shift + ");if((modifiers&8)!=0)text.append("Cmd + ");
        if(key==null||key.isEmpty())return "Unbound";
        try{return text+InputConstants.getKey(key).getDisplayName().getString();}catch(RuntimeException e){return "Unbound";}
    }
    static void open(){DmStudio.show(CommandKeybindPage::new);}
}
