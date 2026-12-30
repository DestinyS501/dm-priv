package dev.dm.spotify;

import com.google.gson.*;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Style;
import java.util.*;

/** Reads user /shwords data without editing it or bundling any personal replacements. */
final class WordImport {
    record Result(List<WordRule> rules,int skipped) {}
    static List<WordRule> read(String json){return parse(json).rules();}
    static Result parse(String json){
        var root=JsonParser.parseString(json).getAsJsonObject();var array=root.getAsJsonArray("modifiedWords");if(array==null)throw new JsonParseException("No SkyHanni word list");
        var result=new ArrayList<WordRule>();int skipped=0;
        for(var el:array){
            try{
                if(result.size()>=WordEngine.MAX_RULES||!el.isJsonObject()){skipped++;continue;}var o=el.getAsJsonObject();
                if(!o.has("phrase")||!o.has("replacement")||!o.get("phrase").isJsonPrimitive()||!o.get("replacement").isJsonPrimitive()||!o.getAsJsonPrimitive("phrase").isString()||!o.getAsJsonPrimitive("replacement").isString()){skipped++;continue;}
                String originalFind=o.get("phrase").getAsString(),originalReplacement=o.get("replacement").getAsString();
                String find=originalFind.replace("&&","§"),replacement=originalReplacement.replace("&&","§");
                // Colour-qualified finds need styled matching; never silently broaden or truncate them.
                if(find.isEmpty()||find.length()>256||find.indexOf('§')>=0||replacement.length()>512||find.contains("\n")||find.contains("\r")||replacement.contains("\n")||replacement.contains("\r")){skipped++;continue;}
                var r=new WordRule();r.find=find;r.replacement=replacement;r.colour=WordRule.Colour.ORIGINAL;r.enabled=!o.has("enabled")||o.get("enabled").getAsBoolean();r.caseSensitive=o.has("caseSensitive")&&!o.get("caseSensitive").isJsonNull()&&o.get("caseSensitive").getAsBoolean();
                r.importKey="skyhanni:"+originalFind+"\u0000"+originalReplacement+"\u0000"+r.caseSensitive;
                if(replacement.length()>=2&&replacement.charAt(0)=='§'&&replacement.indexOf('§',2)<0){var colour=ChatFormatting.getByCode(replacement.charAt(1));var textColour=colour==null?null:Style.EMPTY.applyLegacyFormat(colour).getColor();if(textColour!=null){r.rgb=textColour.getValue();r.colour=WordRule.Colour.SOLID;r.replacement=replacement.substring(2);}}
                r.removeText=replacement.isEmpty()||ChatFormatting.stripFormatting(replacement).isEmpty();r.sanitize();result.add(r);
            }catch(RuntimeException ex){skipped++;}
        }
        return new Result(List.copyOf(result),skipped);
    }
    static int merge(List<WordRule> existing,List<WordRule> incoming){
        var known=new HashSet<String>();for(var r:existing)if(!r.importKey.isEmpty())known.add(r.importKey);
        int added=0;for(var r:incoming){
            if(existing.size()>=WordEngine.MAX_RULES)break;
            boolean sameFind=existing.stream().anyMatch(old->old.caseSensitive==r.caseSensitive&&old.wholeWord==r.wholeWord&&(r.caseSensitive?old.find.equals(r.find):old.find.equalsIgnoreCase(r.find)));
            if(!sameFind&&known.add(r.importKey)){existing.add(r.copy());added++;}
        }return added;
    }
}
