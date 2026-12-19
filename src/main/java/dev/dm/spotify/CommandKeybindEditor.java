package dev.dm.spotify;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import java.util.*;

final class CommandKeybindEditor extends DmStudio {
    private final String id;
    private final boolean existing;
    private String name,command,key,status="";
    private int modifiers;
    private boolean active=true,hypixelOnly=true,capturing;
    private CommandBinding.Where where=CommandBinding.Where.GAME;
    private final Set<String> islands=new LinkedHashSet<>();
    CommandKeybindEditor(CommandBinding b){
        super(b==null?"Add command binding":"Edit command binding",DmHome.Category.GENERAL);
        existing=b!=null;id=b==null?UUID.randomUUID().toString():b.id();
        name=b==null?"":b.name();command=b==null?"":"/"+b.command();key=b==null?"":b.key();
        if(b!=null){modifiers=b.modifiers();active=b.enabled();hypixelOnly=b.hypixelOnly();where=b.where();islands.addAll(b.islands());}
    }
    @Override String subtitle(){return "Choose a key, enter one command, then Save.";}
    @Override boolean compactDrawerDefaultOpen(){return false;}
    @Override void build(){
        work.field("Name (optional)",()->name,48,s->true,s->name=s);
        work.field("Command",()->command,257,s->true,s->command=s);
        work.button(capturing?"Press a key or mouse button…":"Choose key: "+CommandBindings.keyName(key,modifiers),DmUi.Kind.SECONDARY,()->{capturing=true;status="Esc cancels · Backspace clears";refresh();});
        work.choice("Works in",List.of(CommandBinding.Where.values()),()->where,v->where=v,v->v.title);
        work.link("Islands","Choose one or more; empty means Any island.",()->CommandIsland.summary(islands),()->open(this::islandPage));
        work.toggle("Hypixel only","Only runs while connected to Hypixel.",()->hypixelOnly,()->hypixelOnly=!hypixelOnly);
        work.toggle("Binding enabled","Keep this entry active.",()->active,()->active=!active);
        work.button("Save binding",DmUi.Kind.PRIMARY,()->{
            String error=CommandBindings.put(new CommandBinding(id,name,command,key,modifiers,where,hypixelOnly,active,islands));
            if(error==null)back();else{status=error;refresh();}
        });
        if(!status.isEmpty())work.note(status);
        inspector.header("Key combinations");
        inspector.note("Hold Shift, Ctrl, Alt or Cmd while choosing a key to include that modifier. Plain keys also work while modifiers are held; a more specific combination wins.");
        inspector.note("Enter commands with or without the leading slash. Save applies the draft; Back discards it.");
        inspector.note("Island filters always require SkyBlock, even if Hypixel only is off. Current island: "+CommandIslandContext.label());
        if(existing)inspector.button("Delete binding",DmUi.Kind.SECONDARY,()->{if(CommandBindings.remove(id))back();});
    }
    private FormPage islandPage(){return new FormPage("Binding islands","Select any combination, then return to the binding and Save.",DmHome.Category.GENERAL,(p,w,i)->{
        w.button("Any island / clear selection",DmUi.Kind.SECONDARY,()->{islands.clear();p.refresh();});
        for(var island:CommandIsland.values())w.toggle(island.title,null,()->islands.contains(island.id),()->{if(!islands.add(island.id))islands.remove(island.id);});
        i.note("No islands selected = Any island. Choosing Dwarven Mines also covers Base Camp and Glacite Tunnels; Mineshaft is separate. Catacombs is separate from Dungeon Hub.");
        i.note("Current island: "+CommandIslandContext.label());
        if(islands.stream().anyMatch(id->CommandIsland.find(id)==null))i.note("This binding contains an unknown saved island ID. It stays restricted; use Clear selection to remove it.");
        i.note("These are draft changes. Back returns to the binding; Save binding applies them.");
    });}
    @Override public boolean keyPressed(KeyEvent event){
        if(!capturing)return super.keyPressed(event);
        int code=event.key();
        if(code==InputConstants.KEY_ESCAPE){capturing=false;status="";refresh();return true;}
        if(code==InputConstants.KEY_BACKSPACE||code==InputConstants.KEY_DELETE){key="";modifiers=0;capturing=false;status="";refresh();return true;}
        if(code>=InputConstants.KEY_LCONTROL&&code<=InputConstants.KEY_RGUI)return true;
        key=InputConstants.getKey(event).getName();modifiers=CommandBindings.modifiers(event.modifiers());capturing=false;status="";refresh();return true;
    }
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean twice){
        if(!capturing)return super.mouseClicked(event,twice);
        key=InputConstants.Type.MOUSE.getOrCreate(event.button()).getName();modifiers=CommandBindings.modifiers(event.modifiers());capturing=false;status="";refresh();return true;
    }
}
