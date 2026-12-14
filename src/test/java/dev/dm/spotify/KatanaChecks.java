package dev.dm.spotify;

final class KatanaChecks {
    private static int checks,uses;
    private static void check(boolean v,String message){checks++;if(!v)throw new AssertionError(message);}
    private static boolean use(){uses++;return true;}
    private static void step(KatanaCycle c,int boss,String key,boolean ready,boolean canUse,double time){c.step(boss,key,ready,canUse,2,time,time,KatanaChecks::use);}
    static int run(){
        for(String id:new String[]{"VOIDEDGE_KATANA","VORPAL_KATANA","ATOMSPLIT_KATANA","STARRED_ATOMSPLIT_KATANA"})check(KatanaAbility.supportedId(id),"Soulcry katana accepted: "+id);
        for(String id:new String[]{"VOIDWALKER_KATANA","STARRED_TERMINATOR","FAKE_ATOMSPLIT_KATANA"})check(!KatanaAbility.supportedId(id),"non-Soulcry ID rejected: "+id);
        var c=new KatanaCycle();
        for(int i=0;i<20;i++)step(c,-1,"katana",true,true,i*.05);
        check(uses==0,"no owned boss never uses katana");
        step(c,1,"katana",true,true,1);check(uses==0,"drawing does not cast instantly");
        step(c,1,"katana",true,true,1.05);check(uses==0,"one tick still waiting");
        step(c,1,"katana",true,true,1.10);check(uses==1&&c.status==KatanaCycle.Status.REQUESTED,"exactly two ticks and no false activation");
        c.confirm(1.2,1.2);check(c.status==KatanaCycle.Status.ACTIVATED,"only own confirmation marks activated");
        double left=c.remaining(1.3);c.confirm(1.3,1.3);check(c.remaining(1.3)==left,"duplicate actionbar cannot restart cooldown");
        step(c,1,null,true,true,1.35);step(c,1,"katana",true,true,1.4);step(c,1,"katana",true,true,1.45);step(c,1,"katana",true,true,1.5);
        check(uses==1&&c.status==KatanaCycle.Status.ACTIVATED,"drawing during cooldown never spams use");
        step(c,1,"katana",true,true,5.31);check(uses==2,"queued held katana refreshes when server cooldown ends");
        step(c,1,"katana",true,true,7);check(c.status==KatanaCycle.Status.UNCONFIRMED,"no server feedback stays unconfirmed");
        c.reject(8,false,7,7);check(c.status==KatanaCycle.Status.COOLDOWN&&c.remaining(7)>=8,"explicit server cooldown extends wait");
        double preserved=c.remaining(7);c.confirm(8,8);check(c.remaining(7)==preserved,"old persistent confirmation after rejection cannot extend cooldown");
        c.reset();c.attempt(0,0);c.confirm(.1,.1);double original=c.remaining(.1);c.confirm(4,4);check(c.remaining(.1)==original,"persistent old actionbar four seconds later cannot create activation");
        c.reset();c.attempt(10,10);step(c,1,"katana",true,true,10.05);step(c,1,"katana",true,true,10.1);step(c,1,"katana",true,true,10.15);check(c.status==KatanaCycle.Status.REQUESTED,"manual right-click suppresses a duplicate automatic use");
        c.reset();int n=uses;
        step(c,2,"katana",true,true,10);step(c,2,null,true,true,10.05);step(c,2,null,true,true,10.1);check(uses==n,"swapping to bow before due cancels cast");
        step(c,2,"katana",true,true,11);step(c,2,"katana",false,true,11.05);step(c,2,"katana",false,true,11.1);check(uses==n,"menu/focus/disabled/Ionic conflict vetoes pending use");
        for(int i=0;i<3;i++)step(c,2,"katana",true,false,12+i*.05);check(uses==n&&c.status==KatanaCycle.Status.BUSY,"right-click lock or item cooldown waits");
        step(c,2,"katana",true,true,12.2);check(uses==n+1,"use resumes once item is available");c.reject(2,true,12.3,12.3);check(c.status==KatanaCycle.Status.MANA,"mana failure is explicit");
        for(int i=0;i<50;i++)step(c,2,"katana",true,true,12.35+i*.05);check(uses==n+1,"mana failure cannot spam every tick");
        c.reset();n=uses;
        for(int i=0;i<3;i++)c.step(3,"katana",true,true,1,20+i*.05,20+i*.05,KatanaChecks::use);
        check(uses==n+1,"one-tick setting works");
        c.reset();n=uses;step(c,4,"katana",true,true,30);step(c,5,"katana",true,true,30.05);step(c,5,"katana",true,true,30.1);check(uses==n,"owner change rearms full draw delay");step(c,5,"katana",true,true,30.15);check(uses==n+1,"new owner target receives fresh use");
        c.reset();n=uses;step(c,5,"katana",true,true,100);step(c,5,"katana",true,true,100.05);step(c,5,"katana",true,true,100.1);
        step(c,5,"katana",true,true,0);step(c,5,"katana",true,true,.05);step(c,5,"katana",true,true,.1);check(uses==n+2,"clock reset cannot leave an old cooldown stuck");
        c.reset();n=uses;
        for(int boss=10;boss<25;boss++){
            double time=boss*5;
            step(c,boss,"katana",true,true,time);step(c,boss,"katana",true,true,time+.05);step(c,boss,"katana",true,true,time+.1);
            check(uses==n+boss-9,"every consecutive boss can activate");step(c,-1,"katana",true,true,time+.15);
        }
        check(KatanaAbility.confirms("§b-200 Mana (Soulcry)",true),"formatted server mana cue");
        check(KatanaAbility.confirms("Used Soulcry! (200 Mana)",false),"exact own use response");
        check(!KatanaAbility.confirms("Party > Player: Used Soulcry!",false),"party text is not ability confirmation");
        check(!KatanaAbility.confirms("-200 Mana (Soulcry)",false),"only actionbar accepts mana debit");
        check(!KatanaAbility.confirms("-200 Mana (Fire Veil)",true),"other abilities cannot confirm Soulcry");
        var settings=new KatanaAbility.Settings();settings.delay=99;settings.scale=Double.NaN;settings.sanitize();check(settings.delay==2&&settings.scale==1.1,"settings stay finite and bounded");
        return checks;
    }
}
