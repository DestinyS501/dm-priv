package dev.dm.spotify;

final class RagnarokChecks {
    private static int count;
    private static void check(boolean ok){count++;if(!ok)throw new AssertionError("Ragnarok check "+count);}
    static int run(){
        var c=new RagnarokCooldown();
        check(!new RagnarokHud.Settings().enabled);
        check(!c.known());c.attempt(0);check(!c.known()); // failed input doesn't invent a cooldown
        c.observe("§6§lCASTING IN 3s",true,true,1_000_000_000L);
        check(c.known()&&c.remaining(1_000_000_000L)==20);
        c.observe("CASTING IN 2s",true,true,2_000_000_000L);
        check(c.remaining(2_000_000_000L)==19);
        c.observe("CASTING",true,true,4_000_000_000L);
        c.observe("Ragnarock was cancelled due to taking damage!",false,true,4_000_000_000L);
        check(c.remaining(4_000_000_000L)==17);
        check(c.remaining(21_000_000_000L)==0);
        c.observe("CASTING IN 3s",true,true,22_000_000_000L);check(c.remaining(22_000_000_000L)==20);
        c.clear();c.observe("CASTING IN 3s",true,false,0);check(!c.known());
        c.attempt(0);c.observe("CASTING IN 3s",true,false,1_000_000_000L);check(c.known());
        c.clear();c.attempt(0);c.observe("CASTING IN 3s",true,false,6_000_000_000L);check(!c.known());
        for(String name:new String[]{"Ragnarock","Ragnarok","Ragnarock Axe"}){
            c.clear();c.observe("-100 Mana ("+name+")",true,false,0);check(c.known());
            c.clear();c.observe("Used "+name+"!",false,false,0);check(c.known());
        }
        for(String text:new String[]{"Party > Player: Used Ragnarock!","Not enough mana!","CASTING IN 3s","Ragnarock was cancelled due to being hit!"}){
            c.clear();c.observe(text,false,true,0);check(!c.known());
        }
        c.clear();c.attempt(0);c.observe("This ability is on cooldown for 12.5s.",false,true,1_000_000_000L);
        check(c.remaining(1_000_000_000L)==12.5);
        c.clear();c.observe("This ability is on cooldown for 12.5s.",false,true,0);check(!c.known());
        c.attempt(0);c.observe("This ability is on cooldown for 12.5s.",false,false,0);check(!c.known()); // switched to another ability
        c.attempt(0);c.observe("This ability is on cooldown for 999s.",false,true,0);check(!c.known());
        return count;
    }
}
