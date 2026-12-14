package dev.dm.spotify;

import com.google.gson.Gson;
import java.util.*;

final class RngMilestoneChecks {
    private static int checks;
    private static void check(boolean ok){checks++;if(!ok)throw new AssertionError("RNG milestone check "+checks);}
    private static RngMeterReading r(long value){return new RngMeterReading("dungeon:M7","Necron's Handle",value,1_000_000,false);}
    static int run(){
        checks=0;
        for(long value:new long[]{699_000,699_001,700_000,700_999,701_000}){
            var b=new RngMilestoneState();check(b.update("p",r(value),true));
            for(int i=0;i<20;i++)check(!b.update("p",r(value),true));
        }
        for(long value:new long[]{-1,0,698_999,701_001,710_000,900_000,1_000_000})check(!new RngMilestoneState().update("p",r(value),true));
        var b=new RngMilestoneState();check(!b.update("p",r(698_000),true));check(b.update("p",r(702_000),true));check(!b.update("p",r(700_000),true));check(!b.update("p",r(702_000),true));
        var persisted=new Gson().fromJson(new Gson().toJson(b),RngMilestoneState.class);check(!persisted.update("p",r(700_000),true));
        check(persisted.update("other profile",r(700_000),true));
        persisted.reset("p","dungeon:M7");check(persisted.update("p",r(700_000),true));
        check(!persisted.update("p",r(0),true));check(persisted.update("p",r(699_500),true));
        check(!persisted.update("p",new RngMeterReading("dungeon:M7","Other item",100_000,1_000_000,false),true));
        check(persisted.update("p",new RngMeterReading("dungeon:M7","Other item",700_000,1_000_000,false),true));
        check(persisted.update("p",new RngMeterReading("dungeon:F7","Necron's Handle",700_000,1_000_000,false),true));
        var switching=new RngMilestoneState();check(switching.update("p",r(700_000),true));
        check(switching.update("p",new RngMeterReading("dungeon:M7","Other item",700_000,1_000_000,false),true));
        check(!switching.update("p",r(700_000),true));check(!switching.update("p",r(699_000),true));check(!switching.update("p",r(700_000),true));
        check(!new RngMilestoneState().update("p",new RngMeterReading("slayer:ZOMBIE","",700_000,1_000_000,false),true));
        check(!new RngMilestoneState().update("p",new RngMeterReading("slayer:ZOMBIE","Heart",700_000,-1,false),true));
        var skip=new RngMilestoneState();skip.update("p",r(690_000),true);check(!skip.update("p",r(750_000),true));
        var cache=new RngMilestoneState();check(!cache.update("p",r(700_000),false));check(cache.update("p",r(700_000),true));
        cache.alias("p","stable UUID");check(cache.aliases.get("p").equals("stable UUID"));check(!cache.update("stable UUID",r(700_000),true));check(!cache.entries.containsKey("p|dungeon:M7"));
        var aliases=new RngMilestoneState();aliases.update("name",r(700_000),true);aliases.update("uuid",r(698_000),false);aliases.alias("name","uuid");check(!aliases.update("uuid",r(700_000),true));
        for(int score=270;score<300;score++)check(RngMilestoneState.runGain(score,"S")==score*7/10);
        for(int score=300;score<=317;score++)check(RngMilestoneState.runGain(score,"S+")==score);
        check(RngMilestoneState.runGain(269,"S")==0);check(RngMilestoneState.runGain(300,"A")==0);check(RngMilestoneState.runGain(99,"S+")==0);
        menuChecks();
        return checks;
    }
    private static void menuChecks(){
        var selected=new RngMeterReading.Item("§dJudgement Core","JUDGEMENT_CORE",List.of("RNG Meter XP: 700,000/1,000,000","§a§lSELECTED"));
        var other=new RngMeterReading.Item("Wrong","OTHER",List.of("RNG Meter XP: 700,000/1,000,000","Click to select!"));
        var menu=RngMeterReading.menu("Enderman RNG Meter",List.of(selected,other));check(menu.size()==1&&menu.getFirst().meter().equals("slayer:ENDERMAN")&&menu.getFirst().value()==700_000&&menu.getFirst().goal()==1_000_000);
        check(RngMeterReading.menu("Random Chest",List.of(selected)).isEmpty());
        check(RngMeterReading.menu("Catacombs (M7) RNG Meter",List.of(other)).isEmpty());
        var chance=new RngMeterReading.Item("Core","JUDGEMENT_CORE",List.of("Drop chance: 70.00%","SELECTED"));check(RngMeterReading.menu("Enderman RNG Meter",List.of(chance)).isEmpty());
        var unknown=new RngMeterReading.Item("Thing","UNKNOWN",List.of("Progress: 700/1k","SELECTED"));var u=RngMeterReading.menu("Catacombs (M7) RNG Meter",List.of(unknown));check(u.size()==1&&u.getFirst().goal()==1000&&u.getFirst().estimated());
        var overview=new RngMeterReading.Item("RNG Meter","",List.of("Catacombs (M7)","Selected Drop","Necron's Handle","Stored Dungeon Score: 123,456","123,456/1,000,000"));
        var o=RngMeterReading.menu("Catacombs RNG Meter",List.of(overview));check(o.size()==1&&o.getFirst().meter().equals("dungeon:M7")&&o.getFirst().value()==123_456&&o.getFirst().goal()==1_000_000);
        var paginated=RngMeterReading.menu("(2/3) Catacombs (M7) RNG Meter",List.of(unknown));check(paginated.size()==1);
        check(RngMeterReading.floor(List.of("The Catacombs (M7)")).equals("M7"));check(RngMeterReading.floor(List.of("The Catacombs (F7)")).equals("F7"));check(RngMeterReading.floor(List.of("[M7] Party > Fake")).isEmpty());
        check(RngMeterReading.amount("1,234,567")==1_234_567);check(RngMeterReading.amount("1.5m")==1_500_000);check(RngMeterReading.amount("NaN")==-1);check(RngMeterReading.amount("9e99")==-1);
        check(RngMeterGoals.goal("dungeon:M7","NECRON_HANDLE","")>0);check(RngMeterGoals.goal("dungeon:F7","", "Necron's Handle")>0);
        check(RngMeterGoals.goal("slayer:ENDERMAN","JUDGEMENT_CORE","")>0);
        try(var in=RngMilestoneChecks.class.getResourceAsStream("/assets/spotify_dm/sounds/rng70_boom.wav")){
            check(in!=null);try(var sound=javax.sound.sampled.AudioSystem.getAudioInputStream(new java.io.BufferedInputStream(in))){check(sound.getFrameLength()>0&&sound.getFrameLength()<sound.getFormat().getSampleRate()*2);}
        }catch(Exception e){throw new AssertionError(e);}
    }
}
