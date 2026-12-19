package dev.dm.spotify;

final class LoadoutTitleChecks {
    private static int checks;
    private static void check(boolean ok,String label){checks++;if(!ok)throw new AssertionError(label);}
    static int run(){
        for(String name:new String[]{"crim","mommy","testing","slayyyy girl","Thermo + Tiger","Crimson!"})
            check(LoadoutNotice.parse("You equipped "+name+"!").equals(name),"confirmed names retain case, spaces and punctuation");
        check(LoadoutNotice.parse("§aYou equipped §6crim§a!").equals("crim"),"formatted server confirmation");
        for(String message:new String[]{"Party > Friend: You equipped crim!","Guild > Friend: You equipped crim!","[NPC] You equipped crim!","Autopet equipped your [Lvl 200] Golden Dragon! VIEW RULE","You equipped !","You equipped crim","You equipped crim!\nYou equipped thermo!","You equipped "+"x".repeat(65)+"!","You cannot equip this loadout while in combat!",""})
            check(LoadoutNotice.parse(message).isEmpty(),"unrelated messages, failed swaps and malformed names do not trigger");
        check(LoadoutNotice.parse(null).isEmpty(),"null message ignored");
        var notice=new LoadoutNotice();long second=1_000_000_000L,at=10*second;
        check(notice.alpha(at,1.2)==0,"no title before a confirmed swap");
        check(notice.observe("You equipped crim!",at),"first confirmed swap triggers");
        check(notice.alpha(at+100_000_000,1.2)==1,"title fully visible promptly");
        check(!notice.observe("You equipped crim!",at+100_000_000),"duplicate delivery cannot restart the title");
        check(notice.alpha(at+1_200_000_000L,1.2)==0,"title expires in real time without more game events");
        check(notice.observe("You equipped thermo!",at+150_000_000),"a rapid different loadout immediately replaces the old one");
        check(notice.name().equals("thermo"),"most recent confirmed name is shown");
        check(!notice.observe("Party > Friend: You equipped crim!",at+200_000_000)&&notice.name().equals("thermo"),"chat cannot overwrite the confirmed name");
        notice.clear();check(notice.name().isEmpty()&&notice.alpha(at+second,1.2)==0,"world change or disabling clears stale titles");
        for(int n=0;n<100;n++){
            long now=at+n*second;
            check(notice.observe("You equipped crim!",now),"successive equips of the same name can rearm");
            check(notice.alpha(now+100_000_000,1.2)==1,"every repeated swap gets a fresh display");
        }
        for(double duration:new double[]{Double.NaN,Double.POSITIVE_INFINITY,-1,0,1.2,50}){
            double valid=LoadoutNotice.seconds(duration);check(Double.isFinite(valid)&&valid>=.4&&valid<=4,"duration is finite and bounded");
            check(notice.alpha(200*second,duration)==0,"invalid settings cannot keep a title active forever");
        }
        // The skip helper is gone, but katana still needs its independent bounded server clock.
        var clock=new VoidgloomClock();
        check(clock.stale(0)&&clock.at(100*second)==0,"katana clock waits for server time");
        clock.sample(100,0);check(clock.at(second)==1,"clock interpolates at most one interval");
        check(clock.at(90*second)==1&&clock.stale(90*second),"missing packets stop advancing cooldown time");
        clock.sample(120,2*second);check(Math.abs(clock.at(3*second)-1.5)<.001,"10 TPS stretches server cooldown time");
        double before=clock.at(3*second);clock.sample(120,3*second);check(clock.at(3*second)==before,"duplicate server packets ignored");
        check(clock.sample(1,5*second)&&clock.at(5*second)==0,"world-time reset invalidates old cooldown timing");
        var settings=new LoadoutTitle.Settings();settings.scale=Double.NaN;settings.duration=Double.POSITIVE_INFINITY;settings.sanitize();
        check(settings.enabled&&settings.scale==2.8&&settings.duration==1.2,"fresh title enabled with valid size and duration");
        return checks;
    }
}
