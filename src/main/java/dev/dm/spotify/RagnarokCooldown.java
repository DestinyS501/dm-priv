package dev.dm.spotify;

import java.util.regex.Pattern;

/** Own server ability cues only. Monotonic elapsed time, like SkyHanni's item cooldowns. */
final class RagnarokCooldown {
    static final double SECONDS=20;
    private static final Pattern CAST=Pattern.compile("(?:^|[^A-Z])CASTING IN(?:\\s|$)");
    private static final Pattern MANA=Pattern.compile("(?i)-[\\d,.]+\\s*(?:✎\\s*)?Mana\\s*\\(Ragnaroc?k(?: Axe)?\\)");
    private static final Pattern USED=Pattern.compile("(?i)^Used Ragnaroc?k(?: Axe)?!(?:\\s*\\([\\d,.]+ Mana\\))?$");
    private static final Pattern DENIED=Pattern.compile("(?i)^(?:This ability is on cooldown for|You must wait) ([\\d.]+)s(?:\\.|!| before using this ability again!)?$");
    private long end,attempt;
    private boolean known,attempted;
    void attempt(long now){attempt=now;attempted=true;}
    boolean recent(long now){return attempted&&now>=attempt&&now-attempt<5_000_000_000L;}
    static boolean confirms(String text,boolean overlay,boolean ownContext){
        String s=plain(text);
        return USED.matcher(s).matches() || overlay&&(MANA.matcher(s).find()||ownContext&&CAST.matcher(s).find());
    }
    static String plain(String s){return s==null?"":s.replaceAll("§.","").trim();}
    void observe(String text,boolean overlay,boolean holding,long now){
        if(confirms(text,overlay,holding||recent(now))){
            // The casting action bar is rebroadcast. It must never extend this use's cooldown.
            if(!known||remaining(now)<=0){known=true;end=now+20_000_000_000L;}
            return;
        }
        if(!overlay&&holding&&recent(now)){
            var m=DENIED.matcher(plain(text));
            if(m.matches())try{
                double seconds=Double.parseDouble(m.group(1));
                if(Double.isFinite(seconds)&&seconds>0&&seconds<=SECONDS){known=true;end=now+(long)(seconds*1e9);}
            }catch(NumberFormatException ignored){}
        }
        // Cancellation consumes the cooldown too; don't clear or restart it.
    }
    boolean known(){return known;}
    double remaining(long now){return known?Math.max(0,(end-now)/1e9):0;}
    void clear(){known=attempted=false;end=attempt=0;}
}
