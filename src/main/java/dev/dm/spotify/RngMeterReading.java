package dev.dm.spotify;

import java.util.*;
import java.util.regex.*;

/** Selected-item readings only; no scan of player inventory or unrelated tooltip percentages. */
record RngMeterReading(String meter,String name,long value,long goal,boolean estimated) {
    record Item(String name,String id,List<String> lore){}
    private static final Pattern PAGE=Pattern.compile("^\\(\\d+/\\d+\\) ");
    private static final Pattern DUNGEON=Pattern.compile("^Catacombs \\(([FM][1-7])\\)$");
    private static final Pattern RATIO=Pattern.compile("^(?:(?:Dungeon Score|Slayer XP|RNG Meter XP|Progress):\\s*)?([\\d,.]+[kKmMbB]?)\\s*/\\s*([\\d,.]+[kKmMbB]?)$");
    private static final Pattern FLOOR=Pattern.compile("^The Catacombs \\(([FM][1-7])\\)$");
    private static final Pattern STORED=Pattern.compile("^Stored (?:Dungeon Score|XP|Slayer XP): ([\\d,]+)$");
    static String clean(String text){return SlayerData.clean(text);}
    static String normalized(String text){return clean(text==null?"":text).replace("'s","").replace("’s","").replaceAll("(?i)^Enchanted Book \\((.*)\\)$","$1").replaceAll("[^\\p{L}\\p{N}]","").toLowerCase(Locale.ROOT);}
    static long amount(String text){
        try{String s=text.replace(",","").toLowerCase(Locale.ROOT);char end=s.charAt(s.length()-1);double multiplier=switch(end){case 'k'->1e3;case 'm'->1e6;case 'b'->1e9;default->1;};double n=Double.parseDouble(multiplier==1?s:s.substring(0,s.length()-1))*multiplier;return Double.isFinite(n)&&n>=0&&n<=1e12?Math.round(n):-1;}catch(RuntimeException e){return -1;}
    }
    static String meter(String title){
        title=clean(title);var d=DUNGEON.matcher(title);if(d.matches())return "dungeon:"+d.group(1);
        var kind=SlayerData.Kind.find(title);return kind==null?null:"slayer:"+kind.name();
    }
    static String floor(List<String> lines){
        for(String raw:lines){var m=FLOOR.matcher(clean(raw));if(m.matches())return m.group(1);}
        return "";
    }
    static List<RngMeterReading> menu(String title,List<Item> items){
        title=PAGE.matcher(clean(title)).replaceFirst("");
        var result=new ArrayList<RngMeterReading>();
        if(title.equals("Catacombs RNG Meter")){
            for(var i:items){
                if(!clean(i.name).equals("RNG Meter"))continue;
                var lore=i.lore.stream().map(RngMeterReading::clean).toList();String key=null;
                for(String line:lore){key=meter(line);if(key!=null&&key.startsWith("dungeon:"))break;key=null;}
                int selected=lore.indexOf("Selected Drop");
                if(key!=null&&selected>=0&&selected+1<lore.size())add(result,key,"",lore.get(selected+1),lore);
            }
        }else if(title.endsWith(" RNG Meter")){
            String key=meter(title.substring(0,title.length()-10));if(key==null)return result;
            for(var i:items){var lore=i.lore.stream().map(RngMeterReading::clean).toList();if(lore.stream().noneMatch(s->s.equals("SELECTED")||s.equals("SELECTED!")))continue;add(result,key,i.id,clean(i.name),lore);}
        }
        return result;
    }
    private static void add(List<RngMeterReading> out,String meter,String id,String name,List<String> lore){
        if(name.isBlank()||name.equalsIgnoreCase("None")||name.contains("No Selected Drop")||name.contains("No item selected"))return;
        long value=-1,goal=RngMeterGoals.goal(meter,id,name);boolean compact=false;
        for(String line:lore){
            var s=STORED.matcher(line);if(s.matches()){value=amount(s.group(1));continue;}
            var r=RATIO.matcher(line);if(r.matches()){
                value=amount(r.group(1));String g=r.group(2);compact=g.matches(".*[kKmMbB]$");
                // Compact displays round the target. Prefer the exact bundled goal when possible.
                if(!compact||goal<=0)goal=amount(g);
            }
        }
        if(value>=0&&goal>0)out.add(new RngMeterReading(meter,name,value,goal,compact&&RngMeterGoals.goal(meter,id,name)<=0));
    }
    String label(){if(meter.startsWith("dungeon:"))return meter.substring(8);try{return SlayerData.Kind.valueOf(meter.substring(7)).label;}catch(RuntimeException e){return "RNG";}}
}
