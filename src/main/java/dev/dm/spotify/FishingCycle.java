package dev.dm.spotify;

/** One owned fishing sequence. No coroutines, held keys, background tasks or unbounded retries. */
final class FishingCycle {
    enum Ability {
        HYPERION("Hyperion / Wither Blade",true),FIRE_VEIL_WAND("Fire Veil Wand",false),SOUL_WHIP("Soul Whip",false),FLAMING_FLAY("Flaming Flay",false);
        final String title;final boolean aimDown;
        Ability(String title,boolean aimDown){this.title=title;this.aimDown=aimDown;}
        boolean matches(String id){return name().equals(id)||this==HYPERION&&java.util.Set.of("SCYLLA","ASTRAEA","VALKYRIE").contains(id);}
    }
    record Options(boolean pull,boolean recast,boolean recovery,boolean ability,int pullDelay,int recastDelay,int recastVariance,int recoveryInterval,int clicks,int abilityDelay,Ability type,boolean backupRecast,double backupDelay){
        Options(boolean pull,boolean recast,boolean recovery,boolean ability,int pullDelay,int recastDelay,int recastVariance,int recoveryInterval,int clicks,int abilityDelay,Ability type){this(pull,recast,recovery,ability,pullDelay,recastDelay,recastVariance,recoveryInterval,clicks,abilityDelay,type,true,3);}
    }
    interface Driver {
        boolean ready();int slot();String identity(int slot);boolean rod(int slot);String itemId(int slot);
        int hook();boolean fluid();float yaw();float pitch();void aim(float yaw,float pitch);void select(int slot);boolean use();default boolean canUse(){return true;}default boolean hookedCreature(){return false;}
    }
    enum Phase { IDLE,PULL,WAIT_REEL,RECAST,WAIT_CAST,SWAP,USE,RESTORE,CLEAR_HOOK }
    private Phase phase=Phase.IDLE;
    private int rodSlot=-1,weaponSlot=-1,hook=-1,bitten=-1,caught=-1,casts,remaining;
    private String rodIdentity="",weaponIdentity="";
    private boolean session,pendingCatch,ownPull,aimOwned,failed;
    private long due,lastSeenTick,lastSeenAt,deadline,backupAt,cocoonUntil;
    private boolean backupUsed;
    private final java.util.ArrayDeque<Long> eelCocoons=new java.util.ArrayDeque<>();
    private long lastEelCue=Long.MIN_VALUE,lastEelCocoon=Long.MIN_VALUE;
    private boolean cocoonCleanup;
    private float yaw,pitch,ownYaw,ownPitch;
    private String status="Cast your rod to start.";
    Phase phase(){return phase;}boolean busy(){return phase!=Phase.IDLE;}boolean session(){return session;}String status(){return status;}
    private boolean rodValid(Driver d){return rodSlot>=0&&d.rod(rodSlot)&&rodIdentity.equals(d.identity(rodSlot));}
    private boolean weaponValid(Driver d){return weaponSlot>=0&&weaponIdentity.equals(d.identity(weaponSlot));}
    private boolean aiming(Driver d){return Math.abs(wrap(d.yaw()-ownYaw))<.8&&Math.abs(d.pitch()-ownPitch)<.8;}
    private static float wrap(float value){value%=360;if(value>180)value-=360;if(value< -180)value+=360;return value;}
    private static int recastDelay(Options o){return o.recastDelay+(o.recastVariance>0?java.util.concurrent.ThreadLocalRandom.current().nextInt(o.recastVariance+1):0);}
    void reset(){phase=Phase.IDLE;session=false;pendingCatch=false;ownPull=false;aimOwned=false;failed=false;rodSlot=weaponSlot=hook=bitten=caught=-1;rodIdentity=weaponIdentity="";casts=remaining=0;backupAt=cocoonUntil=0;backupUsed=false;eelCocoons.clear();lastEelCue=lastEelCocoon=Long.MIN_VALUE;cocoonCleanup=false;status="Cast your rod to start.";}
    void cancel(Driver d,String reason){try{restore(d);}finally{reset();status=reason;}}
    private void restore(Driver d){
        if(weaponSlot>=0&&d.slot()==weaponSlot&&weaponValid(d)&&rodValid(d))d.select(rodSlot);
        if(aimOwned&&aiming(d))d.aim(yaw,pitch);
        aimOwned=false;weaponSlot=-1;weaponIdentity="";
    }
    void bite(int ownerHook,long tick,int delay){
        if(!session||phase!=Phase.IDLE||ownerHook!=hook||hook<0||bitten==hook)return;
        bitten=hook;phase=Phase.PULL;due=tick+Math.max(0,delay);status="Bite detected.";
    }
    void catchMessage(Driver d,long now){
        // A public/party message or a catch while walking with a weapon cannot claim the hotbar.
        if(!session||now<cocoonUntil||!rodValid(d)||d.slot()!=rodSlot||hook<0||caught==hook||now-lastSeenAt>3_000_000_000L)return;
        caught=hook;pendingCatch=true;ownPull=true;deadline=now+3_000_000_000L;
        if(phase==Phase.PULL)phase=Phase.WAIT_REEL;
    }
    void abilityFailure(){if(phase==Phase.SWAP||phase==Phase.USE||phase==Phase.RESTORE)failed=true;}
    void cocoon(Driver d,Options o,long tick,long now){
        cocoon(d,o,tick,now,false);
    }
    void cocoon(Driver d,Options o,long tick,long now,boolean fireEel){
        if(!session||!d.ready()||!rodValid(d)||now-lastSeenAt>3_000_000_000L)return;
        boolean weaponPhase=phase==Phase.SWAP||phase==Phase.USE||phase==Phase.RESTORE;
        if(d.slot()!=(weaponPhase?weaponSlot:rodSlot))return;
        boolean wasReeling=ownPull||pendingCatch||phase==Phase.PULL||phase==Phase.WAIT_REEL;
        // Keep fishing during the cocoon, then clean up the released Fire Eel after its countdown.
        if(fireEel&&o.ability&&(lastEelCocoon==Long.MIN_VALUE||now-lastEelCocoon>750_000_000L)){
            if(eelCocoons.size()<8)eelCocoons.addLast(now+5_000_000_000L);
            lastEelCocoon=now;
        }
        if(pendingCatch||ownPull||busy())caught=hook;
        pendingCatch=false;failed=false;cocoonUntil=now+1_000_000_000L;
        if(weaponPhase)restore(d);
        if(d.hook()>=0){
            if(wasReeling&&d.hook()==hook){phase=Phase.WAIT_REEL;ownPull=true;deadline=now+3_000_000_000L;}
            else {phase=Phase.IDLE;ownPull=false;}
            status="Fishing.";
        }
        else {phase=Phase.RECAST;due=tick+recastDelay(o);ownPull=true;status="Cocoon caught; continuing fishing.";}
    }
    boolean pendingEel(){return !eelCocoons.isEmpty();}
    void eelSeen(long now){if(pendingEel())lastEelCue=now;}
    private boolean beginAbility(Driver d,Options o,long tick,long now){
        int target=-1;for(int i=0;i<9;i++)if(o.type.matches(d.itemId(i))){target=i;break;}
        if(target<0){status="Ability item not in hotbar; continuing with rod.";return false;}
        weaponSlot=target;weaponIdentity=d.identity(target);yaw=d.yaw();pitch=d.pitch();ownYaw=yaw;ownPitch=pitch;
        d.select(target);remaining=o.clicks;failed=false;phase=Phase.SWAP;due=tick+3;deadline=now+3_000_000_000L;status="Using "+o.type.title+".";
        if(o.type.aimDown)aimOwned=true;return true;
    }
    private void afterAbility(Driver d,Options o,long tick){restore(d);phase=cocoonCleanup?Phase.CLEAR_HOOK:Phase.RECAST;due=tick+o.abilityDelay;ownPull=true;failed=false;}
    void tick(Driver d,Options o,long tick,long now){
        try{advance(d,o,tick,now);}
        catch(RuntimeException e){try{cancel(d,"Paused after an item-use error. Cast again to resume.");}catch(RuntimeException ignored){reset();status="Paused after an item-use error. Cast again to resume.";}}
    }
    private void advance(Driver d,Options o,long tick,long now){
        if(!d.ready()){if(session||busy())cancel(d,"Paused. Cast again after returning to the game.");return;}
        int current=d.hook();
        while(!eelCocoons.isEmpty()&&now-eelCocoons.peekFirst()>25_000_000_000L)eelCocoons.removeFirst();
        if(!o.ability)eelCocoons.clear();
        boolean released=pendingEel()&&now>=eelCocoons.peekFirst()&&(d.hookedCreature()||lastEelCue!=Long.MIN_VALUE&&now-lastEelCue<=1_000_000_000L);
        boolean rodPhase=phase==Phase.IDLE||phase==Phase.PULL||phase==Phase.WAIT_REEL||phase==Phase.RECAST||phase==Phase.WAIT_CAST;
        if(released&&session&&rodPhase&&rodValid(d)&&d.slot()==rodSlot){
            do{eelCocoons.removeFirst();}while(pendingEel()&&now>=eelCocoons.peekFirst());
            if(beginAbility(d,o,tick,now)){cocoonCleanup=true;pendingCatch=false;caught=hook;return;}
        }
        if((phase==Phase.IDLE||phase==Phase.WAIT_CAST)&&current>=0&&d.rod(d.slot())){
            if(session&&(d.slot()!=rodSlot||!rodValid(d))){cancel(d,"Paused after your rod/hotbar change.");return;}
            if(!session||current!=hook){hook=current;bitten=caught=-1;pendingCatch=ownPull=false;casts=0;backupUsed=false;}
            backupAt=0;
            rodSlot=d.slot();rodIdentity=d.identity(rodSlot);session=true;phase=Phase.IDLE;lastSeenAt=now;lastSeenTick=tick;status="Fishing.";return;
        }
        if(!session)return;
        if(current==hook){lastSeenAt=now;lastSeenTick=tick;}
        if(!rodValid(d)){cancel(d,"Rod moved or changed. Cast again to resume.");return;}
        boolean weaponPhase=phase==Phase.SWAP||phase==Phase.USE||phase==Phase.RESTORE;
        int expected=weaponPhase?weaponSlot:rodSlot;
        if(d.slot()!=expected){cancel(d,"Paused after your hotbar change.");return;}
        if(weaponPhase){
            if(!weaponValid(d)){cancel(d,"Ability item changed. Cast again to resume.");return;}
            if(now>deadline){afterAbility(d,o,tick);status="Ability timed out; rod restored.";return;}
            if(aimOwned&&!aiming(d)){cancel(d,"Paused after your aim change.");return;}
            if(failed){afterAbility(d,o,tick);status="Ability rejected; rod restored.";return;}
        }
        switch(phase){
            case IDLE->{
                if(current<0&&o.recast&&o.backupRecast&&!backupUsed){
                    if(backupAt==0)backupAt=now+(long)(o.backupDelay*1e9);
                    if(now>=backupAt){phase=Phase.RECAST;due=tick;status="Bobber missing; delayed recast.";break;}
                }
                if(current<0&&(ownPull||pendingCatch||o.recovery&&tick-lastSeenTick>=o.recoveryInterval)){
                    phase=Phase.RECAST;due=tick+recastDelay(o);
                }
            }
            case PULL->{
                if(!o.pull){phase=Phase.IDLE;return;}
                if(current!=hook){phase=Phase.RECAST;due=tick+recastDelay(o);return;}
                if(tick>=due){
                    if(!d.canUse())return;
                    if(!d.use()){phase=Phase.IDLE;status="Pull did not activate.";return;}
                    ownPull=true;phase=Phase.WAIT_REEL;deadline=now+3_000_000_000L;status="Reeling in.";
                }
            }
            case WAIT_REEL->{
                if(current<0){phase=Phase.RECAST;due=tick+recastDelay(o);}
                else if(now>deadline){phase=Phase.IDLE;pendingCatch=ownPull=false;status="Reel not confirmed; waiting for a new bite.";}
            }
            case RECAST->{
                if(current>=0){phase=Phase.IDLE;pendingCatch=ownPull=false;backupAt=0;return;}
                if(pendingCatch){
                    pendingCatch=false;
                    if(o.ability){
                        if(beginAbility(d,o,tick,now))return;
                    }
                }
                if(!o.recast){phase=Phase.IDLE;ownPull=false;return;}
                if(tick<due)return;
                if(!d.canUse())return;
                if(!d.fluid()){cancel(d,"Aim at water or lava, then cast again.");return;}
                if(casts>=2){
                    if(!o.backupRecast||backupUsed){cancel(d,"Cast not confirmed. Cast manually to resume.");return;}
                    if(backupAt==0){backupAt=now+(long)(o.backupDelay*1e9);status="Cast not confirmed; delayed backup pending.";return;}
                    if(now<backupAt)return;
                    backupUsed=true;backupAt=0;
                }
                casts++;
                if(!d.use()){due=tick+Math.max(20,o.recoveryInterval);status="Cast did not activate; recovery pending.";return;}
                phase=Phase.WAIT_CAST;deadline=now+3_000_000_000L;status="Waiting for your bobber.";
            }
            case WAIT_CAST->{if(now>deadline){phase=Phase.RECAST;due=tick+Math.max(10,o.recastDelay);backupAt=0;}}
            case SWAP->{
                if(aimOwned){ownPitch+=(90-ownPitch)/Math.max(1,due-tick+1);d.aim(ownYaw,ownPitch);}
                if(tick>=due){phase=Phase.USE;due=tick;}
            }
            case USE->{
                if(tick<due)return;
                if(!d.canUse())return;
                // Normal client item-use path, never a synthetic held key or a replayed packet.
                if(!d.use()){failed=true;status="Ability did not activate.";return;}
                if(--remaining<=0){phase=Phase.RESTORE;due=tick+1;}else due=tick+3;
            }
            case RESTORE->{if(tick>=due){afterAbility(d,o,tick);status="Rod restored.";}}
            case CLEAR_HOOK->{
                if(tick<due)return;
                if(current<0){cocoonCleanup=false;phase=Phase.RECAST;due=tick+recastDelay(o);return;}
                if(!d.canUse())return;
                d.use();cocoonCleanup=false;pendingCatch=false;caught=hook;cocoonUntil=now+1_000_000_000L;
                phase=Phase.WAIT_REEL;deadline=now+3_000_000_000L;ownPull=true;status="Clearing the rod, then recasting.";
            }
        }
    }
}
