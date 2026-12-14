package dev.dm.spotify;

/** A short, real-time notification on each observed instruction change. */
final class EmanSkipPrompt {
    record Text(String title,String subtitle){}
    private EmanSkipState.Cue cue=EmanSkipState.Cue.NONE;
    private long startedNs;
    void observe(EmanSkipState.Cue next,long nowNs){
        if(next!=cue){cue=next;startedNs=nowNs;}
    }
    double alpha(long nowNs,double seconds){
        if(cue==EmanSkipState.Cue.NONE||nowNs<startedNs)return 0;
        double elapsed=(nowNs-startedNs)/1e9;
        double duration=EmanSkipState.finite(seconds,1,.4,2.5);
        if(elapsed>=duration)return 0;
        return Math.min(1,Math.min(elapsed/.06,(duration-elapsed)/.18));
    }
    void clear(){cue=EmanSkipState.Cue.NONE;startedNs=0;}
    static Text text(EmanSkipState.Cue cue,int shots){
        return switch(cue){
            case RAG->new Text("USE RAG AXE","Activate Ragnarock");
            case HOLD_RAG->new Text("HOLD RAG AXE","Keep the axe equipped until the cast finishes");
            case WAIT_RAG->new Text("WAIT FOR RAG","Keep the axe equipped; waiting for activation");
            case RAG_UNCONFIRMED->new Text("RAG UNCONFIRMED","Check the buff before swapping");
            case RAG_CASTED->new Text("RAG CASTED","Swap to Thermo + Tiger; prepare FT");
            case PREPARE_FT->new Text("THERMO + TIGER","Prepare your FT Terminator");
            case FT->new Text("SHOOT FT TERM","Aim for "+Math.clamp(shots,1,8)+" shots, then Duplex");
            case DUPLEX->new Text("USE DUPLEX TERM","Keep arrows on the boss; clear the shield");
            case CRIMSON->new Text("CRIMSON + GDRAG","Swap loadout and confirm your pet");
            case KATANA->new Text("DPS WITH KATANA","Watch for the next shield");
            default->new Text("","");
        };
    }
}
