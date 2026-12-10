package dev.dm.spotify;

import java.util.List;

final class GoalChecks {
    private static int checks;
    private static final long S=1_000_000_000L;
    private static void check(boolean ok){checks++;if(!ok)throw new AssertionError("Goal check "+checks);}
    private static SlayerQuestInfo quest(String boss){return SlayerQuestInfo.read(true,List.of("Slayer Quest",boss,"Slay the boss!"));}
    static int run(){
        var zombie=quest("Revenant Horror V");check(zombie.kind()==SlayerData.Kind.ZOMBIE&&zombie.tier()==5);
        check(quest("Atoned Horror V").kind()==SlayerData.Kind.ZOMBIE);
        check(quest("Inferno Demonlord IV").tier()==4);
        check(SlayerQuestInfo.read(false,List.of("Slayer Quest","Revenant Horror V")).kind()==null);
        check(SlayerQuestInfo.read(true,List.of("Revenant Horror V")).kind()==null);
        var notice=new SlayerGoalNotice();
        check(!notice.update(SlayerData.Kind.ZOMBIE,"Item",100,100)); // Cached full meter on join.
        check(!notice.update(SlayerData.Kind.ZOMBIE,"Item",100,0));
        check(notice.update(SlayerData.Kind.ZOMBIE,"Item",100,100));
        check(!notice.update(SlayerData.Kind.ZOMBIE,"Item",100,101));
        check(!notice.update(SlayerData.Kind.ZOMBIE,"Other item",100,101));
        notice.clear();check(!notice.update(SlayerData.Kind.ZOMBIE,"Item",100,101));
        var rate=new SlayerRate();rate.kill(0);rate.meter(0,0);rate.kill(S);rate.kill(2*S);rate.meter(200,2*S);rate.kill(3*S);rate.meter(300,3*S);
        check(rate.bossesRemaining(300,1000,3*S)==7); // A missing meter reading must not change XP per kill.
        check(rate.bossesRemaining(1000,1000,3*S)==0);
        check(Double.isNaN(rate.bossesRemaining(300,1000,400*S)));
        rate.clear();rate.kill(0);rate.meter(0,0);check(Double.isNaN(rate.bossesRemaining(0,1000,0)));
        check(rate.recentKill(S)&&!rate.recentKill(6*S));rate.clear();check(!rate.recentKill(S));
        return checks;
    }
}
