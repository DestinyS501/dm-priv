package dev.dm.spotify;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import java.util.Set;
import java.util.stream.Collectors;

final class CommandChecks {
    static int run(){
        var dispatcher=new CommandDispatcher<FabricClientCommandSource>();DmHome.registerCommands(dispatcher);
        var names=dispatcher.getRoot().getChildren().stream().map(n->n.getName()).collect(Collectors.toSet());
        if(!names.equals(Set.of("dm","currentsong","dmwords")))throw new AssertionError("Unexpected DM commands: "+names);
        for(String name:names){var node=dispatcher.getRoot().getChild(name);if(node.getCommand()==null||!node.getChildren().isEmpty())throw new AssertionError("Command must be an executable leaf: "+name);}
        for(String old:new String[]{"spotify","roguesword","dmdragons"})if(dispatcher.getRoot().getChild(old)!=null)throw new AssertionError("Obsolete alias: "+old);
        if(!dispatcher.parse("dm settings",null).getReader().canRead())throw new AssertionError("Old subcommand unexpectedly accepted");
        return 7;
    }
}
