package dev.dm.spotify;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

enum HollowsLandmark {
    NUCLEUS("Crystal Nucleus",0x69DCEC,false),
    DIVAN("Mines of Divan",0x91E9B0,false),
    TEMPLE("Jungle Temple",0xBD98FF,false),
    KING("Goblin King",0xFFD17B,false),
    QUEEN("Goblin Queen's Den",0xFFA65F,false),
    CITY("Lost Precursor City",0x80BCFF,false),
    BAL("Khazad-dûm",0xFF8585,false),
    DRAGON("Dragon's Lair",0xFFC83D,false),
    GROTTO("Fairy Grotto",0xFF9CDE,true),
    CORLEONE("Corleone",0xE8ECFF,true);

    final String title;
    final int color;
    final boolean multiple;
    HollowsLandmark(String title,int color,boolean multiple){this.title=title;this.color=color;this.multiple=multiple;}
    private static final Pattern SERVER=Pattern.compile("(?i)\\b(?:mini\\d+[a-z0-9]*|mega\\d+[a-z0-9]*|m\\d[a-z0-9]{2,10})\\b");
    private static final Pattern FORMAT=Pattern.compile("§."),MARKS=Pattern.compile("\\p{M}"),NON_LETTERS=Pattern.compile("[^a-z]");
    private static final Pattern LEADING=Pattern.compile("^[^A-Za-z\\[]+"),LEVEL=Pattern.compile("^\\[Lv\\d+\\]\\s*");
    private static final Pattern KEEPER=Pattern.compile("Keeper of (?:Diamond|Emerald|Lapis|Gold)"),CORLEONE_NAME=Pattern.compile("Boss Corleone(?:\\s+[\\d,.]+.*)?"),BAL_NAME=Pattern.compile("Bal(?:\\s+[\\d,.]+.*)?"),QUEEN_GUARD=Pattern.compile("Queen's Guard(?:\\s+[\\d,.]+.*)?");
    private static final java.util.Map<String,HollowsLandmark> AREAS=new java.util.HashMap<>();
    /** The five Crystal Hollows zones. Regions are recorded as visited, never given a point. */
    static final java.util.List<String> REGIONS=java.util.List.of("Jungle","Mithril Deposits","Goblin Holdout","Precursor Remnants","Magma Fields");
    private static final java.util.Map<String,String> REGION_KEYS=new java.util.HashMap<>();
    // Personal NPC dialogue: anchored at the line start so party/guild/relayed text cannot match.
    private static final Pattern DIALOGUE=Pattern.compile("^\\[NPC\\] ([^:]{2,40}):");
    static {
        for(var kind:values())AREAS.put(key(kind.title),kind);
        AREAS.put("kingyolkar",KING);AREAS.put("bosscorleone",CORLEONE);
        for(String region:REGIONS)REGION_KEYS.put(key(region),region);
    }
    static String region(String text){return REGION_KEYS.get(key(text));}
    /** The landmark whose NPC is speaking. Dialogue proves contact, not where that NPC stands. */
    static HollowsLandmark dialogue(String text){
        var match=DIALOGUE.matcher(clean(text));
        return match.find()?named(match.group(1).strip()):null;
    }
    static String clean(String text){return text==null?"":FORMAT.matcher(text).replaceAll("").replace('’','\'').strip();}
    static String key(String text){return NON_LETTERS.matcher(MARKS.matcher(Normalizer.normalize(clean(text),Normalizer.Form.NFD)).replaceAll("").toLowerCase(Locale.ROOT)).replaceAll("");}
    static HollowsLandmark area(String text){return AREAS.get(key(text));}
    static HollowsLandmark npc(String text){
        String name=LEVEL.matcher(LEADING.matcher(clean(text)).replaceFirst("")).replaceFirst("");
        var kind=named(name);if(kind!=null)return kind;
        if(CORLEONE_NAME.matcher(name).matches())return CORLEONE;
        if(BAL_NAME.matcher(name).matches())return BAL;
        if(QUEEN_GUARD.matcher(name).matches())return QUEEN;
        return null;
    }
    private static HollowsLandmark named(String name){
        if(name.equals("King Yolkar"))return KING;
        if(name.equals("Golden Dragon"))return DRAGON;
        if(name.equals("Kalhuiki Door Guardian"))return TEMPLE;
        if(name.equals("Professor Robot"))return CITY;
        if(KEEPER.matcher(name).matches())return DIVAN;
        return null;
    }
    static String server(Iterable<String> lines){
        for(String line:lines){var match=SERVER.matcher(clean(line));if(match.find())return match.group().toLowerCase(Locale.ROOT);}
        return "";
    }
}
