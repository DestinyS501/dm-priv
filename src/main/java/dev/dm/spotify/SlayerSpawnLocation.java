package dev.dm.spotify;

import java.util.*;

/**
 * Short-lived evidence window. Never invents a position from the player's aim.
 * Once a position is chosen the marker holds for its own configured duration; confirming the
 * owned boss entity confirms (or corrects) that position but never restarts or ends the display.
 */
final class SlayerSpawnLocation {
    static final long DEFAULT_HOLD=3_000_000_000L,FADE=350_000_000L,WINDOW=12_000_000_000L;
    record Point(double x,double y,double z) {
        double distanceSquared(Point p){double a=x-p.x,b=y-p.y,c=z-p.z;return a*a+b*b+c*c;}
        boolean finite(){return Double.isFinite(x)&&Double.isFinite(y)&&Double.isFinite(z);}
    }
    private record Death(int id,Point point,long at,boolean ownHit) {}
    private record Particle(Point point,int kind,long at) {}
    private final List<Death> deaths=new ArrayList<>();
    private final List<Particle> particles=new ArrayList<>();
    private long armedAt=Long.MIN_VALUE,shownAt=Long.MIN_VALUE,hold=DEFAULT_HOLD;
    private Point chosen;
    private boolean finished;
    void hold(long nanos){hold=Math.max(FADE,nanos);}
    void clear(){deaths.clear();particles.clear();armedAt=shownAt=Long.MIN_VALUE;chosen=null;finished=false;}
    /** Ready for a new encounter's arm, keeping the last few seconds of death/particle evidence. */
    void newEncounter(){armedAt=shownAt=Long.MIN_VALUE;chosen=null;finished=false;}
    /** One arm per encounter; repeated spawn signals cannot reopen or extend it. */
    void arm(long now){if(finished||armedAt!=Long.MIN_VALUE)return;armedAt=now;select(now);}
    boolean waiting(long now){return !finished&&armedAt!=Long.MIN_VALUE&&now>=armedAt&&now-armedAt<WINDOW;}
    private void choose(Point point,long now){chosen=point;if(shownAt==Long.MIN_VALUE)shownAt=now;}
    void death(int id,Point point,boolean ownHit,long now){
        if(!point.finite())return;
        prune(now);deaths.removeIf(d->d.id==id);deaths.add(new Death(id,point,now,ownHit));
        if(deaths.size()>32)deaths.removeFirst();select(now);
    }
    void particle(Point point,int kind,long now){
        if(!point.finite()||kind!=1&&kind!=2&&kind!=4)return;
        prune(now);particles.add(new Particle(point,kind,now));if(particles.size()>256)particles.removeFirst();select(now);
    }
    private void prune(long now){deaths.removeIf(d->now-d.at>3_000_000_000L);particles.removeIf(p->now-p.at>800_000_000L);}
    private void select(long now){
        if(!waiting(now))return;
        prune(now);var candidates=new ArrayList<Death>();
        for(var d:deaths){
            if(Math.abs(d.at-armedAt)>2_500_000_000L)continue;
            int types=0;
            for(var p:particles)if(p.at>=d.at-250_000_000L&&p.point.distanceSquared(d.point)<=5)types|=p.kind;
            // SkyHanni identifies enchant / witch / entity-effect particles close to a death.
            // Require two distinct types, including the distinctive witch/effect family.
            if(Integer.bitCount(types)>=2&&(types&6)!=0)candidates.add(d);
        }
        var own=candidates.stream().filter(Death::ownHit).toList();
        var eligible=own.isEmpty()?candidates:own;
        // Ambiguous simultaneous deaths stay unmarked until ownership is confirmed by a boss entity.
        if(eligible.size()==1)choose(eligible.getFirst().point,now);
        else if(eligible.size()>1)chosen=null; // Hidden while ambiguous; its timer is not restarted.
    }
    /** Owned boss confirmation: confirms the spawn point, it does not end the display. */
    void boss(Point point,long now){
        if(!point.finite()||!waiting(now))return;
        // A contradictory owned-boss position means the earlier candidate was wrong.
        if(chosen!=null&&chosen.distanceSquared(point)>16){chosen=null;shownAt=Long.MIN_VALUE;finished=true;return;}
        if(chosen==null)choose(point,now);
        finished=true;
    }
    Point point(long now){return opacity(now)>0?chosen:null;}
    double opacity(long now){
        if(chosen==null||shownAt==Long.MIN_VALUE||now<shownAt)return 0;
        long elapsed=now-shownAt;
        if(elapsed>=hold)return 0;
        long remaining=hold-elapsed;
        return remaining<FADE?(double)remaining/FADE:1;
    }
}
