package dev.dm.spotify;

final class FireVeilChecks {
    private static int checks;
    private static void check(boolean ok){checks++;if(!ok)throw new AssertionError("Fire Veil check "+checks);}
    static int run(){
        var settings=new FireVeil.Settings();check(!settings.enabled&&settings.timer&&settings.scale==.8);
        var time=new FireVeilTimeline();time.attempt(0);check(!time.active(0));
        time.message("Not enough mana!",false,1);time.flame(2);check(!time.active(2));
        time.clear();time.attempt(0);time.flame(100_000_000L);check(time.active(100_000_000L)&&time.remaining(100_000_000L)==5);
        for(int i=2;i<=60;i++)time.flame(i*100_000_000L);
        check(!time.active(6_000_000_000L)); // Particle trails must not extend a cast.
        time.attempt(6_100_000_000L);time.flame(6_200_000_000L);check(!time.active(6_200_000_000L));
        time.flame(7_100_000_000L);check(time.active(7_100_000_000L)); // New burst and recent own use.
        time.clear();time.attempt(0);time.flame(2_100_000_000L);check(!time.active(2_100_000_000L));
        time.clear();time.message("120❤ -150 Mana (Fire Veil) 400✎",true,0);check(time.active(0));
        for(int i=1;i<=10;i++)time.message("-150 Mana (Fire Veil)",true,i*1_000_000_000L);
        check(!time.active(10_000_000_000L)); // Repeated bars can't restart after expiry either.
        time.attempt(10_000_000_000L);time.message("Used Fire Veil!",false,10_100_000_000L);check(time.remaining(10_100_000_000L)==5);
        time.attempt(11_000_000_000L);time.message("Used Fire Veil!",false,11_100_000_000L);check(time.remaining(11_100_000_000L)==5); // Confirmed active refresh.
        time.attempt(12_000_000_000L);time.message("This ability is on cooldown for 1s.",false,12_100_000_000L);
        time.flame(12_200_000_000L);check(Math.abs(time.remaining(12_200_000_000L)-3.9)<.00001); // Failure preserves existing veil.
        check(!FireVeilTimeline.confirms("Party > Foo: Used Fire Veil!",false));
        check(!FireVeilTimeline.confirms("-150 Mana (Fire Veil)",false));
        check(!FireVeilTimeline.confirms("Used Fire Freeze!",false));
        time.clear();check(!time.active(100_000_000_000L));
        var bad=new FireVeil.Settings();bad.shape=null;bad.scale=Double.NaN;bad.opacity=Double.POSITIVE_INFINITY;bad.sanitize();
        check(bad.shape==FireVeil.Shape.CIRCLE&&bad.scale==.8&&bad.opacity==.8);
        return checks;
    }
}
