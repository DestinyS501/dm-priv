package dev.dm.spotify;

final class RarePulseChecks {
    private static int checks;
    private static void check(boolean ok){checks++;if(!ok)throw new AssertionError("Rare pulse check "+checks);}
    static int run(){
        var s=new RareSeaPulse.Settings();check(!s.enabled&&s.width==1&&s.duration==1);
        s.width=Double.NaN;s.duration=Double.POSITIVE_INFINITY;s.brightness=-1;s.sanitize();
        check(s.width==1&&s.duration==1&&s.brightness==.15);
        var p=new RareCatchPulse();check(!p.active(0)&&p.opacity(0)==0);
        p.start(100,1,RareCatchPulse.Liquid.LAVA);check(p.active(100)&&p.opacity(100)==0);
        check(p.liquid()==RareCatchPulse.Liquid.LAVA&&p.opacity(500_000_100)==1);
        check(p.opacity(99)==0&&!p.active(99));
        check(!p.active(1_000_000_100)&&p.opacity(1_000_000_100)==0);
        p.start(1_000_000_200,1,RareCatchPulse.Liquid.WATER);check(p.active(1_000_000_200)&&p.liquid()==RareCatchPulse.Liquid.WATER);
        p.start(1_100_000_200,1,RareCatchPulse.Liquid.LAVA);check(p.opacity(1_600_000_200)==1); // A new catch gets its own pulse.
        p.clear();check(!p.active(1_600_000_200)&&p.opacity(1_600_000_200)==0);
        for(var liquid:RareCatchPulse.Liquid.values()){
            int last=256;
            for(int i=0;i<256;i++){int a=RareCatchPulse.pixel(i/255.,liquid)>>>24;check(a<=last);last=a;}
            check(RareCatchPulse.pixel(1,liquid)>>>24==0);
        }
        check(RareCatchPulse.pixel(0,RareCatchPulse.Liquid.WATER)==0xFFCAFFFF);
        check(RareCatchPulse.pixel(0,RareCatchPulse.Liquid.LAVA)==0xFFFFF1CF);
        for(int w:new int[]{320,720,1920,3840}){int depth=RareCatchPulse.sideDepth(w,1);check(depth>=24&&depth<=48&&depth<w/2);}
        for(int h:new int[]{240,450,1080,2160}){int depth=RareCatchPulse.verticalDepth(h,1);check(depth>=18&&depth<=25&&depth<h/2);}
        p.start(0,1,RareCatchPulse.Liquid.WATER);
        double last=0;for(int i=0;i<=50;i++){double alpha=p.opacity(i*10_000_000L);check(alpha>=last&&alpha<=1);last=alpha;}
        for(int i=51;i<=100;i++){double alpha=p.opacity(i*10_000_000L);check(alpha<=last&&alpha>=0);last=alpha;}
        return checks;
    }
}
