package dev.dm.spotify;

import net.minecraft.client.Minecraft;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Slayer profit, bucketed per boss and tier ("Voidgloom Seraph IV") like SkyHanni: drops from the
 * public slayer drop list while a quest is active in that slayer's area, mob-kill coins from purse
 * increases, spawn costs from the purse drop after "SLAYER QUEST STARTED!" or the auto-slayer bank
 * message, and boss kills from "SLAYER QUEST COMPLETE!".
 */
final class SlayerProfit extends ProfitTracker implements ProfitTrackers.ChatListener,ProfitTrackers.GainListener,Runnable {
    static final Pattern PURSE=Pattern.compile("^(?:Purse|Piggy): ([\\d,]+)");
    static final Pattern AUTO=Pattern.compile("^Took ([\\d,.]+[kKmM]?) coins from your bank for auto-slayer\\.\\.\\.$");
    private String bucket="",base="";
    private SlayerData.Kind kind;
    private long purse=-1,startedAt,screenClosedAt,dropAt,dropAmount;
    private boolean inArea,quest;

    SlayerProfit(){super("slayer","Slayer Profit Tracker");}

    @Override boolean active(){return quest&&inArea||inArea&&!bucket.isEmpty();}
    @Override String displayBucket(){return bucket;}
    @Override String heading(){return "§e§l"+(bucket.isEmpty()?"Slayer":bucket)+" Profit";}
    @Override double costs(Data d){return d.counter("spawnCost");}
    @Override void counterLines(Data d,List<String> out){
        long kills=d.counter("kills");
        out.add("§7Bosses killed: §e"+SkyText.grouped(kills));
        if(d.counter("spawnCost")>0)out.add("§7Spawn costs: §c-"+SkyText.coins(d.counter("spawnCost")));
    }

    /** Where this slayer's drops count: by island when known, otherwise by scoreboard area. */
    static boolean correctArea(SlayerData.Kind kind,String island,String area,ProfitTrackers.Settings s){
        if(kind==null)return false;
        return switch(kind){
            case ZOMBIE->island.equals("hub")?s.revenantInGraveyard||!area.equals("Graveyard")
                :island.isEmpty()&&(s.revenantInGraveyard&&area.equals("Graveyard")||area.equals("Coal Mine"));
            case SPIDER->island.equals("combat_1")||area.equals("Burning Desert")
                ||island.isEmpty()&&Set.of("Spider's Den","Spider Mound","Arachne's Burrow","Arachne's Sanctuary","Grandma's House","Gravel Mines","Archaeologist's Site").contains(area);
            case WOLF->island.equals("foraging_1")||area.equals("Ruins")&&(island.isEmpty()||island.equals("hub"))
                ||island.isEmpty()&&Set.of("Howling Cave","Birch Park","Spruce Woods","Dark Thicket","Savanna Woodland","Jungle Island").contains(area);
            case ENDERMAN->Set.of("Void Sepulture","Zealot Bruiser Hideout").contains(area)||s.voidgloomInNest&&area.equals("Dragon's Nest")
                ||s.voidgloomInNoArea&&island.equals("combat_3")&&(area.isEmpty()||area.equals("The End")||area.equals("None"));
            case BLAZE->island.equals("crimson_isle")
                ||island.isEmpty()&&Set.of("Stronghold","The Wasteland","Smoldering Tomb","Burning Desert","Crimson Isle","Scarlet Fields","Dragontail","Scarleton","Blazing Volcano").contains(area);
            case VAMPIRE->island.equals("rift")||island.isEmpty()&&Set.of("Stillgore Château","Stillgore Chateau","Oubliette").contains(area);
        };
    }

    @Override public void run(){
        var mc=Minecraft.getInstance();
        if(mc.player==null)return;
        if(mc.gui.screen()!=null)screenClosedAt=System.currentTimeMillis();
        var q=SlayerContext.get();
        if(!q.skyblock()){quest=false;inArea=false;purse=-1;return;}
        quest=q.quest()&&q.kind()!=null;
        if(quest){kind=q.kind();base=kind.boss;bucket=q.tier()>0?base+" "+SkyText.toRoman(q.tier()):base;}
        inArea=correctArea(kind,CommandIslandContext.current(),area(q.lines()),ProfitTrackers.settings());
        long now=System.currentTimeMillis(),value=-1;
        if(quest)SlayerTimer.sidebar(bucket,q.lines(),now);
        for(String l:q.lines()){var m=PURSE.matcher(l);if(m.find()){value=SkyText.parse(m.group(1));break;}}
        if(value<0)return;
        long delta=purse<0?0:value-purse;purse=value;
        if(delta==0||bucket.isEmpty())return;
        if(delta<0&&delta>=-350_000){
            if(now-startedAt<1500){count(bucket,"spawnCost",-delta);startedAt=0;}else{dropAt=now;dropAmount=-delta;}
            return;
        }
        if(delta>0&&delta<100_000&&inArea&&mc.gui.screen()==null&&now-screenClosedAt>2000)add(bucket,"SKYBLOCK_COIN",delta,false,null);
    }
    @Override public void chat(String line){
        String s=line.trim();
        if(s.equals("SLAYER QUEST STARTED!")){
            long now=System.currentTimeMillis();
            SlayerTimer.started(now);
            // The purse line can update just before the chat line arrives.
            if(now-dropAt<1500&&dropAmount>0&&!bucket.isEmpty()){count(bucket,"spawnCost",dropAmount);dropAmount=0;}else startedAt=now;
            return;
        }
        if(s.equals("SLAYER QUEST COMPLETE!")&&!bucket.isEmpty()){
            long now=System.currentTimeMillis();
            count(bucket,"kills",1);SlayerTimer.completed(bucket,now);SlayerSessions.kill(this,bucket,now);return;
        }
        if(s.equals("SLAYER QUEST FAILED!")||s.equals("Your Slayer Quest has been cancelled!")){SlayerTimer.failed();return;}
        var auto=AUTO.matcher(s);
        if(auto.matches()&&!bucket.isEmpty()){long c=SkyText.parse(auto.group(1));if(c>0)count(bucket,"spawnCost",c);}
    }
    @Override public void gain(ItemGainFeed.Gain g){
        if(!quest||!inArea||bucket.isEmpty())return;
        var allowed=SkyData.items().slayer().get(base);
        if(allowed==null||!allowed.contains(g.id()))return;
        add(bucket,g.id(),g.amount(),true,g.stack());
    }
    @Override void add(String bucket,String item,long amount,boolean alert,net.minecraft.world.item.ItemStack stack){
        SlayerSessions.touch(this,bucket,System.currentTimeMillis());super.add(bucket,item,amount,alert,stack);
    }
    @Override void count(String bucket,String counter,long delta){
        SlayerSessions.touch(this,bucket,System.currentTimeMillis());super.count(bucket,counter,delta);
    }
    @Override List<String> itemExtra(String id,Data session,Data all){
        if(!ProfitTrackers.settings().luckTooltip)return List.of();
        String b=displayBucket();if(b.isEmpty())return List.of();
        var sp=SlayerDrops.split(b);String boss=(String)sp[0];int tier=(int)sp[1];
        if(tier<=0)return List.of();
        var d=SlayerDrops.drop(boss,tier,id);
        if(d==null)return SlayerDrops.drops(boss,tier)==null?List.of("§8Drop odds loading…"):List.of();
        if(d.chance()>=5)return List.of();
        var out=new ArrayList<String>();
        double mf=ProfitTrackers.settings().magicFind;
        out.add("§eDrop luck §8("+SkyText.clean(b)+": "+trim(d.chance())+"% base"+(mf>0?", "+Math.round(mf)+" MF":"")+")");
        var ae=all.items.get(id);var se=session.items.get(id);
        var al=SlayerDrops.luck(boss,tier,id,all.counter("kills"),ae==null?0:ae.timesGained);
        if(al!=null)out.add("§7All-time "+SkyText.grouped(all.counter("kills"))+" kills · "+SlayerDrops.luckLine(al));
        var sl=SlayerDrops.luck(boss,tier,id,session.counter("kills"),se==null?0:se.timesGained);
        if(sl!=null)out.add("§7Session "+SkyText.grouped(session.counter("kills"))+" kills · "+SlayerDrops.luckLine(sl));
        double perKill=d.chance()/100*(1+Math.max(0,mf)/100);
        if(perKill>0)out.add("§8About 1 in "+SkyText.grouped(Math.round(1/perKill))+" kills");
        return out;
    }
    private static String trim(double v){return String.format(java.util.Locale.ROOT,"%.4f",v).replaceAll("0+$","").replaceAll("\\.$","");}
    /** For tests. */
    void setContext(SlayerData.Kind kind,int tier,boolean quest,boolean inArea){this.kind=kind;base=kind.boss;bucket=base+" "+SkyText.toRoman(tier);this.quest=quest;this.inArea=inArea;}
}
