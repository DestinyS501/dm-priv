package dev.dm.spotify;

import java.util.*;

final class FishingChecks {
    private static int checks;
    private static void check(boolean value,String why){checks++;if(!value)throw new AssertionError("Fishing: "+why);}
    static class Fake implements FishingCycle.Driver {
        String[] ids={"LAVA_ROD","HYPERION","OTHER","SECOND_ROD","","","","",""};
        String[] identities={"rod-one","blade-one","other","rod-two","","","","",""};
        int selected,hook=10;boolean ready=true,fluid=true,use=true,throwUse,canUse=true,hookedCreature;float yaw=12,pitch=34;List<String> actions=new ArrayList<>();
        public boolean ready(){return ready;}public int slot(){return selected;}public String identity(int i){return identities[i];}public String itemId(int i){return ids[i];}public boolean rod(int i){return i>=0&&i<9&&ids[i].endsWith("ROD");}
        public boolean canUse(){return canUse;}
        public boolean hookedCreature(){return hookedCreature;}
        public int hook(){return hook;}public boolean fluid(){return fluid;}public float yaw(){return yaw;}public float pitch(){return pitch;}public void aim(float y,float p){yaw=y;pitch=p;}public void select(int i){selected=i;actions.add("slot "+i);}public boolean use(){actions.add("use "+selected);if(throwUse)throw new IllegalStateException("Injected client-use failure");return use;}
    }
    static final FishingCycle.Options OPTIONS=new FishingCycle.Options(true,true,true,true,1,4,0,189,1,4,FishingCycle.Ability.HYPERION);
    private static void tick(FishingCycle c,Fake d,long t){c.tick(d,OPTIONS,t,t*50_000_000L);}
    private static FishingCycle caught(Fake d){var c=new FishingCycle();tick(c,d,0);c.bite(10,1,1);tick(c,d,1);tick(c,d,2);d.hook=-1;c.catchMessage(d,150_000_000L);tick(c,d,3);tick(c,d,4);check(c.phase()==FishingCycle.Phase.SWAP&&d.selected==1,"own catch selects weapon once");return c;}
    static int run(){
        var fresh=new FishingHelper.Settings();check(!fresh.enabled,"fresh helper off");
        var d=new Fake();var c=caught(d);c.catchMessage(d,210_000_000L);
        for(int i=5;i<=13;i++)tick(c,d,i);
        check(d.selected==0&&d.yaw==12&&d.pitch==34,"rod and original view restored");
        check(d.actions.equals(List.of("use 0","slot 1","use 1","slot 0","use 0")),"one reel, one ability, one recast");
        check(c.phase()==FishingCycle.Phase.WAIT_CAST,"cast waits for actual own hook");d.hook=11;tick(c,d,14);check(c.phase()==FishingCycle.Phase.IDLE,"confirmed next hook resumes");
        c.bite(11,15,0);tick(c,d,15);check(c.phase()==FishingCycle.Phase.WAIT_REEL,"next catch works");

        d=new Fake();c=new FishingCycle();c.catchMessage(d,0);tick(c,d,0);check(d.actions.isEmpty(),"unrelated catch before own session does nothing");
        c.bite(99,1,0);tick(c,d,1);check(d.actions.isEmpty(),"other bobber cannot reel yours");
        c.bite(10,2,0);c.bite(10,2,0);tick(c,d,2);c.bite(10,3,0);tick(c,d,3);check(d.actions.equals(List.of("use 0")),"duplicate bite marker reels once");

        d=new Fake();c=caught(d);d.ready=false;tick(c,d,5);check(d.selected==0&&!c.session(),"menu/unfocus restores rod and pauses");check(d.pitch==34,"menu restores owned aim");
        d=new Fake();c=caught(d);d.selected=2;tick(c,d,5);check(d.selected==2&&!c.session(),"manual hotbar choice is respected");
        d=new Fake();c=caught(d);tick(c,d,5);d.pitch=23;tick(c,d,6);check(d.selected==0&&d.pitch==23&&!c.session(),"manual aim change restores rod without overwriting view");
        d=new Fake();c=caught(d);c.abilityFailure();tick(c,d,5);check(d.selected==0&&c.phase()==FishingCycle.Phase.RECAST,"mana/cooldown failure restores immediately");
        d=new Fake();c=caught(d);d.use=false;for(int i=5;i<=9;i++)tick(c,d,i);check(d.selected==0&&c.phase()==FishingCycle.Phase.RECAST,"client use failure cannot strand weapon");
        d=new Fake();c=caught(d);d.throwUse=true;for(int i=5;i<=9;i++)tick(c,d,i);check(d.selected==0&&!c.session()&&d.pitch==34,"exception during use restores rod/view and clears delayed work");
        d=new Fake();c=caught(d);c.tick(d,OPTIONS,5,4_000_000_000L);check(d.selected==0&&c.status().contains("timed out"),"render/scheduler stall still restores via monotonic timeout");
        d=new Fake();c=caught(d);d.canUse=false;for(int i=5;i<68;i++)tick(c,d,i);check(d.selected==0&&!d.actions.contains("use 1"),"a blocked normal-use handler cannot strand the weapon");
        d=new Fake();c=caught(d);c.cancel(d,"off");for(int i=5;i<30;i++)tick(c,d,i);check(d.selected==0&&!d.actions.contains("use 1"),"disabled sequence has no delayed ability task");
        d=new Fake();c=caught(d);d.ids[1]="OTHER";d.identities[1]="replacement";tick(c,d,5);check(!d.actions.contains("use 1")&&!c.session(),"replaced ability item never used");
        d=new Fake();c=caught(d);d.identities[0]="another rod";tick(c,d,5);check(!c.session()&&!d.actions.contains("use 1"),"rod identity is checked before actions");
        d=new Fake();c=new FishingCycle();tick(c,d,0);d.selected=3;tick(c,d,1);check(!c.session()&&d.selected==3,"another rod is a manual override");
        d=new Fake();d.ids[1]="OTHER";c=new FishingCycle();tick(c,d,0);c.catchMessage(d,1);d.hook=-1;for(int i=1;i<=10;i++)tick(c,d,i);check(!d.actions.contains("slot 1")&&d.actions.contains("use 0"),"missing weapon skips ability and recasts");
        d=new Fake();c=new FishingCycle();tick(c,d,0);c.catchMessage(d,4_000_000_000L);check(!c.busy(),"stale catch can't create a swap");
        d=new Fake();c=new FishingCycle();tick(c,d,0);c.catchMessage(d,1);tick(c,d,80);check(!d.actions.contains("slot 1"),"catch message cannot swap while hook is still out");
        d=new Fake();c=new FishingCycle();tick(c,d,0);d.hook=-1;d.fluid=false;for(int i=1;i<210;i++)tick(c,d,i);check(!c.session()&&d.actions.isEmpty(),"no casting into walls or away from fluid");
        d=new Fake();c=new FishingCycle();tick(c,d,0);d.hook=-1;for(int i=1;i<500;i++)tick(c,d,i);check(d.actions.stream().filter(x->x.equals("use 0")).count()==3&&!c.session(),"unconfirmed casts get one delayed third attempt, then pause");
        delayedRecastAndCocoon();
        releasedEel();
        for(var ability:FishingCycle.Ability.values())check(ability.matches(ability.name()),"all original ability choices supported");
        check(FishingCycle.Ability.HYPERION.matches("SCYLLA")&&!FishingCycle.Ability.HYPERION.matches("OTHER"),"Wither Blade variants accepted, unrelated swords excluded");
        check(FishingHelper.rejected("Not enough mana!")&&!FishingHelper.rejected("Party > Bob: Not enough mana!"),"failure matcher excludes player chat");
        var imported=FishingHelper.readIonic(com.google.gson.JsonParser.parseString("{\"@ionic:data\":{\"data\":{\"autoFish\":true,\"autoFish.recast$delay\":2,\"autoFish.ability$clicks\":1,\"autoFish.ability$recast\":4,\"autoFish.recast$checkInterval\":189}}}").getAsJsonObject());
        check(!imported.enabled&&imported.recastDelay==4&&imported.abilityDelay==4&&imported.recoveryInterval==189,"import preserves effective Ionic delays but does not silently enable");
        return checks;
    }
    private static void delayedRecastAndCocoon(){
        var o=new FishingCycle.Options(true,true,false,true,1,4,0,189,1,4,FishingCycle.Ability.HYPERION,true,3);
        var d=new Fake();var c=new FishingCycle();c.tick(d,o,0,0);d.hook=-1;
        for(int t=1;t<=60;t++)c.tick(d,o,t,t*50_000_000L);
        check(d.actions.isEmpty(),"unexpected rod loss waits the full three seconds");
        c.tick(d,o,61,3_050_000_000L);c.tick(d,o,62,3_100_000_000L);
        check(d.actions.equals(List.of("use 0")),"delayed missing-bobber recast works without normal recovery polling");

        d=new Fake();c=new FishingCycle();c.tick(d,o,0,0);d.hook=-1;c.tick(d,o,1,50_000_000L);d.hook=11;
        for(int t=2;t<100;t++)c.tick(d,o,t,t*50_000_000L);
        check(d.actions.isEmpty()&&c.session(),"a reappearing bobber cancels the delayed cast");
        d=new Fake();c=new FishingCycle();c.tick(d,o,0,0);d.hook=-1;c.tick(d,o,1,50_000_000L);d.selected=2;
        for(int t=2;t<100;t++)c.tick(d,o,t,t*50_000_000L);
        check(d.actions.isEmpty()&&!c.session()&&d.selected==2,"delayed recast respects manual hotbar choice");
        d=new Fake();c=new FishingCycle();c.tick(d,o,0,0);c.cocoon(d,o,1,50_000_000L);
        for(int t=2;t<100;t++)c.tick(d,o,t,t*50_000_000L);
        check(c.session()&&d.actions.isEmpty(),"cocoon announcement alone never interrupts a live cast");
        d=new Fake();c=caught(d);c.cocoon(d,o,5,250_000_000L);
        for(int t=6;t<=10;t++)c.tick(d,o,t,t*50_000_000L);
        check(c.session()&&d.selected==0&&!d.actions.contains("use 1")&&d.actions.contains("use 0"),"cocoon cancels the attack, restores rod and continues recasting");
        d=new Fake();c=new FishingCycle();c.tick(d,o,0,0);c.bite(10,1,1);c.cocoon(d,o,1,50_000_000L);d.hook=-1;
        for(int t=2;t<=8;t++)c.tick(d,o,t,t*50_000_000L);
        check(d.actions.equals(List.of("use 0")),"cocoon during pending bite skips redundant reel and recasts normally");
        d=new Fake();c=new FishingCycle();c.tick(d,o,0,0);d.hook=-1;c.cocoon(d,o,1,50_000_000L);c.catchMessage(d,60_000_000L);
        for(int t=2;t<=8;t++)c.tick(d,o,t,t*50_000_000L);
        check(!d.actions.contains("slot 1")&&c.session(),"late normal catch line cannot attack a cocooned catch");
        check(FishingHelper.cocoonMessage("CAUGHT! You cocooned a Fire Eel!")&&FishingHelper.cocoonMessage("CAUGHT! You cocooned an Abyssal Miner!"),"exact cocoon server messages match");
        check(!FishingHelper.cocoonMessage("Party > Bob: CAUGHT! You cocooned a Fire Eel!"),"player cocoon chat cannot control fishing");
        var loaded=new com.google.gson.Gson().fromJson("{\"enabled\":true,\"recastDelay\":6,\"recoveryInterval\":29}",FishingHelper.Settings.class);
        check(loaded.backupRecast&&loaded.backupDelay==3&&loaded.recastDelay==6&&loaded.recoveryInterval==29,"new fallback defaults preserve existing user settings");
    }
    private static void releasedEel(){
        var d=new Fake();var c=new FishingCycle();tick(c,d,0);c.cocoon(d,OPTIONS,1,50_000_000L,true);d.hookedCreature=true;
        for(int t=1;t<=100;t++)tick(c,d,t);
        check(d.actions.isEmpty()&&c.session(),"Fire Eel cocoon does not interrupt the five-second countdown");
        tick(c,d,101);check(d.selected==1&&c.phase()==FishingCycle.Phase.SWAP,"released eel can trigger ability even with a stuck/live hook");
        for(int t=102;t<=110;t++)tick(c,d,t);
        check(d.actions.equals(List.of("slot 1","use 1","slot 0","use 0")),"ability attempt, rod restore, then exactly one hook-clear click");
        d.hook=-1;d.hookedCreature=false;for(int t=111;t<=117;t++)tick(c,d,t);
        check(d.actions.equals(List.of("slot 1","use 1","slot 0","use 0","use 0")),"cleared hook is followed by a fresh cast");
        d.hook=11;for(int t=118;t<=160;t++)tick(c,d,t);
        check(d.actions.stream().filter(a->a.equals("use 1")).count()==1&&c.session(),"cleanup fires once and normal fishing resumes");

        d=new Fake();c=new FishingCycle();tick(c,d,0);c.cocoon(d,OPTIONS,1,50_000_000L,true);
        for(int t=1;t<=160;t++)tick(c,d,t);
        check(d.actions.isEmpty()&&c.pendingEel(),"five seconds alone cannot attack before spawn/attachment evidence");
        c.eelSeen(8_050_000_000L);tick(c,d,161);check(d.selected==1,"late server spawn evidence triggers cleanup after lag");

        d=new Fake();c=new FishingCycle();tick(c,d,0);c.cocoon(d,OPTIONS,1,50_000_000L,true);
        c.bite(10,20,0);tick(c,d,20);check(d.actions.equals(List.of("use 0")),"normal fishing can still pull a bite during the cocoon countdown");

        d=new Fake();c=new FishingCycle();tick(c,d,0);c.cocoon(d,OPTIONS,1,50_000_000L,true);c.cocoon(d,OPTIONS,2,100_000_000L,true);d.hookedCreature=true;
        for(int t=3;t<=110;t++)tick(c,d,t);
        check(d.actions.stream().filter(a->a.equals("use 1")).count()==1&&!c.pendingEel(),"duplicate cocoon lines schedule a single cleanup");

        d=new Fake();c=new FishingCycle();tick(c,d,0);c.cocoon(d,OPTIONS,1,50_000_000L,true);d.selected=2;tick(c,d,2);d.hookedCreature=true;
        for(int t=3;t<=140;t++)tick(c,d,t);
        check(d.selected==2&&d.actions.isEmpty()&&!c.pendingEel(),"manual hotbar override cancels delayed cocoon work");
        d=new Fake();c=new FishingCycle();tick(c,d,0);c.cocoon(d,OPTIONS,1,50_000_000L,true);c.reset();d.hook=-1;d.hookedCreature=true;
        for(int t=2;t<=140;t++)tick(c,d,t);
        check(d.actions.isEmpty(),"world/disconnect reset discards pending cocoon cleanup");
        d=new Fake();c=new FishingCycle();tick(c,d,0);c.cocoon(d,OPTIONS,1,50_000_000L,true);d.identities[0]="new rod same slot";d.hookedCreature=true;
        for(int t=2;t<=140;t++)tick(c,d,t);
        check(d.actions.isEmpty()&&!c.pendingEel(),"a replacement rod cannot inherit the old cocoon cleanup");
        d=new Fake();c=new FishingCycle();tick(c,d,0);c.cocoon(d,OPTIONS,1,50_000_000L,true);
        for(int t=1;t<=610;t++)tick(c,d,t);
        check(d.actions.isEmpty()&&!c.pendingEel(),"unseen/unreleased cocoon work expires without an attack");
        d=new Fake();d.ids[1]="OTHER";c=new FishingCycle();tick(c,d,0);c.cocoon(d,OPTIONS,1,50_000_000L,true);d.hookedCreature=true;
        for(int t=1;t<=130;t++)tick(c,d,t);
        check(d.actions.isEmpty()&&c.session(),"missing ability item leaves the active rod alone");
        check(FishingHelper.fireEelSpawnName("§8[Lv100] §cFire Eel §a20,000/20,000❤")&&!FishingHelper.fireEelSpawnName("Fire Eel Cocoon 3s"),"spawn evidence requires a living mob health label, not a cocoon timer");
    }
}
