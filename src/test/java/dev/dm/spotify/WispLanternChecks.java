package dev.dm.spotify;

import java.util.*;

final class WispLanternChecks {
    private static int checks;
    private static void check(boolean v,String message){checks++;if(!v)throw new AssertionError(message);}
    static int run(){
        check(WispLanternSound.volume(Double.NaN)==1,"existing configs inherit the loud sound default");
        check(WispLanternSound.volume(Double.POSITIVE_INFINITY)==1,"invalid gain has a finite default");
        check(WispLanternSound.volume(-1)==0,"negative gain mutes");
        check(WispLanternSound.volume(0)==0,"zero gain stays muted");
        check(WispLanternSound.volume(.4)==.4,"smooth fractional volume");
        check(WispLanternSound.volume(100)==1,"gain has a bounded maximum");
        check(WispLanternState.seconds("§6Will-o'-wisp §e299s")==299,"server label");
        check(WispLanternState.seconds("Will-o’-wisp 0s")==0,"curly apostrophe and zero");
        check(WispLanternState.seconds("Will-o-wisp 300s")==300,"alternate apostrophe spelling");
        for(var label:List.of("Your previous Will-o'-wisp was removed!","Party > Player: Will-o'-wisp 0s","Glacite Lantern 0s","Will-o'-wisp 301s","Will-o'-wisp -1s","Will-o'-wisp"))check(WispLanternState.seconds(label)==-1,"strict non-chat/countdown detection");
        long sec=1_000_000_000L;var nearby=Set.of(1);var s=new WispLanternState();
        s.time(100);s.observe(1,1);check(!s.poll(nearby,0),"still active");
        check(!s.poll(nearby,300*sec),"wall time cannot expire a stalled server countdown");
        s.time(139);check(!s.poll(nearby,301*sec),"quantisation margin avoids early expiry");
        s.time(140);check(!s.poll(nearby,302*sec),"grace period starts at server deadline");
        check(s.poll(nearby,303*sec),"confirmed expiry alerts");check(!s.poll(nearby,304*sec),"only one alert");
        s.clear();s.observe(1,0);check(!s.poll(nearby,0)&&!s.poll(nearby,sec),"joining a dead zero tag does not alert");
        s.observe(1,10);s.observe(1,0);check(!s.poll(nearby,2*sec)&&s.poll(nearby,3*sec),"explicit zero needs no time packets");
        s.clear();s.time(0);s.observe(1,1);s.observe(1,0);s.poll(nearby,0);s.observe(2,299);
        check(!s.poll(Set.of(1,2),sec),"replacement/new nearby wisp cancels old expiry");
        s.observe(2,0);s.poll(Set.of(1,2),2*sec);check(s.poll(Set.of(1,2),3*sec),"last wisp expiry alerts");
        s.clear();s.observe(1,1);s.observe(1,0);s.poll(nearby,0);check(!s.poll(Set.of(),sec),"moving away cancels warning");
        s.clear();s.time(200);s.observe(1,1);s.time(199);check(!s.poll(nearby,sec),"backwards server time clears old world");
        s.clear();s.observe(1,1);s.forget(1);check(!s.poll(nearby,sec),"early entity unload cancels");
        s.clear();s.observe(1,2);s.time(20);s.time(79);check(!s.poll(nearby,sec),"late first time packet anchors conservatively");
        s.time(80);s.poll(nearby,2*sec);check(s.poll(nearby,3*sec),"late clock still expires");
        for(int i=0;i<30;i++){
            s.clear();s.observe(1,300);s.observe(1,0);check(!s.poll(nearby,0)&&s.poll(nearby,sec),"consecutive lantern lifetime");
        }
        s.clear();
        for(int id=1;id<=40;id++){
            var ids=Set.of(id);s.observe(id,1);s.observe(id,0);s.poll(ids,id*3*sec);
            check(s.poll(ids,(id*3+1)*sec)&&s.settled(id),"expiry releases an unloaded lantern after notification");s.forget(id);
        }
        s.observe(1,1);s.observe(1,0);s.poll(nearby,200*sec);s.poll(nearby,201*sec);
        s.observe(1,300);check(!s.settled(1)&&!s.poll(nearby,202*sec),"same entity reused for a new lantern lifetime is rearmed");
        return checks;
    }
}
