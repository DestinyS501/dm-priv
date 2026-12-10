package dev.dm.spotify;

/** One client-thread reply slot, spaced from the trigger and subsequent outgoing chat. */
final class PartyReplyQueue {
    static final long GAP=2_000_000_000L,MAX_AGE=12_000_000_000L;
    private Object connection;
    private String command;
    private long triggeredAt,lastActivity;
    void activity(long now){lastActivity=now;}
    boolean waiting(){return command!=null;}
    boolean offer(Object connection,String command,long triggeredAt){
        if(waiting())return false;
        this.connection=connection;this.command=command;this.triggeredAt=triggeredAt;
        return true;
    }
    String take(Object current,boolean onHypixel,long now){
        if(!waiting())return null;
        if(current!=connection||!onHypixel||now-triggeredAt>=MAX_AGE){clear();return null;}
        if(now-triggeredAt<GAP||now-lastActivity<GAP)return null;
        String ready=command;clear();return ready;
    }
    void clear(){connection=null;command=null;triggeredAt=0;}
}
