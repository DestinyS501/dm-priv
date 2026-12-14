package dev.dm.spotify;

/** One queued use per draw, then a conservative server-time refresh while held. No slot switching. */
final class KatanaCycle {
    static final double PERIOD=4.1;
    enum Status { IDLE, DELAY, BUSY, REQUESTED, ACTIVATED, COOLDOWN, UNCONFIRMED, MANA }
    interface Driver { boolean use(); }
    private String held="";
    private int boss=-1,tick,due;
    private double next,requested=-100,confirmed=-100,lastServer=-1;
    private boolean pending,unconfirmed,mana;
    Status status=Status.IDLE;
    void reset(){held="";boss=-1;tick=due=0;next=0;requested=confirmed=-100;lastServer=-1;pending=unconfirmed=mana=false;status=Status.IDLE;}
    void step(int own,String key,boolean ready,boolean canUse,int delay,double server,double wall,Driver driver){
        if(lastServer>=0&&server<lastServer-.01)reset();lastServer=server;tick++;
        if(own<0||key==null||!ready){held="";boss=-1;status=Status.IDLE;return;}
        if(!key.equals(held)||own!=boss){held=key;boss=own;due=tick+Math.clamp(delay,1,2);}
        if(pending&&wall-requested>=1.5){pending=false;unconfirmed=true;}
        if(tick<due){status=Status.DELAY;return;}
        if(server<next){status=pending?Status.REQUESTED:wall-confirmed<.9?Status.ACTIVATED:mana?Status.MANA:unconfirmed?Status.UNCONFIRMED:Status.COOLDOWN;return;}
        if(!canUse){status=Status.BUSY;return;}
        if(driver.use()){
            attempt(server,wall);
        }else status=Status.BUSY;
    }
    boolean recent(double wall){return wall>=requested&&wall-requested<2;}
    void attempt(double server,double wall){
        if(server<next)return;
        next=server+PERIOD;requested=wall;pending=true;unconfirmed=mana=false;status=Status.REQUESTED;
    }
    void confirm(double server,double wall){
        // Only a new local use can confirm. Persistent old action bars cannot start another cooldown.
        if(!(pending||unconfirmed)||!recent(wall)||wall-confirmed<.25)return;
        confirmed=wall;next=Math.max(next,server+PERIOD);pending=unconfirmed=mana=false;status=Status.ACTIVATED;
    }
    void reject(double seconds,boolean noMana,double server,double wall){
        if(!recent(wall))return;
        next=Math.max(next,server+Math.clamp(seconds,.25,30));pending=unconfirmed=false;mana=noMana;
        status=noMana?Status.MANA:Status.COOLDOWN;
    }
    double remaining(double server){return Math.max(0,next-server);}
}
