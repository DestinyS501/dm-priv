package dev.dm.spotify;

import java.util.regex.Pattern;

/** Five-second presentation estimate from own server ability cues, not input alone. */
final class FireVeilTimeline {
    static final double SECONDS=5;
    private static final Pattern MANA=Pattern.compile("(?i)(?:^|\\s)-[\\d,.]+\\s*(?:✎\\s*)?Mana\\s*\\(Fire Veil\\)");
    private static final Pattern USED=Pattern.compile("(?i)^Used Fire Veil!(?:\\s*\\([\\d,.]+ Mana\\))?$");
    private static final Pattern FAILED=Pattern.compile("(?i)^(?:Not enough mana!?|You do not have enough mana.*|This ability is (?:currently )?on cooldown.*|You must wait .+ before using this ability again!)$");
    private long attemptedAt,castAt,lastFlame;
    private boolean pending,known,sawFlame;
    void attempt(long now){attemptedAt=now;pending=true;}
    boolean pending(long now){return pending&&now>=attemptedAt&&now-attemptedAt<=2_000_000_000L;}
    boolean active(long now){return known&&now>=castAt&&now-castAt<5_000_000_000L;}
    double remaining(long now){return active(now)?(5_000_000_000L-(now-castAt))/1e9:0;}
    static boolean confirms(String raw,boolean overlay){
        String text=RagnarokCooldown.plain(raw);
        return USED.matcher(text).matches()||overlay&&MANA.matcher(text).find();
    }
    void message(String raw,boolean overlay,long now){
        if(confirms(raw,overlay)){
            // A second real input can refresh an active veil; repeated action bars cannot.
            if((!known||pending(now))&&(!known||now-castAt>250_000_000L))cast(now);
        }else if(pending(now)&&FAILED.matcher(RagnarokCooldown.plain(raw)).matches())pending=false;
    }
    void flame(long now){
        // Existing veils emit particles continuously. They cannot prove that a recast succeeded.
        boolean newBurst=!sawFlame||now-lastFlame>750_000_000L;
        sawFlame=true;lastFlame=now;
        if(pending(now)&&!active(now)&&newBurst)cast(now);
    }
    private void cast(long now){castAt=now;known=true;pending=false;}
    void clear(){known=pending=sawFlame=false;attemptedAt=castAt=lastFlame=0;}
}
