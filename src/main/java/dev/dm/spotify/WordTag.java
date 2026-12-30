package dev.dm.spotify;

import net.minecraft.network.chat.Style;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Internal render marker survives vanilla's line/composite wrappers, then is removed at the sink. */
final class WordTag {
    private static final String PREFIX="\u0000dmwords-"+UUID.randomUUID()+":";
    private static final Map<String,WordTag> CACHE=new LinkedHashMap<>(128,.75f,true){@Override protected boolean removeEldestEntry(Map.Entry<String,WordTag> e){return size()>512;}};
    final WordRule.Colour mode;final double speed;final int phase;final String insertion;
    private WordTag(WordRule.Colour mode,double speed,int phase,String insertion){this.mode=mode;this.speed=speed;this.phase=phase;this.insertion=insertion;}
    static Style mark(Style style,WordRule rule,int phase){
        String prior=style.getInsertion();String encoded=prior==null?"-":Base64.getUrlEncoder().withoutPadding().encodeToString(prior.getBytes(StandardCharsets.UTF_8));
        String key=PREFIX+rule.colour.ordinal()+":"+Double.toHexString(rule.speed)+":"+phase+":"+encoded;
        synchronized(CACHE){CACHE.put(key,new WordTag(rule.colour,rule.speed,phase,prior));}
        return style.withInsertion(key);
    }
    static WordTag read(Style style){
        String key=style.getInsertion();if(key==null||!key.startsWith(PREFIX))return null;
        synchronized(CACHE){var known=CACHE.get(key);if(known!=null)return known;}
        try{var fields=key.substring(PREFIX.length()).split(":",4);int mode=Integer.parseInt(fields[0]);double speed=Double.valueOf(fields[1]);int phase=Integer.parseInt(fields[2]);
            if(mode<0||mode>=WordRule.Colour.values().length||!Double.isFinite(speed)||speed<.02||speed>2)return null;
            String insertion=fields[3].equals("-")?null:new String(Base64.getUrlDecoder().decode(fields[3]),StandardCharsets.UTF_8);var parsed=new WordTag(WordRule.Colour.values()[mode],speed,phase,insertion);synchronized(CACHE){CACHE.put(key,parsed);}return parsed;
        }catch(RuntimeException e){return null;}
    }
    Style resolve(Style style,double seconds,int index){var clean=style.withInsertion(insertion);return mode==WordRule.Colour.RAINBOW?clean.withColor(WordEngine.rainbow(seconds,speed,index+phase)):clean;}
}
