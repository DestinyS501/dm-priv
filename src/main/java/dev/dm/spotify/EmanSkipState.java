package dev.dm.spotify;

/** One advisory sequence per owned boss. Inputs are observations; this class never performs actions. */
final class EmanSkipState {
    enum Cue { NONE, RAG, HOLD_RAG, WAIT_RAG, RAG_UNCONFIRMED, RAG_CASTED, PREPARE_FT, FT, DUPLEX, CRIMSON, KATANA }
    record Plan(double laserSeconds,double ftLead,double ftWindow,double swapLead){
        Plan {
            laserSeconds=finite(laserSeconds,8.2,6,10);
            swapLead=finite(swapLead,.65,0,1.5);
            ftLead=finite(ftLead,3,swapLead+.5,Math.min(5,laserSeconds-3.2));
            ftWindow=finite(ftWindow,1,.25,ftLead-swapLead-.15);
        }
    }
    private int boss=-1,mount=-1;
    private boolean started,finished,exited,cast,cancelled,confirmed;
    private double start,exit,castEnd,confirmedAt;
    static double finite(double n,double fallback,double lo,double hi){return Math.clamp(Double.isFinite(n)?n:fallback,lo,hi);}
    void boss(int id){if(boss!=id){clear();boss=id;}}
    void mount(int id,int clientAge,double now){
        if(boss<0||finished)return;
        if(!started){
            // Enabling half way through a laser must not produce a late "use Rag" instruction.
            if(clientAge>12){finished=true;return;}
            started=true;mount=id;start=now-Math.max(0,clientAge)/20d;return;
        }
        if(id!=mount){finished=true;}else exited=false;
    }
    void unmounted(double now){if(started&&!finished&&!exited){exited=true;exit=now;}}
    void rag(double now){if(!cast)rag(now,3);}
    void rag(double now,double remaining){
        if(!started||finished||exited||cancelled||confirmed||!Double.isFinite(remaining)||remaining<0||remaining>3)return;
        // Later progress may shorten an overestimate, but duplicates never extend or restart it.
        double end=now+remaining+.05;
        if(!cast){cast=true;castEnd=end;}else castEnd=Math.min(castEnd,end);
    }
    boolean confirmRag(double now,boolean recentUse){
        if(!active()||cancelled||confirmed||(!cast&&!recentUse)||!Double.isFinite(now)||(exited&&now-exit>4))return false;
        if(cast&&now>castEnd+5)return false;
        cast=confirmed=true;confirmedAt=now;return true;
    }
    void cancelRag(){if(cast&&!confirmed){cancelled=true;}}
    boolean active(){return started&&!finished;}
    boolean casting(double now){return cast&&!cancelled&&!confirmed&&now<=castEnd+5;}
    boolean ragConfirmed(){return confirmed;}
    boolean ragSeen(){return cast;}
    boolean ragCancelled(){return cancelled;}
    boolean exited(){return exited;}
    double remaining(double now,Plan p){return Math.max(0,p.laserSeconds-(now-start));}
    double castRemaining(double now){return Math.max(0,castEnd-now);}
    Cue cue(double now,int hits,Plan p){
        if(!active())return Cue.NONE;
        // Time can tell us a charge may be done; only the server activation signal can confirm it.
        if(cast&&!cancelled&&!confirmed){
            if(now>castEnd+5)return Cue.RAG_UNCONFIRMED;
            return now<castEnd?Cue.HOLD_RAG:Cue.WAIT_RAG;
        }
        // Even a late activation gets a brief completion cue before urgent phase instructions resume.
        if(confirmed&&now-confirmedAt<.35)return Cue.RAG_CASTED;
        if(exited){if(now-exit>4)return Cue.NONE;return hits!=0?(cast?Cue.DUPLEX:Cue.NONE):Cue.KATANA;}
        double remaining=remaining(now,p);
        if(remaining<=p.swapLead)return Cue.CRIMSON;
        if(remaining<=p.ftLead-p.ftWindow)return cast?Cue.DUPLEX:Cue.NONE;
        if(remaining<=p.ftLead)return Cue.FT;
        return confirmed?Cue.RAG_CASTED:cast?Cue.PREPARE_FT:Cue.RAG;
    }
    void clear(){boss=mount=-1;started=finished=exited=cast=cancelled=confirmed=false;start=exit=castEnd=confirmedAt=0;}
}
