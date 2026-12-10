package dev.dm.spotify;

import com.google.gson.Gson;

/** Older settings load without resets or lost fields. */
final class MigrationChecks {
    private static int checks;
    private static void check(boolean value,String what){checks++;if(!value)throw new AssertionError("Migration check "+checks+": "+what);}
    static int run(){
        checks=0;var json=new Gson();
        // Exact contents of the live 26.2 instance's 0.20.7 files.
        String structures="{\"enabled\":true,\"throughWalls\":true,\"distance\":true,\"outline\":true,\"background\":true,\"blockScan\":true,\"scale\":1.2,\"range\":900.0,\"hidden\":[]}";
        var s=json.fromJson(structures,HollowsStructures.Settings.class);
        check(s.enabled&&s.outline&&s.background&&s.scale==1.2&&s.range==900&&s.hidden.isEmpty(),"structure preferences kept");
        check(s.throughWalls&&Boolean.TRUE.equals(s.distance)&&s.blockScan,"through-wall/scanner preferences restored and unused distance option retained");
        var round=json.toJson(s);
        check(round.contains("\"throughWalls\":true")&&round.contains("\"blockScan\":true")&&round.contains("\"distance\":true"),"retired options written back unchanged");
        var fresh=json.toJson(new HollowsStructures.Settings());
        check(fresh.contains("\"throughWalls\":false")&&fresh.contains("\"blockScan\":false"),"new installs opt in to depth bypass and terrain scanning");
        check(!json.fromJson("{}",HollowsStructures.Settings.class).blockScan,"missing scan preference defaults off");
        check(!json.fromJson("{\"blockScan\":false}",HollowsStructures.Settings.class).blockScan,"explicit scan opt-out survives migration");
        check(!json.fromJson("{}",HollowsStructures.Settings.class).throughWalls,"missing depth preference defaults off");
        check(!json.fromJson("{\"throughWalls\":false}",HollowsStructures.Settings.class).throughWalls,"explicit depth preference is preserved");
        String marker="{\"enabled\":true,\"ring\":true,\"beacon\":true,\"throughWalls\":false,\"radius\":1.154377069536424,\"height\":3.0,\"opacity\":0.85,\"cyan\":6937836,\"green\":9562544}";
        var m=json.fromJson(marker,SlayerSpawnMarker.Settings.class);
        check(m.duration==3&&m.radius==1.154377069536424&&m.cyan==6937836&&m.green==9562544&&!m.throughWalls,"marker keeps appearance and gains 3s default");
        check(SlayerSpawnCue.validSeconds(0)==1.5,"title file without a duration uses 1.5s");
        check(SlayerSpawnCue.validSeconds(Double.NaN)==1.5&&SlayerSpawnCue.validSeconds(2.5)==2.5&&SlayerSpawnCue.validSeconds(50)==10,"title duration bounds");
        return checks;
    }
}
