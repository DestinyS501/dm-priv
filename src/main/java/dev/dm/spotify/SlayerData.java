package dev.dm.spotify;

import java.util.*;
import java.util.regex.*;

/** Strict full-line patterns: never consume a player's chat or unrelated drop notifications. */
final class SlayerData {
    enum Kind {
        ZOMBIE("Zombie","Revenant Horror","REVENANT_HORROR"),
        SPIDER("Spider","Tarantula Broodfather","TARANTULA_BROODFATHER"),
        WOLF("Wolf","Sven Packmaster","SVEN_PACKMASTER"),
        ENDERMAN("Enderman","Voidgloom Seraph","VOIDGLOOM_SERAPH"),
        BLAZE("Blaze","Inferno Demonlord","INFERNO_DEMONLORD"),
        VAMPIRE("Vampire","Riftstalker Bloodfiend","RIFTSTALKER_BLOODFIEND");
        final String label,boss,api;
        Kind(String label,String boss,String api){this.label=label;this.boss=boss;this.api=api;}
        static Kind find(String name){
            for(var k:values())if(k.label.equalsIgnoreCase(name)||k.boss.equals(name)||k.api.equals(name))return k;
            return null;
        }
    }
    static final Pattern LEVEL=Pattern.compile("^(Zombie|Spider|Wolf|Enderman|Blaze|Vampire) Slayer LVL (\\d+) - (?:Next LVL in ([\\d,]+) XP!|LVL MAXED OUT!)$");
    static final Pattern METER=Pattern.compile("^RNG Meter - ([\\d,]+) Stored XP$");
    static final Pattern SELECT=Pattern.compile("^You set your (.+) RNG Meter to drop (.+)!$");
    static final Pattern RESET=Pattern.compile("^You reset your selected drop for your (.+) RNG Meter!$");
    static final Pattern TIMERS=Pattern.compile("^\\[SkyHanni\\] (?:It took .+ to kill (?:Revenant Horror|Tarantula Broodfather|Sven Packmaster|Voidgloom Seraph|Inferno Demonlord|Riftstalker Bloodfiend) \\d|Slayer quest took .+ to complete\\.)$");
    static final Pattern HEAL=Pattern.compile("^Your Slayer Kill gave you [\\d,]+ HP healing for \\d+ seconds!$");
    private static final Pattern FORMATTING=Pattern.compile("§.");
    private static final Pattern COLLAPSED=Pattern.compile(" \\(\\d+\\)$");
    static String clean(String text){
        String clean=text.indexOf('§')<0?text:FORMATTING.matcher(text).replaceAll("");
        return COLLAPSED.matcher(clean.replace('\u00a0',' ').trim()).replaceAll("");
    }
    static boolean hiddenLine(String text){
        String s=clean(text);
        if(s.toLowerCase(Locale.ROOT).contains("nopo"))return false;
        return s.equals("SLAYER QUEST COMPLETE!")||LEVEL.matcher(s).matches()
            ||TIMERS.matcher(s).matches()||HEAL.matcher(s).matches();
    }
    static long number(String text){return Long.parseLong(text.replace(",",""));}
    static final class Stats {
        long meter=-1,xp=-1,goal=-1,toNext=-1,delta,deltaAt,meterAt;
        String item="";
        int level=-1;
        boolean goalKnown;
        final SlayerRate rate=new SlayerRate();
    }
    final Map<Kind,Stats> values=new EnumMap<>(Kind.class);
    Kind current;
    private boolean pendingCompletion;
    private long completionAt;
    void resetRates(){pendingCompletion=false;for(var v:values.values())v.rate.clear();}
    Stats stats(Kind type){return values.computeIfAbsent(type,k->new Stats());}
    void observe(String text,long now){
        for(String line:text.split("\\R"))observeLine(line,now);
    }
    private void observeLine(String text,long now){
        String s=clean(text);
        if(s.equals("SLAYER QUEST COMPLETE!")){pendingCompletion=true;completionAt=now;return;}
        Matcher m=LEVEL.matcher(s);
        if(m.matches()){
            current=Kind.find(m.group(1));var v=stats(current);v.level=Integer.parseInt(m.group(2));
            v.toNext=m.group(3)==null?-1:number(m.group(3));
            if(pendingCompletion&&now>=completionAt&&now-completionAt<10_000_000_000L)v.rate.kill(now);
            pendingCompletion=false;return;
        }
        m=METER.matcher(s);
        if(m.matches()&&current!=null){var v=stats(current);v.meter=number(m.group(1));v.meterAt=now;v.rate.meter(v.meter,now);return;}
        m=SELECT.matcher(s);
        if(m.matches()){
            var k=Kind.find(m.group(1));if(k!=null){current=k;var v=stats(k);v.item=m.group(2);v.goal=-1;v.goalKnown=true;}return;
        }
        m=RESET.matcher(s);
        if(m.matches()){
            var k=Kind.find(m.group(1));if(k!=null){current=k;var v=stats(k);v.item="";v.goal=-1;v.goalKnown=true;}
        }
    }
    void updateXp(Kind type,long xp,long now){
        if(xp<0)return;
        var v=stats(type);
        if(v.xp>=0&&xp>v.xp){v.delta=xp-v.xp<=10_000?xp-v.xp:0;v.deltaAt=now;}
        if(xp<v.xp)v.delta=0;
        v.xp=xp;
    }
    static double ratio(long current,long goal){
        return goal<=0||current<0?0:Math.clamp((double)current/goal,0,1);
    }
}
