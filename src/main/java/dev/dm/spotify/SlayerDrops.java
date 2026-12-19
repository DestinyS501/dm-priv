package dev.dm.spotify;

import com.google.gson.JsonParser;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.*;

/**
 * Base drop chances per boss tier from the Hypixel SkyBlock wiki's drop tables, used to show how
 * lucky your drops are: expected = kills × chance × (1 + magic find / 100). Pages are read through
 * the wiki's API about once a week and cached in config/dm-skydata/wiki.
 */
final class SlayerDrops {
    private SlayerDrops(){}
    record Drop(String id,String name,double chance,String count) {
        /** The item id, resolved now if item data wasn't loaded when the page was read. */
        String itemId(){return id!=null?id:resolve(name);}
    }
    static final String API="https://hypixelskyblock.minecraft.wiki/api.php?action=parse&prop=wikitext&format=json&page=";
    private static final long MAX_AGE=7L*24*3600_000;
    private static final Map<String,Map<Integer,List<Drop>>> BOSSES=new ConcurrentHashMap<>();
    private static final Set<String> PENDING=ConcurrentHashMap.newKeySet();
    private static volatile long version;
    static long version(){return version;}

    /** Drops for a boss tier, or null while loading. */
    static List<Drop> drops(String boss,int tier){
        var b=BOSSES.get(boss);
        if(b==null){if(PENDING.add(boss)&&!SkyData.background(()->load(boss)))PENDING.remove(boss);return null;}
        return b.getOrDefault(tier,List.of());
    }
    static Drop drop(String boss,int tier,String id){
        var list=drops(boss,tier);if(list==null)return null;
        for(var d:list)if(id.equals(d.itemId()))return d;
        return null;
    }

    private static void load(String boss){
        try{
            var dir=SkyData.folder().resolve("wiki");var path=dir.resolve(boss.replace(' ','_')+".txt");
            String text=null;
            if(Files.exists(path)&&System.currentTimeMillis()-Files.getLastModifiedTime(path).toMillis()<MAX_AGE)text=Files.readString(path);
            if(text==null){
                String body=SkyData.download(API+URLEncoder.encode(boss.replace(' ','_'),StandardCharsets.UTF_8));
                if(body!=null&&!body.isEmpty()){
                    try{text=JsonParser.parseString(body).getAsJsonObject().getAsJsonObject("parse").getAsJsonObject("wikitext").get("*").getAsString();}catch(RuntimeException e){text=null;}
                    if(text!=null){Files.createDirectories(dir);var tmp=dir.resolve(path.getFileName()+".tmp");Files.writeString(tmp,text);Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING);}
                }
                if(text==null&&Files.exists(path))text=Files.readString(path);
            }
            if(text!=null){BOSSES.put(boss,parse(text));version++;}
        }catch(Exception ignored){}
        finally{PENDING.remove(boss);}
    }

    private static final Pattern TIER=Pattern.compile("\\|-\\|Tier (\\d+)\\s*=");
    private static final Pattern ROW=Pattern.compile("\\{\\{Mob Drops Row(.*?)\\}\\}",Pattern.DOTALL);
    private static final Pattern FIELD=Pattern.compile("\\|\\s*(\\w+)\\s*=\\s*([^\\n|]*)");
    static Map<Integer,List<Drop>> parse(String wikitext){
        var out=new TreeMap<Integer,List<Drop>>();
        var m=TIER.matcher(wikitext);var starts=new ArrayList<int[]>();
        while(m.find())starts.add(new int[]{m.start(),Integer.parseInt(m.group(1))});
        for(int i=0;i<starts.size();i++){
            int from=starts.get(i)[0],to=i+1<starts.size()?starts.get(i+1)[0]:wikitext.length();
            int end=wikitext.indexOf("</tabber>",from);if(end>=0&&end<to)to=end;
            var list=new ArrayList<Drop>();
            var rows=ROW.matcher(wikitext.substring(from,to));
            while(rows.find()){
                String name="",chance="",count="1";
                var f=FIELD.matcher(rows.group(1));
                while(f.find())switch(f.group(1)){case "drop"->name=f.group(2).trim();case "chance"->chance=f.group(2).trim();case "count"->count=f.group(2).trim();default->{}}
                double c=percent(chance);if(name.isEmpty()||c<=0)continue;
                String display=name.replaceAll("&(.+?)&","($1)");
                list.add(new Drop(resolve(display),display,c,count));
            }
            out.put(starts.get(i)[1],List.copyOf(list));
        }
        return out;
    }
    /** Wiki drop name → tracker id: item names, then runes ("Endersnake Rune" → ENDERSNAKE_RUNE;1), dyes, and names compared without spaces. */
    static String resolve(String name){
        String id=SkyData.idForName(name);if(id!=null)return id;
        String clean=SkyText.clean(name).trim();
        String upper=clean.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+","_").replaceAll("^_|_$","");
        if(clean.endsWith(" Rune"))return upper+";1";
        if(clean.endsWith(" Dye"))return "DYE_"+upper.substring(0,upper.length()-4);
        String squashed=clean.replace(" ","").toLowerCase(Locale.ROOT);
        String noSkin=squashed.endsWith("skin")?squashed.substring(0,squashed.length()-4):squashed;
        for(var info:SkyData.items().byId().values()){
            String n=SkyText.clean(info.name()).replace(" ","").toLowerCase(Locale.ROOT);
            if(n.equals(squashed)||n.equals(noSkin)&&info.id().startsWith("PET_SKIN_"))return info.id();
        }
        return null;
    }
    static double percent(String text){
        String t=text.replace(",","").trim();
        try{
            if(t.endsWith("%"))return Double.parseDouble(t.substring(0,t.length()-1).trim());
            int slash=t.indexOf('/');if(slash>0)return 100*Double.parseDouble(t.substring(0,slash).trim())/Double.parseDouble(t.substring(slash+1).trim());
        }catch(NumberFormatException ignored){}
        return 0;
    }

    record Luck(long drops,double expected,double chance,double magicFind) {
        double ratio(){return expected>0?drops/expected:0;}
    }
    /** Rare drops only (under 5%): your drops against the expected count for this many kills. */
    static Luck luck(String boss,int tier,String id,long kills,long drops){
        var d=drop(boss,tier,id);if(d==null||d.chance()>=5||kills<=0)return null;
        double mf=Math.max(0,ProfitTrackers.settings().magicFind);
        return new Luck(drops,kills*d.chance()/100*(1+mf/100),d.chance(),mf);
    }
    static String luckLine(Luck l){
        int pct=(int)Math.round(l.ratio()*100);
        String color=pct>=120?"§a":pct>=80?"§e":"§c";
        return "§7Luck "+color+pct+"% §8("+l.drops()+" vs "+String.format(Locale.ROOT,l.expected()<10?"%.2f":"%.0f",l.expected())+" expected)";
    }
    /** "Voidgloom Seraph IV" → {"Voidgloom Seraph", 4}. */
    static Object[] split(String bucket){
        int sp=bucket.lastIndexOf(' ');if(sp<0)return new Object[]{bucket,0};
        int tier=SkyText.roman(bucket.substring(sp+1));
        return tier>0?new Object[]{bucket.substring(0,sp),tier}:new Object[]{bucket,0};
    }
    /** Test hook. */
    static void install(String boss,Map<Integer,List<Drop>> drops){BOSSES.put(boss,drops);version++;}
}
