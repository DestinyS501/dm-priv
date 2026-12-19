package dev.dm.spotify;

/** Observed mount lifecycle only; no combat instructions or guessed phase completion. */
final class VoidgloomLaserPhase {
    // Full mounted phase, including wind-up; matches the installed SkyHanni timer reference.
    static final double DEFAULT_SECONDS=8.2;
    private int boss=-1,mount=-1;
    private double start;
    private boolean active,known;
    void observe(int ownBoss,int vehicle,int clientAge,double serverNow){
        if(ownBoss<0||!Double.isFinite(serverNow)){clear();return;}
        if(boss!=ownBoss){clear();boss=ownBoss;}
        if(vehicle<0){active=false;return;}
        if(vehicle!=mount){
            mount=vehicle;known=clientAge>=0&&clientAge<=12;
            // Only compensate a freshly observed mount, never guess from an old entity's age.
            start=serverNow-(known?clientAge/20d:0);
        }
        active=true;
    }
    boolean active(){return active;}
    double remaining(double now,double estimate){return active&&known&&Double.isFinite(now)?Math.clamp(seconds(estimate)-(now-start),0,seconds(estimate)):Double.NaN;}
    static double seconds(double n){return Double.isFinite(n)?Math.clamp(n,6,10):DEFAULT_SECONDS;}
    void clear(){boss=mount=-1;active=known=false;start=0;}
}
