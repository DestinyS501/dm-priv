package dev.dm.spotify;

import java.util.*;
import java.util.function.BooleanSupplier;

/** Athen-style editable binding list inside DM's existing studio shell. */
final class CommandKeybindPage extends DmStudio {
    CommandKeybindPage(){super("Command keybinds",DmHome.Category.GENERAL);}
    @Override String subtitle(){return "Keyboard + mouse · one command per press.";}
    @Override BooleanSupplier enabledState(){return CommandBindings::enabled;}
    @Override Runnable enabledToggle(){return CommandBindings::toggle;}
    @Override boolean compactDrawerDefaultOpen(){return false;}
    @Override void build(){
        work.button("Add binding",DmUi.Kind.PRIMARY,()->open(()->new CommandKeybindEditor(null)));
        var entries=CommandBindings.entries();
        if(entries.isEmpty())work.note("No bindings yet. Add one, choose a key and enter a command.");
        for(var b:entries){
            work.add(50,(g,x,y,w,mx,my)->{
                DmUi.text(g,DmUi.fit(b.name()+" · "+CommandBindings.keyName(b.key(),b.modifiers()),w-95),x,y+4,b.enabled()?DmUi.TEXT:DmUi.FAINT);
                DmUi.text(g,DmUi.fit("/"+b.command(),w-95),x,y+17,DmUi.MUTED);
                DmUi.text(g,DmUi.fit(CommandIsland.summary(b.islands()),w-95),x,y+30,DmUi.FAINT);
            },(x,y,w)->new Form.Group(
                new DmUi.Toggle(x+w-88,y+8,b::enabled,()->{CommandBindings.toggle(b);refresh();},b.name()+" enabled"),
                new DmUi.Button(x+w-53,y+6,53,18,"Edit",DmUi.Kind.SECONDARY,()->open(()->new CommandKeybindEditor(b)))),95,false);
        }
        inspector.header("Using bindings");
        inspector.note("Turn this feature on using the title switch. Save bindings here; no extra commands are needed.");
        inspector.note("Commands run once per press. Holding a key never repeats them. Chat and typing fields are excluded.");
        inspector.note("Choose islands in each binding's editor. Empty selection means Any island. The same key can run different commands on non-overlapping islands. Restricted bindings stay inactive while the island is unknown.");
        inspector.note("A matching DM binding takes over that key's usual action. Avoid assigning the same command key in another mod.");
    }
}
