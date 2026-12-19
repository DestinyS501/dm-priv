package dev.dm.spotify;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import java.util.Set;
import java.util.stream.Collectors;

final class CommandChecks {
    static int run(){
        var dispatcher=new CommandDispatcher<FabricClientCommandSource>();DmHome.registerCommands(dispatcher);
        var names=dispatcher.getRoot().getChildren().stream().map(n->n.getName()).collect(Collectors.toSet());
        if(!names.equals(Set.of("dm","currentsong")))throw new AssertionError("Unexpected DM commands: "+names);
        for(String name:names){
            var node=dispatcher.getRoot().getChild(name);if(node.getCommand()==null)throw new AssertionError("Command must be executable: "+name);
            var kids=node.getChildren().stream().map(n->n.getName()).collect(Collectors.toSet());
            var expected=new java.util.HashSet<String>();
            if(name.equals("dm")){expected.addAll(Set.of("gui","slayer"));for(var p:DmHome.parts())expected.add(p.cmd());for(var g:DmHome.groups())if(g.parts().size()>1)expected.add(g.cmd());}
            if(!kids.equals(expected))throw new AssertionError("Unexpected subcommands of "+name+": "+kids);
        }
        var gui=dispatcher.getRoot().getChild("dm").getChild("gui");
        if(gui.getCommand()==null||!gui.getChildren().isEmpty())throw new AssertionError("/dm gui must be an executable leaf");
        if(dispatcher.parse("dm gui",null).getReader().canRead())throw new AssertionError("/dm gui not accepted");
        var slayer=dispatcher.getRoot().getChild("dm").getChild("slayer");
        if(slayer.getCommand()==null||slayer.getChild("profit")==null||slayer.getChild("profit").getCommand()==null)throw new AssertionError("/dm slayer profit missing");
        if(dispatcher.parse("dm slayer profit",null).getReader().canRead())throw new AssertionError("/dm slayer profit not accepted");
        if(slayer.getChild("luck")==null||dispatcher.parse("dm slayer luck",null).getReader().canRead())throw new AssertionError("/dm slayer luck not accepted");
        for(String old:new String[]{"spotify","roguesword","dmdragons"})if(dispatcher.getRoot().getChild(old)!=null)throw new AssertionError("Obsolete alias: "+old);
        for(String cmd:new String[]{"dm trevortitle gui","dm coords","dm coords gui","dm reminders gui","dm huds gui","dm voidgloom gui","dm craftflips gui","dm songdisplay","dm hollows gui"})
            if(dispatcher.parse(cmd,null).getReader().canRead())throw new AssertionError("/"+cmd+" not accepted");
        if(dispatcher.getRoot().getChild("dm").getChild("trevortitle").getChild("gui").getCommand()==null)throw new AssertionError("/dm trevortitle gui must run");
        if(!dispatcher.parse("dm settings",null).getReader().canRead())throw new AssertionError("Old subcommand unexpectedly accepted");
        return 12;
    }
}
