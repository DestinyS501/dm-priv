package dev.dm.spotify;

import java.util.regex.Pattern;

/**
 * Only personal server Slayer-spawn/cocoon messages can arm this short-lived visual cue.
 * Each encounter shows BOSS SPAWNED once and COCOON once; repeated confirmations of the
 * same event never restart or extend its timer, even after the boss is finished. A new
 * encounter (decided by {@link SlayerSpawnPhase#encounter()}, a quest start or a different
 * boss) always gets a fresh one.
 */
final class SlayerSpawnCue {
    private static final Pattern SPAWN=Pattern.compile("^SLAYER BOSS[:!] (?:The )?(Revenant Horror|Atoned Horror|Tarantula Broodfather|Sven Packmaster|Voidgloom Seraph|Inferno Demonlord|Riftstalker Bloodfiend) (?:has )?spawned!$");
    static final long DEFAULT_DURATION=1_500_000_000L;
    private long duration=DEFAULT_DURATION;
    private String boss;
    private long since;
    private boolean cocooned;
    // Encounter state: what this encounter has already shown.
    private boolean spawnShown,cocoonShown;
    static String parse(String line){
        var match=SPAWN.matcher(SlayerData.clean(line));return match.matches()?match.group(1):null;
    }
    static boolean isCocoon(String line){
        String clean=SlayerData.clean(line);
        return clean.equals("YOU COCOONED YOUR SLAYER BOSS")||clean.equals("YOU COCOONED YOUR SLAYER BOSS!");
    }
    static boolean questBoundary(String clean){
        return clean.equals("SLAYER QUEST STARTED!")||clean.equals("SLAYER QUEST COMPLETE!")||clean.equals("SLAYER QUEST FAILED!");
    }
    /** Saved seconds; a missing (0) or invalid value from an older settings file becomes 1.5s. */
    static double validSeconds(double seconds){return Double.isFinite(seconds)&&seconds>=0.5?Math.min(10,seconds):1.5;}
    /** Display length in nanoseconds; applies to the next and current display. */
    void duration(long nanos){duration=Math.max(250_000_000L,nanos);}
    long duration(){return duration;}
    boolean observe(String text,long now){
        boolean triggered=false;
        for(String line:text.split("\\R")){
            String clean=SlayerData.clean(line);
            // Only a quest start proves a new boss; completion keeps duplicate suppression for late messages.
            if(clean.equals("SLAYER QUEST STARTED!")){newEncounter();continue;}
            if(questBoundary(clean))continue;
            if(isCocoon(line)){
                if(cocoonShown)continue; // Duplicate cocoon confirmation.
                cocoonShown=true;spawnShown=true;
                start(boss==null?"Your Slayer Boss":boss,now,true);triggered=true;continue;
            }
            String parsed=parse(line);
            if(parsed==null)continue;
            if(spawnShown){
                // Confirmation of the early cue, or a duplicate (even after a cocoon): keep the running timer.
                if(parsed.equals(boss)||"Your Slayer Boss".equals(boss)){boss=parsed;continue;}
                newEncounter(); // A different boss without a quest boundary is a new encounter.
            }
            spawnShown=true;start(parsed,now,false);triggered=true;
        }
        return triggered;
    }
    /** Personal sidebar completion precedes the spawn animation; show then, once per encounter. */
    boolean early(long now){
        if(spawnShown)return false;
        spawnShown=true;start("Your Slayer Boss",now,false);return true;
    }
    /** A genuinely new boss: it may show again. The display already running keeps its own timer. */
    void newEncounter(){spawnShown=cocoonShown=false;}
    void show(String name,long now){spawnShown=true;cocoonShown=false;start(name,now,false);}
    private void start(String name,long now,boolean cocoon){boss=name;since=now;cocooned=cocoon;}
    void clear(){boss=null;since=0;cocooned=false;spawnShown=cocoonShown=false;}
    String boss(){return boss;}
    boolean cocooned(){return cocooned;}
    String headline(){return cocooned?"COCOON":"BOSS SPAWNED";}
    double opacity(long now){
        if(boss==null||now<since)return 0;
        long elapsed=now-since;
        if(elapsed>=duration)return 0;
        long in=Math.min(120_000_000L,duration/4),out=Math.min(250_000_000L,duration/4);
        if(elapsed<in)return (double)elapsed/in;
        if(elapsed<duration-out)return 1;
        return (double)(duration-elapsed)/out;
    }
}
