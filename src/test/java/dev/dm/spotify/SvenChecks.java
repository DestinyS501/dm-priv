package dev.dm.spotify;

import java.util.*;

final class SvenChecks {
    private static int checks;
    private static void check(boolean value,String label){checks++;if(!value)throw new AssertionError(label);}
    private static SvenEvidence.Sample sample(int id,double x,boolean stunned){return new SvenEvidence.Sample(id,x,100,0,stunned);}
    static int run(){
        for(var c:SvenEvidence.Chief.values())check(SvenEvidence.Chief.parse("[Lv500] "+c.name+" 8M❤")==c,"all four chief names");
        check(SvenEvidence.Chief.parse("Primal Soul")==null,"miniboss is not a chief");
        check(SvenRules.ownBossLabel("Player's SLAYER BOSS","Player"),"exact owner");
        check(!SvenRules.ownBossLabel("OtherPlayer's SLAYER BOSS","Player"),"other boss rejected");
        check(SvenRules.ownerName("Player's Alpha Chief","Player"),"chief owner label");
        check(!SvenRules.ownerName("Player_2's Alpha Chief","Player"),"prefix username rejected");
        check(!SvenRules.ownerName("OtherPlayer's Alpha Chief","Player"),"suffix username rejected");
        check(SvenRules.quest(SlayerQuestInfo.read(true,List.of("Slayer Quest","Sven Packmaster V","Slay the boss!"))),"own T5 context");
        check(!SvenRules.quest(SlayerQuestInfo.read(true,List.of("Slayer Quest","Sven Packmaster IV","Slay the boss!"))),"T4 excluded");
        check(!SvenRules.quest(SlayerQuestInfo.read(false,List.of("Slayer Quest","Sven Packmaster V"))),"non SkyBlock excluded");
        check(SlayerTargets.minibossName("Primal Soul 10M❤"),"new upstream miniboss covered");
        check(SlayerTargets.timerLabel("Revenant Horror 04:59"),"boss timer label kept");
        check(SlayerTargets.timerLabel("1:05 left"),"single-digit minute timer kept");
        check(!SlayerTargets.timerLabel("Revenant Horror 459"),"plain number is not a timer");
        check(!SlayerTargets.timerLabel("ratio 123:45"),"three-digit minutes rejected like before");
        var a=sample(1,0,false);var b=sample(2,8,false);var list=List.of(a,b);var s=new SvenEvidence();
        s.tick(true,list,0,0);check(s.target()==null,"one proximity cue is insufficient");
        s.tick(true,list,0,0);check(s.target()==null,"two proximity cues below strict threshold after decay");
        s.tick(true,list,0,0);check(Objects.equals(s.target(),1),"third tick acquires chief");
        double before=s.score(1);s.tick(true,list,100,100);check(Math.abs(s.score(1)-before*.9)<1e-9,"per tick decay matches upstream");
        for(int i=0;i<50;i++)s.tick(true,list,100,100);
        check(Objects.equals(s.target(),1),"retain known chief through sparse cues");
        s.tick(false,list,0,0);check(s.target()==null&&s.score(1)==0,"visible boss clears possession evidence");
        s.soul(2,8,100.5,0);check(s.score(2)==0,"soul ignored outside possession");
        s.tick(true,list,100,100);s.soul(1,8,100.5,0);s.soul(3,8,100.5,0);check(s.score(2)==0,"ignore unrelated soul packet counts");
        s.soul(2,8,100.5,0);s.tick(true,list,100,100);check(Objects.equals(s.target(),2),"soul cue selects nearest chief");
        s.soul(2,0,100.5,0);s.tick(true,list,100,100);check(Objects.equals(s.target(),2),"small evidence difference cannot flicker target");
        s.soul(2,0,100.5,0);s.tick(true,list,100,100);check(Objects.equals(s.target(),1),"decisive new evidence switches target");
        s.tick(true,List.of(sample(1,0,true),b),0,0);check(!Objects.equals(s.target(),1)&&s.score(1)==0,"stunned health-one chief immediately excluded");
        s.clear();s.tick(true,List.of(sample(1,0,true)),0,0);s.soul(2,0,100.5,0);check(s.score(1)==0&&s.target()==null,"stunned cannot gain proximity or particle evidence");
        s.clear();s.tick(true,list,100,100);s.soul(2,20,100,0);check(s.score(1)==0&&s.score(2)==0,"distant particles ignored");
        s.soul(2,8,100.5,0);s.tick(true,list,100,100);s.tick(true,List.of(a),100,100);check(s.target()==null,"unloaded chief cleared");
        s.clear();check(s.target()==null&&s.score(1)==0&&s.score(2)==0,"new encounter/world starts empty");
        for(int fight=0;fight<50;fight++){
            s.tick(true,list,0,0);s.tick(true,list,0,0);s.tick(true,list,0,0);check(Objects.equals(s.target(),1),"repeated encounter acquires cleanly");s.clear();
        }
        return checks;
    }
}
