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
        var strict=new RngAlertRange(80,82,0);var custom=new RngMilestoneState();
        check(!custom.update("p",r(799_999),true,strict));check(custom.update("p",r(800_000),true,strict));
        check(!custom.update("p",r(810_000),true,strict));
        check(!new RngMilestoneState().update("p",r(820_001),true,strict));
        var jumped=new RngMilestoneState();jumped.update("p",r(790_000),true,strict);check(!jumped.update("p",r(830_000),true,strict));
        var tolerant=new RngAlertRange(80,82,1);var crossing=new RngMilestoneState();crossing.update("p",r(790_000),true,tolerant);check(crossing.update("p",r(830_000),true,tolerant));
        check(!new RngMilestoneState().update("p",r(830_000),true,tolerant));
        check(!custom.update("p",r(700_000),true,RngAlertRange.DEFAULT)); // changing range does not replay a latched item
        custom.reset("p","dungeon:M7");check(custom.update("p",r(810_000),true,strict));
        check(!custom.update("p",r(690_000),true,strict));check(custom.update("p",r(810_000),true,strict));
        // Live target corrections compare percentages in each reading's own units.
        var corrected=new RngMilestoneState();corrected.update("p",new RngMeterReading("other:crystal_nucleus","Alloy",800_000,2_000_000,false),true);
        check(corrected.update("p",new RngMeterReading("other:crystal_nucleus","Alloy",702_000,1_000_000,false),true));
        var revised=new RngMilestoneState();revised.update("p",new RngMeterReading("other:crystal_nucleus","Alloy",600_000,500_000,false),true);
        check(!revised.update("p",new RngMeterReading("other:crystal_nucleus","Alloy",702_000,1_000_000,false),true));
        var settings=new Gson().fromJson("{\"seconds\":3}",RngMilestoneAlerts.Settings.class);settings.sanitize();
        check(settings.range.equals(RngAlertRange.DEFAULT));check(settings.range.resetBelow()==.60);
        var bad=new RngAlertRange(120,-5,Double.NaN);check(bad.minimum()==0&&bad.maximum()==100&&bad.crossingTolerance()==.4);
        var point=new RngAlertRange(50,50,0);check(point.near(.5)&&!point.near(.501)&&point.sample(1000)==500);
                for(int score=270;score<300;score++)check(RngMilestoneState.runGain(score,"S")==score*7/10);
        for(int score=300;score<=317;score++)check(RngMilestoneState.runGain(score,"S+")==score);
        check(RngMilestoneState.runGain(269,"S")==0);check(RngMilestoneState.runGain(300,"A")==0);check(RngMilestoneState.runGain(99,"S+")==0);
        check(RngMeterReading.SWITCH_OFF_TITLE.equals("TURN OFF RNG METER"));
        check(r(700_000).alertDetail().equals("M7 · Necron's Handle · 70.00%"));
        check(new RngMeterReading("slayer:ENDERMAN","Judgement Core",800_000,1_000_000,true).alertDetail().contains("Judgement Core · ~80.00%"));
        // A custom cutoff replaces 70%; the same persisted latch still prevents repeat reminders.
        var cutoff=new RngAlertRange(74,76,0);var goalReminder=new RngMilestoneState();
        check(!goalReminder.update("goal profile",r(700_000),true,cutoff));
        check(goalReminder.update("goal profile",r(740_000),true,cutoff));
        check(!goalReminder.update("goal profile",r(760_000),true,cutoff));
        var restoredGoal=new Gson().fromJson(new Gson().toJson(goalReminder),RngMilestoneState.class);
        check(!restoredGoal.update("goal profile",r(750_000),true,cutoff));
        var customized=new Gson().fromJson("{\"enabled\":false,\"image\":false,\"minPercent\":74,\"maxPercent\":76,\"crossingTolerance\":0}",RngMilestoneAlerts.Settings.class);customized.sanitize();
        check(!customized.enabled&&!customized.image&&customized.range.equals(cutoff));
        allMeterChecks();
        menuChecks();
        return checks;
    }
    private static void allMeterChecks(){
        var selected=new RngMeterReading.Item("Any selected reward","NEW_ITEM",List.of("RNG Meter XP: 700,000/1,000,000","SELECTED"));
        var unselected=new RngMeterReading.Item("Other reward","OTHER_ITEM",List.of("RNG Meter XP: 700,000/1,000,000","Click to select!"));
        var readings=new ArrayList<RngMeterReading>();
        for(var kind:SlayerData.Kind.values()){
            var rows=RngMeterReading.menu(kind.boss+" RNG Meter",List.of(selected,unselected));
            check(rows.size()==1&&rows.getFirst().meter().equals("slayer:"+kind.name()));readings.add(rows.getFirst());
        }
        for(String mode:List.of("F","M"))for(int n=1;n<=7;n++){
            String floor=mode+n;var rows=RngMeterReading.menu("Catacombs ("+floor+") RNG Meter",List.of(selected));
            check(rows.size()==1&&rows.getFirst().meter().equals("dungeon:"+floor));readings.add(rows.getFirst());
        }
        String[][] other={{"(2/3) Experimentation Table RNG","other:experimentation_table","Experimentation XP: 700,000/1,000,000"},
            {"Crystal Nucleus RNG Meter","other:crystal_nucleus","700,000/1,000,000 Nucleus XP"},
            {"Frozen Corpses RNG Meter","other:frozen_corpses","Frozen Corpse XP: 700,000/1,000,000"},
            {"Future Activity RNG Meter","other:future_activity","Progress: 700,000/1,000,000"}};
        for(var family:other){
            var item=new RngMeterReading.Item("Any selected reward","NEW_ITEM",List.of(family[2],"SELECTED!"));
            var rows=RngMeterReading.menu(family[0],List.of(item,unselected));
            check(RngMeterReading.isMenu(family[0])&&rows.size()==1&&rows.getFirst().meter().equals(family[1]));
            check(rows.getFirst().goal()==1_000_000&&rows.getFirst().value()==700_000&&!rows.getFirst().estimated());
            readings.add(rows.getFirst());
        }
        // Every family uses an independent persistent latch, including future meter names.
        var book=new RngMilestoneState();var range=new RngAlertRange(69,71,0);
        for(var row:readings){check(book.update("all meters",row,true,range));check(!book.update("all meters",row,true,range));}
        check(book.entries.size()==24);
        var persisted=new Gson().fromJson(new Gson().toJson(book),RngMilestoneState.class);
        for(var row:readings){check(!persisted.update("all meters",row,true,range));check(persisted.update("different profile",row,true,range));}
        var overview=RngMeterReading.menu("RNG Meters",List.of(new RngMeterReading.Item("Crystal Nucleus","",List.of("Selected Drop","Divan's Alloy","Stored Nucleus XP: 700,000","700,000/1,000,000"))));
        check(overview.size()==1&&overview.getFirst().meter().equals("other:crystal_nucleus"));
        var slayerOverview=RngMeterReading.menu("Slayer RNG Meter",List.of(new RngMeterReading.Item("Voidgloom Seraph","",List.of("Selected Drop","Judgement Core","RNG Meter XP: 700,000/1,000,000"))));
        check(slayerOverview.size()==1&&slayerOverview.getFirst().meter().equals("slayer:ENDERMAN"));
        check(RngMeterReading.menu("Random Chest",List.of(selected)).isEmpty());
        check(RngMeterReading.menu("Frozen Corpses RNG Meter",List.of(unselected)).isEmpty());
        check(RngMeterReading.menu("Experimentation Table RNG",List.of(new RngMeterReading.Item("Chance","",List.of("Drop chance: 70.00%","SELECTED")))).isEmpty());
        check(RngMeterReading.menu("Future Activity RNG Meter",List.of(new RngMeterReading.Item("No Selected Drop","",List.of("Progress: 70/100","SELECTED")))).isEmpty());
        check(RngMeterReading.meter("Experimentation").equals(RngMeterReading.meter("Experimentation Table")));
        check(RngMeterReading.meter("Frozen Corpse").equals(RngMeterReading.meter("Frozen Corpses")));
        var total=RngMeterReading.namedProgress("Frozen Corpses RNG Meter - 750,000 Stored XP");
        check(total!=null&&total.meter().equals("other:frozen_corpses")&&total.value()==750_000);
        check(RngMeterReading.namedProgress("Guild > Someone: Frozen Corpses RNG Meter - 750,000 Stored XP")==null);
        check(RngMeterReading.namedProgress("RNG Meter - 750,000 Stored XP")==null);
        check(RngMeterReading.namedProgress("Future Activity RNG Meter - 750,000 Stored XP").meter().equals("other:future_activity"));
        var defaults=new Gson().fromJson("{\"seconds\":3}",RngMilestoneAlerts.Settings.class);defaults.sanitize();
        for(var row:readings)check(defaults.allows(row.meter()));
        defaults.slayers=false;check(!defaults.allows("slayer:ENDERMAN")&&defaults.allows("other:crystal_nucleus"));
        defaults.otherMeters=false;check(!defaults.allows("other:crystal_nucleus")&&!defaults.allows("other:future_activity")&&defaults.allows("dungeon:M7"));
        defaults.enabled=false;check(!defaults.allows("dungeon:M7"));
        var saved=new Gson().fromJson("{\"otherMeters\":false,\"minPercent\":60,\"maxPercent\":65}",RngMilestoneAlerts.Settings.class);saved.sanitize();
        check(!saved.otherMeters&&saved.range.minimum()==60&&saved.range.maximum()==65);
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
