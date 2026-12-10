package dev.dm.spotify;

import java.util.List;

/**
 * Pure event wiring for the two spawn indicators, so consecutive encounters can be tested
 * without Minecraft. Each indicator has its own {@link SlayerSpawnPhase}, whose encounter
 * identity decides when a new boss may show again. Finishing a boss ("Boss slain!", quest
 * complete) cleans up the marker but never re-enables either indicator for late duplicates.
 * Title and marker keep independent timers and cleanup.
 */
final class SlayerSpawnTimeline {
    private SlayerSpawnTimeline(){}
    static boolean slain(List<String> sidebar){return sidebar.stream().map(SlayerData::clean).anyMatch("Boss slain!"::equals);}

    /** BOSS SPAWNED / COCOON title: early sidebar cue, chat confirmation, fixed configured duration. */
    static final class Title {
        final SlayerSpawnPhase phase=new SlayerSpawnPhase();
        final SlayerSpawnCue cue=new SlayerSpawnCue();
        private long seen=phase.encounter();
        private void sync(){if(phase.encounter()!=seen){seen=phase.encounter();cue.newEncounter();}}
        void chat(String text,long now){phase.chat(text,now);sync();cue.observe(text,now);}
        void sidebar(List<String> lines,long now){
            boolean early=phase.observe(lines,now);sync();
            if(early)cue.early(now);
        }
        void clear(){phase.clear();cue.clear();seen=phase.encounter();}
    }

    /** Spawn ring/beacon: armed once per encounter, removed when the boss is finished. */
    static final class Marker {
        final SlayerSpawnPhase phase=new SlayerSpawnPhase();
        final SlayerSpawnLocation location=new SlayerSpawnLocation();
        private long armed=Long.MIN_VALUE;
        private void arm(long now){
            if(armed==phase.encounter())return; // Late duplicates cannot re-arm a finished encounter.
            armed=phase.encounter();location.newEncounter();location.arm(now);
        }
        /** Returns true when the boss is finished and per-encounter hit records should be dropped. */
        boolean chat(String text,long now){
            phase.chat(text,now);boolean ended=false;
            for(String line:text.split("\\R")){
                String clean=SlayerData.clean(line);
                if(SlayerSpawnCue.questBoundary(clean)||SlayerSpawnCue.isCocoon(line)){location.clear();ended=true;}
                if(SlayerSpawnCue.parse(line)!=null)arm(now);
            }
            return ended;
        }
        void sidebar(List<String> lines,long now){
            if(phase.observe(lines,now))arm(now);
            if(slain(lines))location.clear(); // A dead/completed boss removes its marker.
        }
        void clear(){phase.clear();location.clear();armed=Long.MIN_VALUE;}
    }
}
