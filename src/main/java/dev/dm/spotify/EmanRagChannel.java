package dev.dm.spotify;

import java.util.regex.Pattern;

/** Read the remaining charge from an owned server action bar, not from party chat. */
final class EmanRagChannel {
    private static final Pattern REMAINING=Pattern.compile("(?:^|\\s)CASTING IN\\s+(\\d+(?:\\.\\d+)?)\\s*s(?:$|[^A-Za-z])",Pattern.CASE_INSENSITIVE);
    static double remaining(String text,boolean overlay,boolean own){
        if(!overlay||!own)return Double.NaN;
        var m=REMAINING.matcher(RagnarokCooldown.plain(text));
        if(!m.find())return Double.NaN;
        try{double seconds=Double.parseDouble(m.group(1));return seconds>=0&&seconds<=3?seconds:Double.NaN;}
        catch(NumberFormatException ignored){return Double.NaN;}
    }
}
