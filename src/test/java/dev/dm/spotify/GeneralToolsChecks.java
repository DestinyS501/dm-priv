package dev.dm.spotify;

final class GeneralToolsChecks {
    private static int checks;
    private static final long S=1_000_000_000L;
    private static void check(boolean ok){checks++;if(!ok)throw new AssertionError("General tool check "+checks);}
    private static void rejects(Runnable action){boolean rejected=false;try{action.run();}catch(IllegalArgumentException e){rejected=e.getMessage()!=null&&!e.getMessage().isBlank();}check(rejected);}
    static int run(){
        check(PersonalTimers.parse("30s")==30*S);
        check(PersonalTimers.parse("5m")==300*S);
        check(PersonalTimers.parse("1h30m")==5400*S);
        check(PersonalTimers.parse(" 2H3M4S ")==7384*S);
        check(PersonalTimers.parse("1d")==86400*S);
        check(PersonalTimers.parse("24h")==86400*S);
        check(PersonalTimers.parse("60")==60*S);
        for(String invalid:new String[]{"","0","-1m","1.5m","1m x","1h 2m","1s2","25h","86401s","999999999999999999999h","1q","s","0h"})rejects(()->PersonalTimers.parse(invalid));
        rejects(()->PersonalTimers.parse(null));
        var timers=new PersonalTimers();
        var first=timers.add("1s","§aBuff\ncheck",0);
        check(first.label().equals("Buff check"));
        check(timers.expired(S-1).isEmpty());
        check(PersonalTimers.remaining(first,1).equals("0:01"));
        check(timers.expired(S).size()==1);
        check(timers.expired(S+1).isEmpty());
        check(timers.active().isEmpty());
        var blank=timers.add("1h30m",null,0);
        check(blank.label().equals("Reminder"));
        check(PersonalTimers.remaining(blank,0).equals("1:30:00"));
        check(timers.cancel(blank.id()));check(!timers.cancel(blank.id()));
        for(int i=0;i<6;i++)timers.add("5m","Timer "+i,0);
        check(timers.active().size()==6);
        rejects(()->timers.add("1s","Extra",0));
        check(timers.expired(300*S).size()==6);
        check(timers.expired(300*S).isEmpty());
        var wrap=timers.add("2s","Wrap",Long.MAX_VALUE-S);
        check(timers.expired(Long.MAX_VALUE).isEmpty());
        check(PersonalTimers.remaining(wrap,Long.MAX_VALUE).equals("0:01"));
        check(timers.expired(Long.MIN_VALUE+S-1).size()==1);
        check(timers.active().isEmpty());
        var longLabel=timers.add("1s","x".repeat(100),0);check(longLabel.label().length()==48);timers.cancel(longLabel.id());

        return checks;
    }
}
