package dev.dm.spotify;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Fossil Excavator profit, read from the "EXCAVATION COMPLETE" chat summary in the Fossil Research
 * Center. Each excavation uses one Suspicious Scrap; Glacite Powder and Fossil Dust are counted
 * (dust valued at scrap price / 500, as in SkyHanni).
 */
final class ExcavatorProfit extends ProfitTracker implements ProfitTrackers.ChatListener {
    static final Pattern START=Pattern.compile("^\\s*EXCAVATION COMPLETE\\s*$");
    static final Pattern RULE=Pattern.compile("^\\s*▬{20,}\\s*$");
    static final String EMPTY="You didn't find anything. Maybe next time!";
    private boolean reading;

    ExcavatorProfit(){super("excavator","Fossil Excavator Profit Tracker");}

    static boolean inCenter(){
        return CommandIslandContext.current().equals("mining_3")&&area(SlayerContext.get().lines()).equals("Fossil Research Center");
    }
    @Override boolean active(){return inCenter();}
    @Override double costs(Data d){return d.counter("excavations")*price("SUSPICIOUS_SCRAP");}
    @Override double itemValue(Data d){return super.itemValue(d)+d.counter("fossilDust")*price("SUSPICIOUS_SCRAP")/500.0;}
    @Override void counterLines(Data d,List<String> out){
        out.add("§7Times excavated: §e"+SkyText.grouped(d.counter("excavations")));
        if(d.counter("glacitePowder")>0)out.add("§7Glacite Powder: §b"+SkyText.grouped(d.counter("glacitePowder")));
        if(d.counter("fossilDust")>0)out.add("§7Fossil Dust: §f"+SkyText.grouped(d.counter("fossilDust"))+" §8("+SkyText.coins(d.counter("fossilDust")*price("SUSPICIOUS_SCRAP")/500.0)+")");
        double scrap=costs(d);if(scrap>0)out.add("§7Scrap used: §c-"+SkyText.coins(scrap));
    }
    @Override public void chat(String line){
        String island=CommandIslandContext.current();
        if(!island.isEmpty()&&!island.equals("mining_3"))return;
        handle(line);
    }
    void handle(String line){
        String s=line.strip();
        if(s.equals(EMPTY)){count("","excavations",1);return;}
        if(START.matcher(line).matches()){reading=true;count("","excavations",1);return;}
        if(!reading)return;
        if(RULE.matcher(line).matches()){reading=false;return;}
        if(!line.startsWith("    ")||s.isEmpty())return;
        var a=SkyText.amount(s);
        if(a.name().equals("Glacite Powder")){count("","glacitePowder",a.amount());return;}
        if(a.name().equals("Fossil Dust")){count("","fossilDust",a.amount());return;}
        String id=SkyData.idForName(a.name());
        if(id!=null)add("",id,a.amount(),true,null);
    }
}
