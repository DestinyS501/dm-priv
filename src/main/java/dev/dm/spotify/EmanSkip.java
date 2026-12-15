package dev.dm.spotify;

import com.google.gson.GsonBuilder;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enderman;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;

/** Read-only prompts for the player's T4 Voidgloom. No input, equipment swaps or commands are sent. */
public final class EmanSkip {
    static final class Settings {
        boolean enabled=false,centered=true,subtitle=true,sound=false,damageCheck=true,bossDistance=true;
        boolean ragAlert=true,ragSound=true,ragIndependentSound=true;
        double x=.5,y=.34,scale=2.8,laserSeconds=8.2,ftLead=3,ftWindow=1,swapLead=.65,titleSeconds=1;
        double ragAlertSeconds=1.35,ragVolume=.7;
        int color=0xFF3333,shotTarget=3;
        private transient EmanSkipState.Plan schedule;
        EmanSkipState.Plan plan(){if(schedule==null)schedule=new EmanSkipState.Plan(laserSeconds,ftLead,ftWindow,swapLead);return schedule;}
        void sanitize(){
            x=finite(x,.5,0,1);y=finite(y,.34,0,1);scale=finite(scale,2.8,.5,4);color&=0xFFFFFF;shotTarget=Math.clamp(shotTarget,1,8);
            titleSeconds=finite(titleSeconds,1,.4,2.5);
            ragAlertSeconds=finite(ragAlertSeconds,1.35,.5,3);ragVolume=EmanRagAlertSound.volume(ragVolume);
            schedule=null;var p=plan();laserSeconds=p.laserSeconds();ftLead=p.ftLead();ftWindow=p.ftWindow();swapLead=p.swapLead();
        }
    }
    private static Settings settings=new Settings();
    static final EmanSkipState sequence=new EmanSkipState();
    static final EmanSkipClock clock=new EmanSkipClock();
    private static final EmanSkipPrompt prompt=new EmanSkipPrompt(),previewPrompt=new EmanSkipPrompt();
    static final EmanRagAlert ragAlert=new EmanRagAlert();
    private static boolean ragAlertPreview;
    private static boolean previewConfirmed;
    private static final SlayerTargets ownedTargets=new SlayerTargets();
    private static final RagnarokCooldown ragCooldown=new RagnarokCooldown();
    private static final com.google.gson.Gson JSON=new GsonBuilder().setPrettyPrinting().create();
    private static final Pattern HITS=Pattern.compile("(?:^|\\s)(\\d{1,3}) Hits?(?:$|\\s)");
    private static final Pattern HEALTH=Pattern.compile("(?:^|\\s)[\\d,.]+[kKmMbBtT]?(?:/[\\d,.]+[kKmMbBtT]?)?%?\\s*[❤♥]");
    private static final Map<Integer,Integer> pending=new LinkedHashMap<>();
    private static Object world;
    private static Enderman boss;
    private static ArmorStand bossTag;
    private static boolean seeded,collecting,ended;
    private static int ticks;
    private static int shield=-1;
    private static double distance=Double.NaN;
    private static long attemptNs,previewNs;
    private static boolean attempted;
    private static EmanSkipState.Cue lastCue=EmanSkipState.Cue.NONE;
    private static Path file(){return FabricLoader.getInstance().getConfigDir().resolve("dm-eman-skip.json");}
    private static double finite(double v,double d,double lo,double hi){return EmanSkipState.finite(v,d,lo,hi);}
    static boolean enabled(){return settings.enabled;}
    static void toggle(){settings.enabled=!settings.enabled;clearFight();save();}
    private static boolean tracking(){return settings.enabled||KatanaAbility.enabled()||EmanLasers.enabled();}
    private static boolean context(){var q=SlayerContext.get();return q.skyblock()&&q.quest()&&q.kind()==SlayerData.Kind.ENDERMAN&&(q.tier()==4||KatanaAbility.enabled());}
    static int ownedBossId(){sync();var mc=Minecraft.getInstance();return tracking()&&!ended&&fighting()&&mc.player!=null&&mc.player.isAlive()&&live(boss)&&boss.distanceToSqr(mc.player)<=64*64?boss.getId():-1;}
    private static boolean fighting(){return context()&&SlayerContext.get().lines().stream().anyMatch(s->s.contains("Slay the boss!"));}
    private static String name(Entity e){return e.hasCustomName()?SlayerData.clean(e.getCustomName().getString()):"";}
    private static boolean own(String s){return s.equals(Minecraft.getInstance().getUser().getName()+"'s SLAYER BOSS");}
    private static boolean live(Entity e){var mc=Minecraft.getInstance();return e!=null&&mc.level!=null&&e.level()==mc.level&&mc.level.getEntity(e.getId())==e&&!e.isRemoved()&&e.isAlive();}
    private static void clearFight(){boss=null;bossTag=null;shield=-1;distance=Double.NaN;pending.clear();sequence.clear();prompt.clear();previewPrompt.clear();ragAlert.clear();ragAlertPreview=false;previewConfirmed=false;seeded=false;attempted=false;previewNs=0;lastCue=EmanSkipState.Cue.NONE;}
    private static void sync(){var level=Minecraft.getInstance().level;if(world!=level){world=level;clearFight();clock.clear();ragCooldown.clear();ended=collecting=false;}}
    public static void time(long tick){
        var mc=Minecraft.getInstance();if(!tracking()||!mc.isSameThread()||mc.level==null)return;
        sync();var server=mc.getCurrentServer();if(server!=null&&ChatLogic.hypixel(server.ip)&&clock.sample(tick,System.nanoTime())){clearFight();ended=false;}
    }
    public static void metadata(int id){
        var mc=Minecraft.getInstance();if(!tracking()||!mc.isSameThread()||mc.level==null||mc.player==null)return;
        sync();if(ended)return;
        if(live(boss)){
            if(bossTag!=null&&id==bossTag.getId())readTag();
            else if(!live(bossTag)&&mc.level.getEntity(id) instanceof ArmorStand label&&bossLabel(label)){bossTag=label;readTag();}
            return;
        }
        if(!fighting())return;
        if(!(mc.level.getEntity(id) instanceof ArmorStand label)||!label.hasCustomName()||label.distanceToSqr(mc.player)>64*64)return;
        String n=name(label);if(!own(n)&&!n.contains("Voidgloom Seraph"))return;
        if(pending.size()>=32&&!pending.containsKey(id)){if(!own(n))return;pending.remove(pending.keySet().iterator().next());}
        pending.put(id,ticks+100);
    }
    private static void discover(){
        var mc=Minecraft.getInstance();
        for(var it=pending.entrySet().iterator();it.hasNext();){
            var next=it.next();var e=mc.level.getEntity(next.getKey());
            if(next.getValue()<ticks||!live(e)){it.remove();continue;}
            if(!own(name(e)))continue;
            for(var label:mc.level.getEntities(e,e.getBoundingBox().inflate(.4,3,.4),v->v instanceof ArmorStand&&v.hasCustomName())){
                if(!name(label).contains("Voidgloom Seraph"))continue;
                var bodies=mc.level.getEntities(label,label.getBoundingBox().inflate(.4,3,.4),v->v instanceof Enderman&&v.isAlive()&&!v.isRemoved());
                var found=bodies.stream().filter(v->Math.abs(v.getX()-e.getX())<=.65&&Math.abs(v.getZ()-e.getZ())<=.65)
                    .min(Comparator.comparingDouble(label::distanceToSqr)).orElse(null);
                if(found!=null){boss=(Enderman)found;bossTag=(ArmorStand)label;readTag();sequence.boss(boss.getId());pending.clear();return;}
            }
        }
    }
    public static void message(String text,boolean overlay){
        var mc=Minecraft.getInstance();if(!tracking()||!mc.isSameThread()||mc.player==null||!context())return;
        sync();String plain=SlayerData.clean(text);long now=System.nanoTime();
        if(!overlay){
            if(plain.equals("SLAYER QUEST STARTED!")){clearFight();ended=false;}
            else if(plain.equals("NICE! SLAYER BOSS SLAIN!")||plain.equals("SLAYER QUEST FAILED!")||plain.equals("Your Slayer Quest has been cancelled!")||plain.startsWith("YOU COCOONED YOUR SLAYER BOSS")){clearFight();ended=true;}
            else if(plain.matches("Ragnarock was cancelled due to (?:being hit|taking damage)!"))sequence.cancelRag();
        }
        boolean holding=RagnarokHud.item(mc.player.getMainHandItem())||RagnarokHud.item(mc.player.getOffhandItem());
        boolean recent=attempted&&now>=attemptNs&&now-attemptNs<5_000_000_000L;
        ragCooldown.observe(text,overlay,holding,now);
        double charge=EmanRagChannel.remaining(text,overlay,holding||recent);
        if(Double.isFinite(charge))sequence.rag(clock.at(now),charge);
        else if(RagnarokCooldown.confirms(text,overlay,holding||recent))sequence.rag(clock.at(now));
    }
    public static void sound(ClientboundSoundPacket packet){
        var mc=Minecraft.getInstance();
        if(!settings.enabled||!mc.isSameThread()||mc.player==null||mc.level==null)return;
        // Most incoming sounds are arrows/combat noise; avoid context and item-NBT work for them.
        if(!"entity.wolf.death".equals(packet.getSound().value().location().getPath()))return;
        sync();if(!fighting()||SlayerContext.get().tier()!=4||ended||!live(boss))return;
        boolean holding=RagnarokHud.item(mc.player.getMainHandItem());
        if(!EmanRagSignal.matches(packet.getSound().value().location().toString(),packet.getPitch(),
            mc.player.distanceToSqr(packet.getX(),packet.getY(),packet.getZ()),holding))return;
        long ns=System.nanoTime();double now=clock.at(ns);
        boolean recent=attempted&&ns>=attemptNs&&ns-attemptNs<15_000_000_000L;
        if(sequence.confirmRag(now,recent)){announceRag(ns,false);updateCue(now,ns);}
    }
    private static void announceRag(long ns,boolean sample){
        ragAlert.trigger(ns);ragAlertPreview=sample;
        if(settings.ragSound)EmanRagAlertSound.play(settings.ragVolume,settings.ragIndependentSound);
    }
    private static void tick(){
        sync();var mc=Minecraft.getInstance();if(!tracking()||mc.level==null||mc.player==null)return;
        if(!fighting()){if(collecting){clearFight();collecting=false;}ended=false;return;}
        collecting=true;if(ended)return;
        if(!mc.player.isAlive()){clearFight();ended=true;return;}
        ticks++;
        if(!seeded){seeded=true;for(var e:mc.level.getEntities(mc.player,mc.player.getBoundingBox().inflate(64),e->e instanceof ArmorStand&&e.hasCustomName()))metadata(e.getId());}
        if(!live(boss)){if(boss!=null){clearFight();ended=true;return;}if(ticks%5==0){
                discover();
                if(!live(boss)&&ownedTargets.ownedBoss() instanceof Enderman found&&found.distanceToSqr(mc.player)<=64*64){boss=found;sequence.boss(boss.getId());pending.clear();}
            }}
        if(!live(boss))return;
        double squaredDistance=boss.distanceToSqr(mc.player);
        if(squaredDistance>64*64){clearFight();ended=true;return;}
        distance=settings.enabled&&settings.bossDistance?Math.sqrt(squaredDistance):Double.NaN;
        if(!live(bossTag)&&ticks%5==0){
            // Local repair only when a previously associated label disappeared, never a world scan.
            bossTag=mc.level.getEntities(boss,boss.getBoundingBox().inflate(.5,4,.5),e->e instanceof ArmorStand&&bossLabel(e)).stream()
                .min(Comparator.comparingDouble(boss::distanceToSqr)).map(e->(ArmorStand)e).orElse(null);readTag();
        }
        if(!settings.enabled||SlayerContext.get().tier()!=4)return;
        double now=clock.at(System.nanoTime());var vehicle=boss.getVehicle();
        if(vehicle!=null&&live(vehicle))sequence.mount(vehicle.getId(),vehicle.tickCount,now);
        else sequence.unmounted(now);
        updateCue(now,System.nanoTime());
    }
    private static void updateCue(double now,long ns){
        var cue=sequence.cue(now,hits(),settings.plan());
        prompt.observe(cue,ns);
        if(cue!=lastCue){
            lastCue=cue;
            if(settings.sound&&cue!=EmanSkipState.Cue.NONE&&cue!=EmanSkipState.Cue.PREPARE_FT&&!(cue==EmanSkipState.Cue.RAG_CASTED&&settings.ragSound))Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING.value(),cue==EmanSkipState.Cue.CRIMSON?1.5f:1,.6f));
        }
    }
    private static void readTag(){shield=live(bossTag)?parseHits(name(bossTag)):-1;}
    private static boolean bossLabel(Entity e){return e.hasCustomName()&&name(e).contains("Voidgloom Seraph")&&Math.abs(e.getX()-boss.getX())<=.75&&Math.abs(e.getZ()-boss.getZ())<=.75&&Math.abs(e.getY()-boss.getY())<=5;}
    static int hits(){return live(bossTag)?shield:-1;}
    static double bossDistance(){return !ended&&live(boss)?distance:Double.NaN;}
    static int parseHits(String text){
        String n=SlayerData.clean(text);var m=HITS.matcher(n);
        if(!m.find())return HEALTH.matcher(n).find()?0:-1;
        try{return Math.clamp(Integer.parseInt(m.group(1)),0,100);}catch(NumberFormatException e){return -1;}
    }
    static void initialize(){
        try{if(Files.exists(file())){var s=JSON.fromJson(Files.readString(file()),Settings.class);if(s!=null)settings=s;}}catch(Exception ignored){}
        settings.sanitize();ClientTickEvents.END_CLIENT_TICK.register(mc->tick());
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc->EmanRagAlertSound.close());
        ScreenEvents.AFTER_INIT.register((mc,screen,w,h)->ScreenEvents.afterExtract(screen).register((s,g,mx,my,delta)->{if(settings.enabled||previewNs>0||ragAlertPreview){g.nextStratum();drawOverlay(g);}}));
        ClientEntityEvents.ENTITY_LOAD.register((e,l)->{if(e instanceof ArmorStand)metadata(e.getId());});
        ClientPlayConnectionEvents.DISCONNECT.register((h,mc)->{world=null;clearFight();clock.clear();ragCooldown.clear();});
        UseItemCallback.EVENT.register((player,level,hand)->{
            if(settings.enabled&&player==Minecraft.getInstance().player&&context()&&RagnarokHud.item(player.getItemInHand(hand))){attemptNs=System.nanoTime();attempted=true;ragCooldown.attempt(attemptNs);}
            return InteractionResult.PASS;
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("spotify_dm","eman_skip"),(g,d)->{
            var mc=Minecraft.getInstance();if(mc.player==null||mc.gui.hud.isHidden()||mc.gui.screen()!=null)return;
            drawOverlay(g);
        });
    }
    private static void drawOverlay(GuiGraphicsExtractor g){
        var mc=Minecraft.getInstance();
        if(mc.player==null||mc.gui.hud.isHidden())return;
        if(previewNs>0&&System.nanoTime()-previewNs<14_000_000_000L)draw(g,display(true));
        else if(settings.enabled&&context()&&SlayerContext.get().tier()==4&&live(boss))draw(g,display(false));
        drawRagAlert(g);
    }
    private static void save(){settings.sanitize();try{Files.createDirectories(file().getParent());var t=file().resolveSibling("dm-eman-skip.json.tmp");Files.writeString(t,JSON.toJson(settings));Files.move(t,file(),StandardCopyOption.REPLACE_EXISTING);}catch(Exception e){DmChat.send("Could not save Eman helper settings.");}}
    private record Display(EmanSkipState.Cue cue,String title,String sub,String details,double alpha){}
    private static Display display(boolean sample){
        long ns=System.nanoTime();double now=clock.at(ns);int hits=hits();
        var cue=sequence.cue(now,hits,settings.plan());
        if(sample){
            double t=previewNs>0?(ns-previewNs)/1e9:5.5;
            var s=new EmanSkipState();s.boss(1);s.mount(2,0,0);if(t>=.8)s.rag(.8);if(t>=3.85)s.confirmRag(3.85,false);if(t>=settings.laserSeconds)s.unmounted(settings.laserSeconds);
            var p=settings.plan();cue=s.cue(t,t>=p.laserSeconds()&&t<p.laserSeconds()+.7?12:0,p);
            previewPrompt.observe(cue,ns);
            if(t>=3.85&&!previewConfirmed){previewConfirmed=true;announceRag(ns,true);}
        }
        var text=EmanSkipPrompt.text(cue,settings.shotTarget);String title=text.title(),sub=text.subtitle();
        if(!sample&&cue==EmanSkipState.Cue.RAG&&ragCooldown.known()&&ragCooldown.remaining(ns)>0){title="RAG ON COOLDOWN";sub="Prepare your FT setup";}
        if(!sample&&sequence.ragCancelled()&&cue!=EmanSkipState.Cue.NONE)sub="Rag cancelled · "+sub;
        if(!sample&&clock.stale(ns)&&cue!=EmanSkipState.Cue.NONE)sub="Waiting for server clock · "+sub;
        return new Display(cue,title,sub,EmanSkipDetails.line(cue,settings.damageCheck,settings.bossDistance,sample?3.2:bossDistance()),(sample?previewPrompt:prompt).alpha(ns,settings.titleSeconds));
    }
    private record Bounds(int x,int y,int w,int h,double scale){}
    private static Bounds bounds(int w,int h){
        int linesHeight=(settings.subtitle?22:10)+(settings.damageCheck||settings.bossDistance?10:0);
        double scale=Math.min(settings.scale,Math.min(Math.max(1,w-12)/160d,Math.max(1,h-12)/(double)linesHeight));int width=(int)Math.ceil(160*scale),height=(int)Math.ceil(linesHeight*scale);
        int x=settings.centered?(w-width)/2:(int)Math.clamp(settings.x*w,0,Math.max(0,w-width));int y=(int)Math.clamp(settings.y*h,0,Math.max(0,h-height));return new Bounds(x,y,width,height,scale);
    }
    private static void draw(GuiGraphicsExtractor g,Display view){
        if(view.cue==EmanSkipState.Cue.NONE||view.alpha<.02)return;var b=bounds(g.guiWidth(),g.guiHeight());var pose=g.pose();var font=TitleFonts.font();
        int opacity=(int)Math.round(255*view.alpha)<<24;
        var title=Component.literal(view.title).withStyle(ChatFormatting.BOLD);pose.pushMatrix();try{
            pose.translate(b.x,b.y);pose.scale((float)b.scale,(float)b.scale);g.text(font,title,(160-font.width(title))/2,0,opacity|settings.color,true);
            if(settings.subtitle){pose.pushMatrix();try{pose.translate(0,13);pose.scale(.65f,.65f);var line=Component.literal(view.sub);g.text(font,line,(int)((160/.65-font.width(line))/2),0,opacity|0xEAF3F6,true);}finally{pose.popMatrix();}}
            if(!view.details.isEmpty()){pose.translate(0,settings.subtitle?24:13);pose.scale(.6f,.6f);var line=Component.literal(view.details);g.text(font,line,(int)((160/.6-font.width(line))/2),0,opacity|0xEAF3F6,true);}
        }finally{pose.popMatrix();}
    }
    static void preview(GuiGraphicsExtractor g){var text=EmanSkipPrompt.text(EmanSkipState.Cue.FT,settings.shotTarget);draw(g,new Display(EmanSkipState.Cue.FT,text.title(),text.subtitle(),EmanSkipDetails.line(EmanSkipState.Cue.FT,settings.damageCheck,settings.bossDistance,3.2),1));}
    static void preview(){previewPrompt.clear();previewConfirmed=false;previewNs=System.nanoTime();Minecraft.getInstance().gui.setScreen(null);}
    static void previewRagAlert(){announceRag(System.nanoTime(),true);}
    private static void drawRagAlert(GuiGraphicsExtractor g){
        if(!settings.ragAlert||(!settings.enabled&&!ragAlertPreview))return;
        var mc=Minecraft.getInstance();if(!ragAlertPreview&&(mc.player==null||!mc.player.isAlive()||mc.level==null))return;
        double a=ragAlert.alpha(System.nanoTime(),settings.ragAlertSeconds);if(a<.02)return;
        g.nextStratum();int w=g.guiWidth(),h=g.guiHeight(),edge=(int)Math.round(200*a)<<24;
        g.fill(0,0,w,3,edge|settings.color);g.fill(0,h-3,w,h,edge|settings.color);
        g.fill(0,3,3,h-3,edge|settings.color);g.fill(w-3,3,w,h-3,edge|settings.color);
        var b=EmanRagAlert.layout(w,h,settings.scale);var pose=g.pose();pose.pushMatrix();try{
            pose.translate(b.x(),b.y());pose.scale((float)b.scale(),(float)b.scale());
            DmUi.round(g,0,0,190,40,((int)Math.round(230*a)<<24)|0x07151D);
            DmUi.roundOutline(g,0,0,190,40,((int)Math.round(245*a)<<24)|settings.color);
            int opacity=(int)Math.round(255*a)<<24;var font=TitleFonts.font();
            var title=Component.literal("RAG CASTED").withStyle(ChatFormatting.BOLD);
            g.text(font,title,(190-font.width(title))/2,7,opacity|settings.color,true);
            pose.translate(0,24);pose.scale(.75f,.75f);var sub=Component.literal("SWAP LOADOUT NOW").withStyle(ChatFormatting.BOLD);
            g.text(font,sub,(int)((190/.75-font.width(sub))/2),0,opacity|0xFFFFFF,true);
        }finally{pose.popMatrix();}
    }
    static void open(){HudStudio.open(model(),DmHome.Category.SLAYER);}
    static HudStudio.Model model(){return new HudStudio.Model(){
        public String title(){return "Eman double-skip helper";}
        public int[] bounds(int w,int h){var b=EmanSkip.bounds(w,h);return new int[]{b.x,b.y,b.w,b.h};}
        public void moveTo(double x,double y,int w,int h){var b=EmanSkip.bounds(w,h);settings.centered=false;settings.x=Math.clamp(x,0,Math.max(0,w-b.w))/Math.max(1,w);settings.y=Math.clamp(y,0,Math.max(0,h-b.h))/Math.max(1,h);}
        public double scale(){return settings.scale;}public void scale(double v){settings.scale=finite(v,2.8,.5,4);}public double maxScale(){return 4;}
        public boolean centerX(){return settings.centered;}public void centerX(boolean v,int w,int h){settings.x=EmanSkip.bounds(w,h).x/(double)Math.max(1,w);settings.centered=v;}
        public void reset(){settings.x=.5;settings.y=.34;settings.scale=2.8;settings.centered=true;}
        public void draw(GuiGraphicsExtractor g){EmanSkip.preview(g);}public void save(){EmanSkip.save();}
        public java.util.function.BooleanSupplier enabled(){return EmanSkip::enabled;}public Runnable toggle(){return EmanSkip::toggle;}
        public void controls(DmStudio.Form f,HudStudio page){
            f.header("Prompts");
            f.slider("Title duration",.4,2.5,.05,()->settings.titleSeconds,v->{settings.titleSeconds=v;save();},v->String.format(Locale.ROOT,"%.2fs",v));
            f.toggle("Smaller instructions",null,()->settings.subtitle,()->{settings.subtitle=!settings.subtitle;save();});
            f.toggle("Check damage ticks","Reminder from FT shooting through the return to DPS; confirm the damage visually.",()->settings.damageCheck,()->{settings.damageCheck=!settings.damageCheck;save();});
            f.toggle("Boss distance","Straight-line distance to your tracked boss, in blocks. No safe-range threshold.",()->settings.bossDistance,()->{settings.bossDistance=!settings.bossDistance;save();});
            f.toggle("Cue sound","Quiet game sound when the instruction changes.",()->settings.sound,()->{settings.sound=!settings.sound;save();});
            f.header("Rag confirmation");
            f.toggle("Menu-visible alert","Bright banner and edge pulse, including over the loadout menu.",()->settings.ragAlert,()->{settings.ragAlert=!settings.ragAlert;save();});
            f.slider("Rag alert duration",.5,3,.05,()->settings.ragAlertSeconds,v->{settings.ragAlertSeconds=v;save();},v->String.format(Locale.ROOT,"%.2fs",v));
            f.toggle("Rag chime","Distinct two-tone sound, once per confirmed activation.",()->settings.ragSound,()->{settings.ragSound=!settings.ragSound;if(!settings.ragSound)EmanRagAlertSound.stop();save();});
            f.toggle("Independent chime volume","Audible when Minecraft is quiet; respects system volume and mute.",()->settings.ragIndependentSound,()->{settings.ragIndependentSound=!settings.ragIndependentSound;EmanRagAlertSound.stop();save();});
            f.slider("Rag chime volume",0,1,.01,()->settings.ragVolume,v->{settings.ragVolume=EmanRagAlertSound.volume(v);if(settings.ragVolume<=0)EmanRagAlertSound.stop();save();},v->Math.round(v*100)+"%");
            f.button("Preview Rag confirmation",DmUi.Kind.SECONDARY,EmanSkip::previewRagAlert);
            f.link("Text colour",null,()->DmUi.hex(settings.color),()->ColorPage.open(page,"Eman prompt colour",settings.color,"SHOOT FT TERM",v->{settings.color=v;save();}));
            f.slider("FT shot target",1,8,1,()->settings.shotTarget,v->{settings.shotTarget=(int)v;save();},v->Math.round(v)+" shots");
            f.link("Timing","Adjust the FT window and return-to-Crimson lead",null,()->page.open(EmanSkip::timingPage));
            f.button("Preview full sequence",DmUi.Kind.SECONDARY,EmanSkip::preview);
        }
        public String note(){return "Brief action titles for your own T4 Voidgloom, first laser per boss. No on-screen countdowns. Cue scheduling follows server time independently of Rag detection and waits for the observed laser exit. All action titles also appear over menus. Check damage ticks is a reminder, not ferocity confirmation. Boss distance is between player and boss positions, not attack reach or a safe range. Confirm your active pet. No actions are automated.";}
    };}
    private static FormPage timingPage(){return new FormPage("Double-skip timing","Tune these timings against your own runs.",DmHome.Category.SLAYER,(p,w,i)->{
        w.header("Laser sequence");
        w.slider("Laser duration estimate",7.5,10,.05,()->settings.laserSeconds,v->{settings.laserSeconds=v;save();},v->String.format(Locale.ROOT,"%.2fs",v));
        w.slider("Show FT before laser ends",2.5,4.25,.05,()->settings.ftLead,v->{settings.ftLead=v;save();},v->String.format(Locale.ROOT,"%.2fs",v));
        w.slider("Time for FT shots",.25,1.25,.05,()->settings.ftWindow,v->{settings.ftWindow=v;save();},v->String.format(Locale.ROOT,"%.2fs",v));
        w.slider("Crimson + Gdrag lead",0,1,.05,()->settings.swapLead,v->{settings.swapLead=v;save();},v->String.format(Locale.ROOT,"%.2fs",v));
        w.button("Reset timing",DmUi.Kind.SECONDARY,()->{settings.laserSeconds=8.2;settings.ftLead=3;settings.ftWindow=1;settings.swapLead=.65;save();p.refresh();});
        i.header("Sequence");i.note("First laser starts → Rag. Timed loadout preparation → Thermo + Tiger. FT window → Duplex. Return to Crimson + Gdrag before the predicted end. Laser exit → clear any remaining shield, then katana DPS.");
        i.note("Later lasers do not restart the Rag sequence. The shot target is a reminder; confirm your hits and active pet yourself.");
        i.note("RAG CASTED requires the server's activation sound at your position while holding Rag, tied to your charge or recent use. No timer fallback. This observes activation, not a raw Strength stat; network delivery still adds latency. This optional banner never delays or changes the timed action sequence. Missing, delayed or cancelled Rag signals do not block FT, Duplex or Crimson prompts.");
    });}
}
