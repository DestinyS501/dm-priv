package dev.dm.spotify;

import java.util.*;
import java.util.regex.*;

/** Selected-item readings only; no scan of player inventory or unrelated tooltip percentages. */
record RngMeterReading(String meter,String name,long value,long goal,boolean estimated) {
    static final String SWITCH_OFF_TITLE="TURN OFF RNG METER";
    /** The action stays explicit; the actual observed progress belongs in the detail line. */
    String alertDetail(){return label()+" · "+name+" · "+(estimated?"~":"")+String.format(Locale.ROOT,"%.2f%%",100d*value/goal);}
    record Item(String name,String id,List<String> lore){}
    record Progress(String meter,long value){}
    private static final Pattern PAGE=Pattern.compile("^\\(\\d+/\\d+\\) ");
    private static final Pattern DUNGEON=Pattern.compile("^Catacombs \\(([FM][1-7])\\)$");
    private static final Pattern RATIO=Pattern.compile("^(?:(?:[\\p{L} -]*(?:XP|Exp|Experience|Score)|Progress|Meter Progress):\\s*)?([\\d,.]+[kKmMbB]?)\\s*/\\s*([\\d,.]+[kKmMbB]?)(?:\\s+[\\p{L} -]*(?:XP|Exp|Experience|Score))?$",Pattern.CASE_INSENSITIVE);
    private static final Pattern FLOOR=Pattern.compile("^The Catacombs \\(([FM][1-7])\\)$");
    private static final Pattern STORED=Pattern.compile("^Stored [\\p{L} -]*(?:XP|Exp|Experience|Score):\\s*([\\d,.]+[kKmMbB]?)$",Pattern.CASE_INSENSITIVE);
    private static final Pattern MENU=Pattern.compile("^(.+?) RNG(?: Meter)?$",Pattern.CASE_INSENSITIVE);
    private static final Pattern NAMED_PROGRESS=Pattern.compile("^(.+?) RNG(?: Meter)? - ([\\d,]+) Stored XP$");
    static String clean(String text){return SlayerData.clean(text);}
    static String normalized(String text){return clean(text==null?"":text).replace("'s","").replace("’s","").replaceAll("(?i)^Enchanted Book \\((.*)\\)$","$1").replaceAll("[^\\p{L}\\p{N}]","").toLowerCase(Locale.ROOT);}
    static long amount(String text){
        try{String s=text.replace(",","").toLowerCase(Locale.ROOT);char end=s.charAt(s.length()-1);double multiplier=switch(end){case 'k'->1e3;case 'm'->1e6;case 'b'->1e9;default->1;};double n=Double.parseDouble(multiplier==1?s:s.substring(0,s.length()-1))*multiplier;return Double.isFinite(n)&&n>=0&&n<=1e12?Math.round(n):-1;}catch(RuntimeException e){return -1;}
    }
    /** Known families keep stable keys; other named RNG meters are accepted without a whitelist. */
    static String meter(String title){
        title=clean(title).trim();var d=DUNGEON.matcher(title);if(d.matches())return "dungeon:"+d.group(1);
        var kind=SlayerData.Kind.find(title);if(kind!=null)return "slayer:"+kind.name();
        String lower=title.toLowerCase(Locale.ROOT);
        if(lower.equals("crystal nucleus")||lower.equals("nucleus"))return "other:crystal_nucleus";
        if(lower.equals("frozen corpses")||lower.equals("frozen corpse"))return "other:frozen_corpses";
        if(lower.equals("experimentation table")||lower.equals("experimentation")||lower.equals("superpairs"))return "other:experimentation_table";
        // Reject chat prefixes, navigation headings and oversized/ambiguous names.
        if(title.length()>80||!title.matches("[\\p{L}][\\p{L} '\u2019-]*")||Set.of("rng meter","rng meters","slayer","catacombs").contains(lower))return null;
        return "other:"+lower.replaceAll("[^\\p{L}]+","_").replaceAll("_+$","");
    }
    private static String menuName(String title){return PAGE.matcher(clean(title)).replaceFirst("");}
    static boolean isMenu(String title){String name=menuName(title);return name.equals("RNG Meters")||name.equals("RNG Meter")||MENU.matcher(name).matches();}
    private static String menuKey(String title){var m=MENU.matcher(menuName(title));return m.matches()?meter(m.group(1)):null;}
    /** Only a fully named server meter total is generic; unlabelled totals need an activity context. */
    static Progress namedProgress(String line){var m=NAMED_PROGRESS.matcher(clean(line));if(!m.matches())return null;String key=meter(m.group(1));long value=amount(m.group(2));return key==null||value<0?null:new Progress(key,value);}
    static String floor(List<String> lines){
        for(String raw:lines){var m=FLOOR.matcher(clean(raw));if(m.matches())return m.group(1);}
        return "";
    }
    static List<RngMeterReading> menu(String title,List<Item> items){
        title=menuName(title);var result=new ArrayList<RngMeterReading>();
        if(!isMenu(title))return result;
        boolean overview=title.equals("Catacombs RNG Meter")||title.equals("Slayer RNG Meter")||title.equals("RNG Meters")||title.equals("RNG Meter");
        if(overview){
            for(var i:items){
                var lore=i.lore.stream().map(RngMeterReading::clean).toList();String key=null;
                if(clean(i.name).equals("RNG Meter")){
                    for(String line:lore){var floor=DUNGEON.matcher(line);if(floor.matches()){key=meter(line);break;}String candidate=menuKey(line);if(candidate!=null){key=candidate;break;}}
                }else if(!title.equals("Catacombs RNG Meter")){key=menuKey(i.name);if(key==null)key=meter(i.name);}
                int selected=lore.indexOf("Selected Drop");
                if(key!=null&&selected>=0&&selected+1<lore.size())add(result,key,"",lore.get(selected+1),lore);
            }
        }else{
            String key=menuKey(title);if(key==null)return result;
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
    String label(){
        if(meter.startsWith("dungeon:"))return meter.substring(8);
        if(meter.startsWith("slayer:"))try{return SlayerData.Kind.valueOf(meter.substring(7)).label;}catch(RuntimeException ignored){}
        if(meter.startsWith("other:")){
            var words=meter.substring(6).split("_");var label=new StringJoiner(" ");
            for(String word:words)if(!word.isEmpty())label.add(word.substring(0,1).toUpperCase(Locale.ROOT)+word.substring(1));
            if(label.length()>0)return label.toString();
        }
        return "RNG";
    }
}
