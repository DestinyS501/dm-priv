package dev.dm.spotify;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.PlayerTeam;
import java.util.List;

/** Shared scoreboard snapshot: one read per client tick or incoming sidebar change. */
public final class SlayerContext {
    private static long frame,revision,readFrame=-1,readRevision=-1;
    private static Object world;
    private static SlayerQuestInfo cached=SlayerQuestInfo.read(false,List.of());
    static void initialize(){ClientTickEvents.START_CLIENT_TICK.register(mc->{
        if(world!=mc.level){world=mc.level;readFrame=-1;cached=SlayerQuestInfo.read(false,List.of());SlayerTargets.clearCache();}
        frame++;
    });}
    static long frame(){return frame;}
    public static void changed(){revision++;}
    static SlayerQuestInfo get(){
        var mc=Minecraft.getInstance();
        if(world==mc.level&&readFrame==frame&&readRevision==revision)return cached;
        if(world!=mc.level)SlayerTargets.clearCache();
        world=mc.level;readFrame=frame;readRevision=revision;
        var server=mc.getCurrentServer();
        if(world==null||mc.player==null||server==null||!ChatLogic.hypixel(server.ip))return cached=SlayerQuestInfo.read(false,List.of());
        var board=mc.level.getScoreboard();var objective=board.getDisplayObjective(DisplaySlot.SIDEBAR);
        if(objective==null||!SlayerData.clean(objective.getDisplayName().getString()).contains("SKYBLOCK"))return cached=SlayerQuestInfo.read(false,List.of());
        return cached=SlayerQuestInfo.read(true,board.listPlayerScores(objective).stream().filter(e->!e.isHidden())
            .map(e->PlayerTeam.formatNameForTeam(board.getPlayersTeam(e.owner()),e.ownerName()).getString()).toList());
    }
}
