package dev.dm.spotify;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.decoration.ArmorStand;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Fishing profit: items from the public fishing drop list gained shortly after reeling in, coins
 * from "CATCH! You caught N Coins!", and catches counted when you reel in while the "!!!" bite cue
 * is showing over your own bobber. Off in Kuudra and Dungeons, as in SkyHanni.
 */
final class FishingProfit extends ProfitTracker implements ProfitTrackers.ChatListener,ProfitTrackers.GainListener,Runnable {
    static final Pattern COINS=Pattern.compile("^.*CATCH! You caught ([\\d,]+) Coins!$");
    private static final long WINDOW=4_000,SHOW=120_000;
    private boolean bobber,disabled;
    private long reeledAt,castAt,biteAt;

    FishingProfit(){super("fishing","Fishing Profit Tracker");}

    @Override boolean active(){long now=System.currentTimeMillis();return !disabled&&(bobber||now-castAt<SHOW);}
    @Override void counterLines(Data d,List<String> out){out.add("§7Catches: §e"+SkyText.grouped(d.counter("catches")));}

    @Override public void run(){
        var mc=Minecraft.getInstance();var p=mc.player;
        if(p==null||mc.level==null){bobber=false;biteAt=0;return;}
        String island=CommandIslandContext.current();
        disabled=island.equals("kuudra")||island.equals("dungeon");
        var hook=p.fishing;long now=System.currentTimeMillis();
        if(hook!=null&&hook.isAlive()){
            bobber=true;castAt=now;
            for(var stand:mc.level.getEntitiesOfClass(ArmorStand.class,hook.getBoundingBox().inflate(2)))if(FishingHelper.biteCue(stand,hook,p)){biteAt=now;break;}
        }else if(bobber){
            bobber=false;reeledAt=now;
            // Reeled while (or just after) the "!!!" cue showed: a catch.
            if(now-biteAt<1_000&&!disabled)count("","catches",1);
            biteAt=0;
        }
    }
    private boolean recent(){long now=System.currentTimeMillis();return now-reeledAt<WINDOW||bobber&&now-biteAt<WINDOW;}
    @Override public void chat(String line){
        if(disabled)return;
        var m=COINS.matcher(line.trim());
        if(m.matches()){long c=SkyText.parse(m.group(1));if(c>0)add("","SKYBLOCK_COIN",c,false,null);}
    }
    @Override public void gain(ItemGainFeed.Gain g){
        if(disabled||!recent()||!SkyData.items().fishing().contains(g.id()))return;
        add("",g.id(),g.amount(),true,g.stack());
    }
}
