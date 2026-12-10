package dev.dm.spotify;

import java.util.List;

/** Regression: consecutive boss encounters each receive a fresh, full-length title and marker. */
final class SpawnCycleChecks {
    private static int checks;
    private static void check(boolean value,String what){checks++;if(!value)throw new AssertionError("Spawn cycle check "+checks+": "+what);}
    private static final long S=1_000_000_000L,MS=1_000_000L;
    private static final List<String> GRINDING=List.of("Slayer Quest","Revenant Horror V","(9,900/10,000) Combat XP");
    private static final List<String> FULL=List.of("Slayer Quest","Revenant Horror V","(10k/10k) Combat XP");
    private static final List<String> FIGHTING=List.of("Slayer Quest","Revenant Horror V","Slay the boss!");
    private static final List<String> SLAIN=List.of("Slayer Quest","Revenant Horror V","Boss slain!");
    private static final String SPAWN="SLAYER BOSS! The Revenant Horror spawned!";
    private static final SlayerSpawnLocation.Point AT=new SlayerSpawnLocation.Point(10,64,10),CLOUD=new SlayerSpawnLocation.Point(10.2,65,10.1);

    private static SlayerSpawnTimeline.Title title;
    private static SlayerSpawnTimeline.Marker marker;
    private static void chat(String text,long now){title.chat(text,now);marker.chat(text,now);}
    private static void sidebar(List<String> lines,long now){title.sidebar(lines,now);marker.sidebar(lines,now);}
    /** Spawn-mob death with its particle signature, plus the owned boss entity a little later. */
    private static void evidence(long at){
        marker.location.death(7,AT,true,at);marker.location.particle(CLOUD,1,at);marker.location.particle(CLOUD,2,at);
        marker.location.boss(new SlayerSpawnLocation.Point(10.1,64,10),at+100*MS);
    }
    private static void titleRuns(long start,long duration,String what){
        check(title.cue.opacity(start+130*MS)==1,what+": title visible after fade-in");
        check(title.cue.opacity(start+duration-260*MS)==1,what+": title still fully visible near the end");
        check(title.cue.opacity(start+duration-1)>0,what+": title runs its full duration");
        check(title.cue.opacity(start+duration)==0,what+": title ends at its configured duration");
    }
    private static void markerRuns(long shown,long hold,String what){
        check(marker.location.opacity(shown+200*MS)==1,what+": marker survives boss identification");
        check(marker.location.opacity(shown+hold-400*MS)==1,what+": marker still fully visible near the end");
        check(marker.location.opacity(shown+hold-1)>0,what+": marker runs its full hold");
        check(marker.location.opacity(shown+hold)==0,what+": marker ends at its configured hold");
    }
    /** One normal encounter: quest start, XP fill (early cue), duplicate confirmations, kill, completion. */
    private static void normalCycle(long t,long duration,long hold,String what){
        chat("SLAYER QUEST STARTED!",t);
        sidebar(GRINDING,t+S);
        long early=t+2*S;sidebar(FULL,early);
        // Duplicate confirmations from chat and the sidebar must not restart either timer.
        chat(SPAWN,early+400*MS);sidebar(FIGHTING,early+500*MS);evidence(early+600*MS);
        chat(SPAWN,early+900*MS);sidebar(FULL,early+1000*MS);sidebar(FIGHTING,early+1100*MS);
        check("Revenant Horror".equals(title.cue.boss()),what+": chat names the early cue's boss");
        titleRuns(early,duration,what);
        markerRuns(early+600*MS,hold,what);
        sidebar(SLAIN,early+20*S);chat("SLAYER QUEST COMPLETE!",early+20*S+50*MS);
        check(marker.location.point(early+20*S+60*MS)==null,what+": completed boss leaves no marker");
    }
    static int run(){
        checks=0;
        title=new SlayerSpawnTimeline.Title();marker=new SlayerSpawnTimeline.Marker();
        long d=SlayerSpawnCue.DEFAULT_DURATION,h=SlayerSpawnLocation.DEFAULT_HOLD;
        check(d==1_500_000_000L&&h==3_000_000_000L,"defaults are 1.5s title and 3s marker");

        // Five ordinary encounters in a row get identical, full displays.
        for(int i=0;i<5;i++)normalCycle(i*60*S,d,h,"cycle "+(i+1));

        // Fast kill: boss dies inside the title window. The marker is cleaned up; the title is not cut short.
        long t=400*S;chat("SLAYER QUEST STARTED!",t);sidebar(GRINDING,t+S);
        long early=t+2*S;sidebar(FULL,early);chat(SPAWN,early+300*MS);evidence(early+400*MS);
        sidebar(SLAIN,early+800*MS);
        check(marker.location.point(early+810*MS)==null,"fast kill: dead boss removes marker");
        titleRuns(early,d,"fast kill");
        // Rapid next encounter immediately after: completion and a new quest within the same second.
        chat("SLAYER QUEST COMPLETE!",early+900*MS);
        normalCycle(early+S,d,h,"rapid follow-up");

        // Chat-first (lag): the spawn chat arrives before the sidebar fills; the later sidebar cannot retrigger.
        t=600*S;chat("SLAYER QUEST STARTED!",t);sidebar(GRINDING,t+S);
        long spawn=t+2*S;chat(SPAWN,spawn);sidebar(FULL,spawn+700*MS);sidebar(FIGHTING,spawn+800*MS);
        titleRuns(spawn,d,"chat first");
        sidebar(SLAIN,spawn+10*S);chat("SLAYER QUEST COMPLETE!",spawn+10*S);

        // Cocoon: distinct from BOSS SPAWNED, starts its own full display, duplicates do not extend it.
        t=700*S;chat("SLAYER QUEST STARTED!",t);sidebar(GRINDING,t+S);early=t+2*S;sidebar(FULL,early);
        chat(SPAWN,early+300*MS);
        long cocoon=early+600*MS;chat("YOU COCOONED YOUR SLAYER BOSS",cocoon);
        check(title.cue.cocooned()&&title.cue.headline().equals("COCOON"),"cocoon headline");
        chat("YOU COCOONED YOUR SLAYER BOSS (2)",cocoon+200*MS);chat(SPAWN,cocoon+300*MS); // Late duplicate spawn chat.
        titleRuns(cocoon,d,"cocoon");
        check(marker.location.point(cocoon+10*MS)==null,"cocoon clears the spawn marker as before");
        sidebar(SLAIN,cocoon+15*S);chat("SLAYER QUEST COMPLETE!",cocoon+15*S);
        normalCycle(cocoon+16*S,d,h,"after cocoon");

        // Quest reset without a boss (failed quest), then a new quest: still fresh.
        t=900*S;chat("SLAYER QUEST STARTED!",t);sidebar(GRINDING,t+S);chat("SLAYER QUEST FAILED!",t+2*S);
        check(title.cue.opacity(t+2*S)==0,"failed quest shows nothing");
        normalCycle(t+3*S,d,h,"after failed quest");

        // World change mid-display clears both; the next encounter is fresh.
        t=1000*S;chat("SLAYER QUEST STARTED!",t);sidebar(GRINDING,t+S);early=t+2*S;sidebar(FULL,early);evidence(early+200*MS);
        title.clear();marker.clear();
        check(title.cue.opacity(early+500*MS)==0&&marker.location.point(early+500*MS)==null,"world change clears");
        normalCycle(early+S,d,h,"after world change");

        // Review R1: late duplicates after a fast kill or completion must not restart anything.
        t=1100*S;chat("SLAYER QUEST STARTED!",t);sidebar(GRINDING,t+S);
        spawn=t+2*S;chat(SPAWN,spawn);sidebar(SLAIN,spawn+300*MS);
        chat(SPAWN,spawn+800*MS); // Delayed duplicate after the boss died.
        check(title.cue.opacity(spawn+d)==0&&title.cue.opacity(spawn+1600*MS)==0,"late duplicate after slain does not restart the title");
        check(!marker.location.waiting(spawn+900*MS)&&marker.location.point(spawn+900*MS)==null,"late duplicate after slain does not re-arm the marker");
        chat("SLAYER QUEST COMPLETE!",spawn+S);chat(SPAWN,spawn+1500*MS);
        check(title.cue.opacity(spawn+2*S)==0&&!marker.location.waiting(spawn+2*S),"late duplicate after completion stays a duplicate");
        // A cocoon that arrives after the slain sidebar is still shown once; its delayed duplicate is not.
        long late=spawn+2500*MS;chat("YOU COCOONED YOUR SLAYER BOSS",late);
        check(title.cue.cocooned(),"first cocoon after slain is shown");titleRuns(late,d,"late cocoon");
        chat("YOU COCOONED YOUR SLAYER BOSS",late+S);
        check(title.cue.opacity(late+d)==0,"delayed duplicate cocoon after completion does not restart");
        normalCycle(late+5*S,d,h,"after late duplicates");

        // Review R2a: the next quest's progress appears without (or before) its STARTED chat.
        t=1300*S;chat("SLAYER QUEST STARTED!",t);sidebar(GRINDING,t+S);early=t+2*S;sidebar(FULL,early);
        sidebar(SLAIN,early+5*S);sidebar(GRINDING,early+6*S);
        long second=early+7*S;sidebar(FULL,second);
        titleRuns(second,d,"progress reset without STARTED");
        check(marker.location.waiting(second+200*MS),"progress reset without STARTED arms the marker");
        sidebar(SLAIN,second+10*S);chat("SLAYER QUEST COMPLETE!",second+10*S);
        // Review R2b: STARTED arrives before the sidebar drops the previous boss's slain line.
        t=1400*S;chat("SLAYER QUEST STARTED!",t);sidebar(SLAIN,t+50*MS);sidebar(GRINDING,t+S);
        early=t+2*S;sidebar(FULL,early);
        titleRuns(early,d,"stale slain after STARTED");
        check(marker.location.waiting(early+200*MS),"stale slain after STARTED still arms the marker");
        sidebar(SLAIN,early+10*S);chat("SLAYER QUEST COMPLETE!",early+10*S);
        // A stale, unchanged progress line after a chat-first spawn is not a progress reset.
        t=1500*S;chat("SLAYER QUEST STARTED!",t);sidebar(GRINDING,t+S);spawn=t+2*S;chat(SPAWN,spawn);
        sidebar(GRINDING,spawn+50*MS);sidebar(GRINDING,spawn+100*MS);sidebar(FULL,spawn+600*MS);
        check(title.cue.opacity(spawn+d)==0,"stale progress after chat-first spawn cannot retrigger");
        sidebar(SLAIN,spawn+10*S);chat("SLAYER QUEST COMPLETE!",spawn+10*S);
        // A new boss with no quest chat and no visible progress, long after the last one finished: fresh.
        long lone=spawn+10*S+SlayerSpawnPhase.NEW_BOSS_GAP;chat(SPAWN,lone);
        titleRuns(lone,d,"spawn long after the last finished boss");
        check(marker.location.waiting(lone+100*MS),"marker armed for that new boss");
        chat("SLAYER QUEST COMPLETE!",lone+20*S);

        // Changed durations apply equally to every following encounter.
        title.cue.duration(2*S);marker.location.hold(5*S);
        for(int i=0;i<3;i++)normalCycle(2000*S+i*60*S,2*S,5*S,"custom durations "+(i+1));
        return checks;
    }
}
