package dev.dm.spotify;

final class VoidgloomLaserChecks {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    static int run(){
        checks=0;
        var json=new com.google.gson.Gson();
        var old=json.fromJson("{\"enabled\":false,\"seconds\":6.5,\"x\":0.4,\"y\":0.3,\"scale\":1.6,\"color\":123456,\"centered\":false}",VoidgloomLaserTimer.Settings.class);
        old.sanitize();
        check(old.seconds==8.2&&old.timingVersion==1,"legacy 6.5s estimate migrates to complete mounted phase");
        check(!old.enabled&&!old.centered&&old.x==.4&&old.y==.3&&old.scale==1.6&&old.color==123456,"duration migration preserves enabled state, position, size and colour");
        old.seconds=6.5;old.sanitize();check(old.seconds==6.5,"an explicit adjustment after migration stays unchanged");
        var custom=json.fromJson("{\"seconds\":8.65}",VoidgloomLaserTimer.Settings.class);custom.sanitize();check(custom.seconds==8.65,"legacy custom phase duration is preserved");
        var defaults=new VoidgloomLaserTimer.Settings();defaults.sanitize();check(defaults.seconds==8.2&&VoidgloomLaserPhase.seconds(Double.NaN)==8.2,"new and invalid settings use the corrected default");
        var phase=new VoidgloomLaserPhase();
        phase.observe(1,2,0,0);
        check(Math.abs(phase.remaining(6.5,defaults.seconds)-1.7)<.00001,"reported regression: old zero still has 1.7 seconds of the full phase left");
        check(Math.abs(phase.remaining(8,defaults.seconds)-.2)<.00001&&phase.remaining(8.2,defaults.seconds)==0,"complete mounted phase includes wind-up");
        phase.observe(1,-1,0,8.2);phase.observe(1,3,2,20);
        check(Math.abs(phase.remaining(20,defaults.seconds)-8.1)<.00001,"later phase uses corrected duration with fresh mount-age compensation");
        phase.clear();
        check(!phase.active()&&Double.isNaN(phase.remaining(0,6.5)),"no phase before an observed mount");
        phase.observe(1,2,0,10);
        check(phase.active()&&phase.remaining(10,6.5)==6.5,"fresh own phase starts countdown");
        phase.observe(1,2,60,13);
        check(phase.remaining(13,6.5)==3.5,"same mount observations never restart timer");
        check(phase.remaining(17,6.5)==0&&phase.active(),"zero estimate does not claim actual laser exit");
        phase.observe(1,-1,0,17);check(!phase.active(),"actual dismount hides the countdown");
        phase.observe(1,2,140,17.1);check(phase.remaining(17.1,6.5)==0,"same mount correction cannot restart an expired estimate");
        phase.observe(1,-1,0,18);phase.observe(1,3,0,20);
        check(phase.active()&&phase.remaining(20,6.5)==6.5,"later lasers get a fresh countdown");
        phase.observe(4,3,2,30);check(Math.abs(phase.remaining(30,6.5)-6.4)<.001,"new boss clears old phase and compensates fresh observation age");
        phase.clear();phase.observe(1,2,70,10);
        check(phase.active()&&Double.isNaN(phase.remaining(10,6.5)),"late enabling shows active instead of invented precision");
        phase.observe(1,3,0,15);check(phase.remaining(15,6.5)==6.5,"fresh next phase repairs late-enable unknown timing");
        phase.observe(-1,3,0,16);check(!phase.active(),"losing personal boss identity clears phase");
        phase.observe(1,2,0,Double.NaN);check(!phase.active(),"invalid server time cannot arm phase");
        for(double estimate:new double[]{Double.NaN,Double.POSITIVE_INFINITY,-1,6.5,50})check(Double.isFinite(VoidgloomLaserPhase.seconds(estimate))&&VoidgloomLaserPhase.seconds(estimate)>=6&&VoidgloomLaserPhase.seconds(estimate)<=10,"estimate remains finite and bounded");
        var clock=new VoidgloomClock();long sec=1_000_000_000L;
        clock.sample(100,0);phase.observe(1,2,0,clock.at(0));clock.sample(120,2*sec);
        check(phase.remaining(clock.at(3*sec),6.5)==5,"10 TPS stretches countdown against real time");
        double last=phase.remaining(clock.at(50*sec),6.5);
        check(last==phase.remaining(clock.at(100*sec),6.5)&&clock.stale(100*sec),"stalled clock cannot consume an entire phase estimate");
        for(int tps:new int[]{10,15,20}){
            clock.clear();phase.clear();clock.sample(0,0);phase.observe(1,2,0,clock.at(0));
            for(int wall=1;wall<=8;wall++){clock.sample((long)wall*tps,wall*sec);clock.at(wall*sec);}
            check(Math.abs(phase.remaining(clock.at(8*sec),defaults.seconds)-(8.2-8*tps/20d))<.00001,"corrected phase budget follows server progress at "+tps+" TPS");
            clock.sample(164,20*sec);check(phase.remaining(clock.at(20*sec),defaults.seconds)==0,"all TPS paths reach zero at 164 observed server ticks");
        }
        phase.clear();check(!phase.active(),"disconnect and encounter reset clear timer");
        int color=LaserTint.enter(0xFFFF2EB2);float width=LaserTint.enterWidth(2);
        try{
            check(Math.abs(LaserTint.radius(.2f)-.4f)<.00001,"core beam radius doubles");
            check(Math.abs(LaserTint.radius(.282f)-.564f)<.00001,"beam end radius doubles consistently");
            int other=LaserTint.enter(0);float nested=LaserTint.enterWidth(4);
            try{check(LaserTint.radius(.2f)==.2f,"ordinary nested guardian geometry stays vanilla");}
            finally{LaserTint.leaveWidth(nested);LaserTint.leave(other);}
            check(Math.abs(LaserTint.radius(.2f)-.4f)<.00001,"nested render scope restores own width");
            float[] seen={0};Thread thread=new Thread(()->seen[0]=LaserTint.radius(.2f));thread.start();try{thread.join();}catch(InterruptedException e){throw new AssertionError(e);}
            check(seen[0]==.2f,"width scope never leaks across rendering threads");
        }finally{LaserTint.leaveWidth(width);LaserTint.leave(color);}
        check(LaserTint.radius(.2f)==.2f,"render submission releases width scope");
        for(double n:new double[]{Double.NaN,Double.POSITIVE_INFINITY,-1,2,10})check(Double.isFinite(LaserTint.validWidth(n))&&LaserTint.validWidth(n)>=1&&LaserTint.validWidth(n)<=4,"width control bounded to 1–4x");
        // Inspect the actual compile-target beam, rather than assuming its radius constants exist.
        try(var input=VoidgloomLaserChecks.class.getResourceAsStream("/net/minecraft/client/renderer/entity/GuardianRenderer.class")){
            check(input!=null,"Minecraft beam class available for target verification");int[] radii={0,0};
            new org.objectweb.asm.ClassReader(input).accept(new org.objectweb.asm.ClassVisitor(org.objectweb.asm.Opcodes.ASM9){
                public org.objectweb.asm.MethodVisitor visitMethod(int access,String name,String desc,String signature,String[] exceptions){
                    if(!name.equals("renderBeam"))return null;
                    return new org.objectweb.asm.MethodVisitor(org.objectweb.asm.Opcodes.ASM9){public void visitLdcInsn(Object value){if(value instanceof Float n){if(n==.2f)radii[0]++;if(n==.282f)radii[1]++;}}};
                }
            },org.objectweb.asm.ClassReader.SKIP_DEBUG|org.objectweb.asm.ClassReader.SKIP_FRAMES);
            check(radii[0]>=8&&radii[1]>=8,"both vanilla radii used by the thickness hook exist in the real beam target");
        }catch(Exception e){throw new AssertionError("Minecraft beam target verification",e);}
        return checks;
    }
}
