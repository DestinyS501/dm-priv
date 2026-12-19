package dev.dm.spotify;

import java.util.*;
import java.util.regex.Pattern;

/**
 * Glacite Mineshaft corpse loot, read from the "X CORPSE LOOT!" chat summary and bucketed by corpse
 * type, plus keys used and keys saved by Resourceful. Like SkyHanni, corpse loot never raises a
 * big-drop alert. Key cost = (corpses looted − keys saved) × key price.
 */
final class CorpseProfit extends ProfitTracker implements ProfitTrackers.ChatListener {
    static final Pattern START=Pattern.compile("^\\s*(LAPIS|TUNGSTEN|UMBER|VANGUARD) CORPSE LOOT!\\s*$");
    static final Pattern RULE=Pattern.compile("^\\s*▬{20,}\\s*$");
    static final String SAVED="LUCKY! Your Resourceful perk saved your key from being consumed!";
    static final Map<String,String> KEYS=Map.of("TUNGSTEN","TUNGSTEN_KEY","UMBER","UMBER_KEY","VANGUARD","SKELETON_KEY");
    private String reading;
    private long lastLoot;

    CorpseProfit(){super("corpse","Corpse Profit Tracker");}

    @Override boolean active(){
        return !ProfitTrackers.settings().corpseOnlyInMineshaft||CommandIslandContext.current().equals("mineshaft");
    }
    @Override String displayBucket(){return null;}
    @Override String uptimeBucket(){return "";}
    @Override boolean alerts(){return false;}
    @Override double costs(Data d){
        double sum=0;
        for(var e:KEYS.entrySet()){
            long used=d.counter("looted:"+e.getKey())-d.counter("saved:"+e.getKey());
            if(used>0)sum+=used*price(e.getValue());
        }
        return sum;
    }
    @Override void counterLines(Data d,List<String> out){
        long total=0;var parts=new ArrayList<String>();
        for(String t:List.of("LAPIS","TUNGSTEN","UMBER","VANGUARD")){long n=d.counter("looted:"+t);total+=n;if(n>0)parts.add(SkyText.title(t)+" "+n);}
        out.add("§7Corpses looted: §e"+SkyText.grouped(total)+(parts.isEmpty()?"":" §8("+String.join(", ",parts)+")"));
        double keys=costs(d);if(keys>0)out.add("§7Key costs: §c-"+SkyText.coins(keys));
    }
    @Override public void chat(String line){
        if(ProfitTrackers.settings().corpseOnlyInMineshaft&&!CommandIslandContext.current().equals("mineshaft")&&!CommandIslandContext.current().isEmpty())return;
        handle(line);
    }
    void handle(String line){
        String s=line.strip();
        if(s.equals(SAVED)){
            // The save message refers to the corpse just opened.
            if(reading!=null||System.currentTimeMillis()-lastLoot<5_000)count(lastType(),"saved:"+lastType(),1);
            else pendingSave=true;
            return;
        }
        var start=START.matcher(line);
        if(start.matches()){reading=start.group(1);last=reading;lastLoot=System.currentTimeMillis();count(reading,"looted:"+reading,1);
            if(pendingSave){pendingSave=false;if(KEYS.containsKey(reading))count(reading,"saved:"+reading,1);}
            return;}
        if(reading==null)return;
        if(RULE.matcher(line).matches()){reading=null;return;}
        if(!line.startsWith("    ")||s.isEmpty())return;
        var a=SkyText.amount(s);
        if(a.name().equals("Glacite Powder")||a.name().endsWith(" Powder"))return;
        String id=SkyData.idForName(a.name());
        if(id!=null)add(reading,id,a.amount(),false,null);
    }
    private String last="";
    private boolean pendingSave;
    private String lastType(){return reading!=null?reading:last;}
}
