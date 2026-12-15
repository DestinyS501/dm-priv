package dev.dm.spotify;

final class EmanSkipChecks {
    private static int checks;
    private static void check(boolean condition,String label){checks++;if(!condition)throw new AssertionError(label);}
    private static final EmanSkipState.Plan PLAN=new EmanSkipState.Plan(8.2,3,1,.65);
    static int run(){
        var s=new EmanSkipState();
        check(s.cue(0,100,PLAN)==EmanSkipState.Cue.NONE,"no owned boss, no instruction");
        s.mount(1,0,0);check(!s.active(),"an unrelated mount cannot start a sequence");
        s.boss(100);s.mount(1,0,0);
        check(s.cue(0,25,PLAN)==EmanSkipState.Cue.RAG,"first laser asks for Rag");
        s.rag(.5);check(s.cue(1,25,PLAN)==EmanSkipState.Cue.RAG,"Rag observation does not change the action clock");
        s.rag(2);s.mount(1,40,2);
        check(s.castRemaining(2.5)<1.11,"duplicate confirmations and mount observations never restart channel");
        check(s.cue(3.54,25,PLAN)==EmanSkipState.Cue.RAG,"initial action remains until scheduled loadout preparation");
        check(s.cue(3.71,25,PLAN)==EmanSkipState.Cue.PREPARE_FT&&!s.ragConfirmed(),"timed preparation does not claim actual buff activation");
        check(s.confirmRag(3.7,false),"pending own channel accepts activation evidence");
        check(s.cue(3.71,25,PLAN)==EmanSkipState.Cue.PREPARE_FT,"actual activation leaves action scheduling independent");
        check(s.cue(5.3,25,PLAN)==EmanSkipState.Cue.FT,"FT prompt is near laser exit");
        check(s.cue(6.3,25,PLAN)==EmanSkipState.Cue.DUPLEX,"FT window ends in Duplex prompt");
        check(s.cue(7.6,25,PLAN)==EmanSkipState.Cue.CRIMSON,"Crimson and Gdrag get a return lead");
        check(s.cue(15,25,PLAN)==EmanSkipState.Cue.CRIMSON,"elapsed estimate cannot assert that the boss is damageable");
        s.unmounted(15);check(s.cue(15,25,PLAN)==EmanSkipState.Cue.DUPLEX,"actual exit with remaining shield asks for Duplex");
        check(s.cue(15,-1,PLAN)==EmanSkipState.Cue.DUPLEX,"missing tag cannot assert a cleared shield");
        check(s.cue(15,0,PLAN)==EmanSkipState.Cue.KATANA,"observed cleared shield switches to katana");
        check(s.cue(16,97,PLAN)==EmanSkipState.Cue.DUPLEX,"next hitshield switches promptly back to bow");
        check(s.cue(16.7,0,PLAN)==EmanSkipState.Cue.KATANA,"final shield clear returns to DPS");
        check(s.cue(19.1,0,PLAN)==EmanSkipState.Cue.NONE,"finish prompt is bounded");
        s.mount(2,0,20);check(s.cue(20,25,PLAN)==EmanSkipState.Cue.NONE,"later laser never repeats Rag on cooldown");
        s.boss(101);s.mount(3,0,30);check(s.cue(30,25,PLAN)==EmanSkipState.Cue.RAG,"next boss has a fresh sequence");
        s.rag(35);check(s.cue(37.8,25,PLAN)==EmanSkipState.Cue.CRIMSON,"late Rag observation cannot block the scheduled Crimson cue");
        s.cancelRag();check(s.cue(37.8,25,PLAN)==EmanSkipState.Cue.CRIMSON&&s.ragCancelled(),"server cancellation releases hold and remains visible");
        s.boss(102);s.mount(4,13,40);check(!s.active(),"enabling half way through laser avoids late Rag cue");
        s.clear();s.boss(103);s.mount(5,2,50);check(Math.abs(s.remaining(50,PLAN)-8.1)<.001,"fresh mount age compensates one-tick observation delay");
        s.unmounted(51);s.mount(5,22,51.1);check(s.active()&&!s.exited(),"same-mount packet correction resumes without rearming");
        for(int boss=1;boss<=100;boss++){
            s.boss(1000+boss);s.mount(2000+boss,0,boss*20);
            check(s.cue(boss*20,100,PLAN)==EmanSkipState.Cue.RAG,"consecutive owned boss rearm");
            s.rag(boss*20+.25);s.confirmRag(boss*20+3.3,false);s.unmounted(boss*20+8.2);
            check(s.cue(boss*20+8.3,0,PLAN)==EmanSkipState.Cue.KATANA,"consecutive laser exit");
            s.clear();check(!s.active(),"death/world reset clears every sequence");
        }
        for(double duration:new double[]{Double.NaN,Double.POSITIVE_INFINITY,-9,6,8.2,50})for(double lead:new double[]{Double.NaN,-3,.1,3,9}){
            var p=new EmanSkipState.Plan(duration,lead,Double.NaN,Double.POSITIVE_INFINITY);
            check(Double.isFinite(p.laserSeconds())&&p.laserSeconds()>=6&&p.laserSeconds()<=10,"finite bounded phase estimate");
            check(p.ftLead()>p.swapLead()+p.ftWindow()&&p.ftLead()<p.laserSeconds(),"settings cannot invert the prompt order");
        }
        // Rag signals can be absent, pending, early, late or cancelled: actions must stay identical.
        for(int mode=0;mode<5;mode++){
            var baseline=new EmanSkipState();var observed=new EmanSkipState();
            baseline.boss(1);observed.boss(1);baseline.mount(2,0,0);observed.mount(2,0,0);
            if(mode>0)observed.rag(.5);
            if(mode==2)observed.confirmRag(3.6,false);
            if(mode==3)observed.cancelRag();
            if(mode==4){observed.rag(4.5);observed.confirmRag(7.7,false);}
            for(double t:new double[]{0,1,3.5,3.71,4,5.3,6.3,7.6,9})
                check(observed.cue(t,25,PLAN)==baseline.cue(t,25,PLAN),"Rag observations cannot gate, advance or restart phase actions");
            baseline.unmounted(8.3);observed.unmounted(8.3);
            for(int hit:new int[]{-1,25,0})check(observed.cue(8.5,hit,PLAN)==baseline.cue(8.5,hit,PLAN),"post-laser actions independent of Rag");
        }
        var defaults=new EmanSkip.Settings();
        check(defaults.scale==2.8&&defaults.color==0xFF3333,"larger red title defaults");
        var c=new EmanSkipClock();long sec=1_000_000_000L;
        check(c.stale(0)&&c.at(100*sec)==0,"no server clock cannot run a guessed sequence");
        c.sample(100,0);check(c.at(sec)==1,"one interval interpolation");
        check(c.at(90*sec)==1&&c.stale(90*sec),"missing packets freeze rather than burning through stages");
        c.sample(120,2*sec);check(Math.abs(c.at(3*sec)-1.5)<.001,"10 TPS stretches timing in real time");
        double before=c.at(3*sec);c.sample(120,3*sec);check(c.at(3*sec)==before,"duplicate server time packet ignored");
        c.sample(140,4*sec);check(c.at(4*sec)>=before,"clock never moves backwards with jitter");
        check(c.sample(1,5*sec)&&c.at(5*sec)==0,"backwards clock invalidates old phase timing");
        check(c.sample(1000,6*sec)&&c.at(6*sec)==0,"large world-time discontinuity invalidates old timing");
        c.sample(1200,16*sec);double first=c.at(17*sec);check(c.at(100*sec)<=first+1,"packet loss does not permit a ten-second interpolation window");
        check(EmanSkip.parseHits("§5[Lv655] ☠ Voidgloom Seraph IV §c25 Hits")==25,"formatted hitshield tag");
        check(EmanSkip.parseHits("Voidgloom Seraph 1 Hit")==1,"singular hit and no Roman tier");
        check(EmanSkip.parseHits("Voidgloom Seraph 17.6M❤")==0,"health without a displayed maximum");
        check(EmanSkip.parseHits("Voidgloom Seraph IV 17.6M/210M♥")==0,"health with maximum and alternate heart");
        check(EmanSkip.parseHits("Voidgloom Seraph IV")==-1,"incomplete name is not proof of a cleared shield");
        check(EmanSkip.parseHits("Voidgloom Seraph IV ?❤")==-1,"unknown health is not proof of a cleared shield");
        for(var cue:EmanSkipState.Cue.values()){
            String line=EmanSkipDetails.line(cue,true,true,3.24);
            check(line.isEmpty()==(cue==EmanSkipState.Cue.NONE),"details bounded by an active cue");
            check(line.contains("Check damage ticks")==switch(cue){case FT,DUPLEX,CRIMSON,KATANA->true;default->false;},"damage reminder starts at FT and remains through DPS");
            check(cue==EmanSkipState.Cue.NONE||line.contains("Boss: 3.2 blocks"),"one-decimal neutral distance");
        }
        check(EmanSkipDetails.line(EmanSkipState.Cue.FT,true,false,3.2).equals("Check damage ticks"),"independent reminder toggle");
        check(EmanSkipDetails.line(EmanSkipState.Cue.FT,false,true,3.2).equals("Boss: 3.2 blocks"),"independent distance toggle");
        check(EmanSkipDetails.line(EmanSkipState.Cue.FT,false,false,3.2).isEmpty(),"both additions can be hidden");
        for(double distance:new double[]{Double.NaN,Double.POSITIVE_INFINITY,-1})check(EmanSkipDetails.line(EmanSkipState.Cue.FT,true,true,distance).equals("Check damage ticks"),"unknown distance never shows stale or invalid numbers");
        var gson=new com.google.gson.Gson();
        var oldSettings=gson.fromJson("{\"enabled\":true,\"x\":0.2,\"scale\":1.73,\"ftLead\":3.2}",EmanSkip.Settings.class);
        check(oldSettings.damageCheck&&oldSettings.bossDistance&&oldSettings.enabled,"old settings gain both display options");
        check(oldSettings.x==.2&&oldSettings.scale==1.73&&oldSettings.ftLead==3.2,"old HUD placement and timing retained");
        check(oldSettings.titleSeconds==1,"existing settings receive brief titles without migration edits");
        var hidden=gson.fromJson("{\"damageCheck\":false,\"bossDistance\":false}",EmanSkip.Settings.class);
        check(!hidden.damageCheck&&!hidden.bossDistance,"saved opt-outs remain off");
        var pulse=new EmanSkipPrompt();long start=10*sec;
        check(pulse.alpha(start,1)==0,"no pulse before a cue");
        pulse.observe(EmanSkipState.Cue.RAG,start);
        check(pulse.alpha(start+30_000_000,1)>.49&&pulse.alpha(start+30_000_000,1)<.51,"short fade-in");
        check(pulse.alpha(start+100_000_000,1)==1,"action fully visible");
        check(pulse.alpha(start+900_000_000,1)>0&&pulse.alpha(start+900_000_000,1)<1,"brief fade-out");
        pulse.observe(EmanSkipState.Cue.RAG,start+900_000_000);
        check(pulse.alpha(start+sec,1)==0,"steady cue and duplicate observations never extend the title");
        pulse.observe(EmanSkipState.Cue.FT,start+2*sec);
        check(pulse.alpha(start+2*sec+100_000_000,1)==1,"next instruction gets a fresh title");
        check(pulse.alpha(start+100*sec,1)==0,"server-clock stalls do not leave an old title on screen");
        pulse.observe(EmanSkipState.Cue.NONE,start+100*sec);
        check(pulse.alpha(start+100*sec+100_000_000,1)==0,"none immediately suppresses the title");
        pulse.clear();pulse.observe(EmanSkipState.Cue.RAG,start+101*sec);
        check(pulse.alpha(start+101*sec+100_000_000,1)==1,"same first instruction rearms for each new boss");
        for(int encounter=0;encounter<100;encounter++){
            pulse.clear();long t=start+encounter*20*sec;
            for(var cue:new EmanSkipState.Cue[]{EmanSkipState.Cue.RAG,EmanSkipState.Cue.HOLD_RAG,EmanSkipState.Cue.RAG_CASTED,EmanSkipState.Cue.FT,EmanSkipState.Cue.DUPLEX,EmanSkipState.Cue.CRIMSON,EmanSkipState.Cue.DUPLEX,EmanSkipState.Cue.KATANA}){
                pulse.observe(cue,t);
                check(pulse.alpha(t+100_000_000,1)==1,"every action and post-laser shield transition flashes");
                check(pulse.alpha(t+sec,1)==0,"every consecutive encounter has bounded titles");t+=2*sec;
            }
        }
        for(var cue:EmanSkipState.Cue.values()){
            var text=EmanSkipPrompt.text(cue,3);
            check(text.title().isEmpty()==(cue==EmanSkipState.Cue.NONE),"every action has a title");
            check(!text.subtitle().contains("~")&&!text.subtitle().contains("Laser")&&!text.subtitle().contains(" in "),"instructions contain no on-screen countdowns");
        }
        check(EmanSkipPrompt.text(EmanSkipState.Cue.PREPARE_FT,3).title().equals("THERMO + TIGER"),"loadout action follows the Rag hold");
        check(EmanSkipPrompt.text(EmanSkipState.Cue.FT,3).subtitle().contains("3 shots"),"FT target remains an instruction");
        for(double duration:new double[]{Double.NaN,Double.POSITIVE_INFINITY,-1,1,10}){
            pulse.clear();pulse.observe(EmanSkipState.Cue.RAG,start);
            check(Double.isFinite(pulse.alpha(start+100_000_000,duration)),"duration sanitization keeps rendering finite");
            check(pulse.alpha(start+3*sec,duration)==0,"configured durations cannot leave persistent titles");
        }
        var early=new EmanSkipState();early.boss(1);early.mount(2,0,0);
        check(early.cue(6.3,25,PLAN)==EmanSkipState.Cue.DUPLEX,"post-FT Duplex works without a Rag observation");
        early.unmounted(6.4);
        check(early.cue(6.4,25,PLAN)==EmanSkipState.Cue.DUPLEX,"observed laser exit and remaining shield work without Rag");
        var delayed=new EmanSkipState();delayed.boss(1);delayed.mount(2,0,0);delayed.rag(1,2);
        check(delayed.casting(3.04),"reported two-second charge retains one-tick margin");
        check(delayed.cue(3.06,25,PLAN)==EmanSkipState.Cue.RAG&&!delayed.ragConfirmed(),"charge expiration never invents activation");
        delayed.rag(3.2,3);
        check(delayed.cue(3.3,25,PLAN)==EmanSkipState.Cue.RAG&&!delayed.ragConfirmed(),"delayed duplicate leaves action schedule unchanged");
        delayed.rag(4);
        check(delayed.cue(4,25,PLAN)==EmanSkipState.Cue.PREPARE_FT&&!delayed.ragConfirmed(),"generic use message cannot block timed preparation");
        check(delayed.confirmRag(4,false)&&delayed.cue(4,25,PLAN)==EmanSkipState.Cue.PREPARE_FT,"independent confirmation does not restart a phase title");
        check(!delayed.confirmRag(4.2,false),"duplicate activation cannot restart a title");
        var progress=new EmanSkipState();progress.boss(1);progress.mount(2,0,0);progress.rag(0,3);progress.rag(1.8,1);
        check(Math.abs(progress.castRemaining(2)-.85)<.001,"server progress shortens the original late estimate");
        progress.cancelRag();progress.rag(2,1);
        check(progress.cue(2.9,25,PLAN)!=EmanSkipState.Cue.RAG_CASTED,"cancelled charge never announces completion");
        check(!progress.confirmRag(3,false),"cancelled casts reject even a later matching sound");
        check(EmanSkipPrompt.text(EmanSkipState.Cue.RAG_CASTED,3).title().equals("RAG CASTED"),"completion has its own brief title");
        check(EmanSkipPrompt.text(EmanSkipState.Cue.RAG_CASTED,3).subtitle().contains("Thermo + Tiger"),"completion points directly to the next loadout");
        for(String text:new String[]{"CASTING IN 3s","§6§lCASTING IN §e2s","100 Mana    CASTING IN 1.5s"})
            check(Double.isFinite(EmanRagChannel.remaining(text,true,true)),"owned countdown progress parsed");
        check(EmanRagChannel.remaining("CASTING IN 1s",true,true)==1,"remaining one second read exactly");
        check(Double.isNaN(EmanRagChannel.remaining("Party > Other: CASTING IN 1s",false,true)),"chat cannot supply cast progress");
        check(Double.isNaN(EmanRagChannel.remaining("CASTING IN 1s",true,false)),"unowned actionbar cannot start a cast");
        for(String text:new String[]{"CASTING IN 9s","CASTING IN NaNs","CASTING IN -1s","Used Ragnarock!"})
            check(Double.isNaN(EmanRagChannel.remaining(text,true,true)),"malformed or unrelated progress ignored");
        for(float pitch:new float[]{94f/63f,1.5f})check(EmanRagSignal.matches("minecraft:entity.wolf.death",pitch,.25,true),"both legacy and modern server activation pitches supported");
        check(!EmanRagSignal.matches("minecraft:entity.wolf.hurt",94f/63f,0,true),"ordinary wolf sounds cannot confirm activation");
        check(!EmanRagSignal.matches("minecraft:entity.wolf.death",1,0,true),"wrong pitch rejected");
        check(!EmanRagSignal.matches("minecraft:entity.wolf.death",94f/63f,16,true),"another player's distant activation rejected");
        check(!EmanRagSignal.matches("minecraft:entity.wolf.death",94f/63f,0,false),"must still hold the Rag weapon");
        for(double range:new double[]{Double.NaN,Double.POSITIVE_INFINITY,-1})check(!EmanRagSignal.matches("minecraft:entity.wolf.death",94f/63f,range,true),"invalid sound positions rejected");
        var missing=new EmanSkipState();missing.boss(1);missing.mount(2,0,0);missing.rag(0);
        check(missing.cue(20,0,PLAN)==EmanSkipState.Cue.CRIMSON&&!missing.ragConfirmed(),"missing activation does not block swap or falsely confirm success");
        check(!missing.confirmRag(20,false),"old sounds outside the charge window cannot confirm a buff");
        var signal=new EmanSkipState();signal.boss(1);signal.mount(2,0,0);
        check(!signal.confirmRag(1,false),"holding a Rag without charge evidence cannot confirm a sound");
        check(signal.confirmRag(3,true)&&signal.ragConfirmed(),"recent own use plus activation signal can work without countdown packets");
        signal.clear();check(!signal.confirmRag(3,true),"world or encounter reset disarms old activation evidence");
        var ahead=new EmanSkipState();ahead.boss(1);ahead.mount(2,0,0);ahead.rag(0);
        check(ahead.confirmRag(2.8,false)&&ahead.cue(2.8,25,PLAN)==EmanSkipState.Cue.RAG,"early real activation does not advance the timed action schedule");
        var late=new EmanSkipState();late.boss(1);late.mount(2,0,0);late.rag(4);
        check(late.confirmRag(7.7,false)&&late.cue(7.7,25,PLAN)==EmanSkipState.Cue.CRIMSON,"late real activation cannot obscure the urgent swap action");
        check(late.cue(8.1,25,PLAN)==EmanSkipState.Cue.CRIMSON,"late completion does not hold up the next urgent instruction");
        var menuAlert=new EmanRagAlert();long event=20*sec;
        check(menuAlert.alpha(event,1.35)==0,"menu notification remains inactive before confirmation");
        menuAlert.trigger(event);
        check(menuAlert.alpha(event+100_000_000,1.35)==1,"menu notification clearly visible after activation");
        check(menuAlert.alpha(event+sec,1.35)==1,"notification survives the old one-second cue window");
        check(menuAlert.alpha(event+2*sec,1.35)==0,"menu overlay ends without waiting for menu closure");
        menuAlert.clear();check(menuAlert.alpha(event+100_000_000,1.35)==0,"boss/world reset clears menu notification");
        for(int width:new int[]{160,320,720,1440})for(int height:new int[]{100,240,450,900}){
            var box=EmanRagAlert.layout(width,height,4);
            check(box.x()>=0&&box.y()>=0&&box.x()+box.width()<=width&&box.y()+box.height()<=height,"menu banner fits small windows and large HUD scales");
        }
        check(oldSettings.ragAlert&&oldSettings.ragSound&&oldSettings.ragIndependentSound,"existing configs gain the requested visible and audible confirmation");
        check(EmanRagAlertSound.volume(0)==0&&EmanRagAlertSound.volume(4)==1,"chime gain respects mute and maximum");
        check(EmanRagAlertSound.volume(.37)==.37,"chime gain changes smoothly");
        try(var bytes=EmanRagAlertSound.class.getResourceAsStream("/assets/spotify_dm/sounds/rag_ready.wav")){
            check(bytes!=null,"bundled original chime exists");
            try(var audio=javax.sound.sampled.AudioSystem.getAudioInputStream(new java.io.BufferedInputStream(bytes))){
                check(audio.getFormat().getSampleRate()==44100&&audio.getFrameLength()>0&&audio.getFrameLength()<44100,"chime is short valid PCM audio");
            }
        }catch(Exception e){throw new AssertionError("Rag chime must decode",e);}
        return checks;
    }
}
