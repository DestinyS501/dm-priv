package dev.dm.spotify;

import com.google.gson.Gson;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;

/** Read-only meter observations, saved per account/profile and floor/boss. No automatic menu opening. */
final class RngMilestoneAlerts {
    static final class Settings {
        boolean enabled=true,slayers=true,dungeons=true,otherMeters=true,image=true,sound=true,independent=true;
        double seconds=2.5,volume=.8,minPercent=69.9,maxPercent=70.1,crossingTolerance=.4;
        transient RngAlertRange range=RngAlertRange.DEFAULT;
        boolean allows(String meter){
            if(!enabled||meter==null)return false;
            return meter.startsWith("slayer:")?slayers:meter.startsWith("dungeon:")?dungeons:meter.startsWith("other:")&&otherMeters;
        }
        void sanitize(){range=new RngAlertRange(minPercent,maxPercent,crossingTolerance);minPercent=range.minimum();maxPercent=range.maximum();crossingTolerance=range.crossingTolerance();seconds=Math.clamp(Double.isFinite(seconds)?seconds:2.5,.5,5);volume=Math.clamp(Double.isFinite(volume)?volume:.8,0,1);}
    }
    static Settings settings=new Settings();
    static RngMilestoneState book=new RngMilestoneState();
    private static final Gson JSON=new Gson();
    private static final Path CONFIG=FabricLoader.getInstance().getConfigDir().resolve("dm-rng-alert.json"),DATA=CONFIG.resolveSibling("dm-rng-progress.json");
    private static final Identifier CAT=Identifier.fromNamespaceAndPath("spotify_dm","textures/gui/rng70_cat.png");
    private static final ExecutorService disk=Executors.newSingleThreadExecutor(r->{var t=new Thread(r,"DM RNG save");t.setDaemon(true);return t;});
    private static final Pattern TEAM=Pattern.compile("^Team Score: (\\d+) \\((S\\+?)\\)$");
    private static final Pattern DROP=Pattern.compile("^RNG METER! Reselected the (.+?) for .+ CLICK HERE to select a new drop!$");
    private static final Pattern PROFILE=Pattern.compile("^(?:You are playing on profile: |Your profile was changed to: )([\\w -]+?)(?: \\(Co-op\\))?$"),START=Pattern.compile("^Dungeon starts in 1 second[.!]$");
    private static String scope="",profileName="",floor="",oldProfileApi="";
    private static SlayerData.Kind activeSlayer;
    private static Object world;
    private static boolean resultSeen,dirty,preview;
    private static int ticks;
    private static long saveAt,pendingAt,alertAt;
    private static String pendingFloor="",pendingScope="";
    private static long pendingGain;
    private static final Deque<RngMeterReading> queue=new ArrayDeque<>();
    static RngMeterReading showing;
    static boolean enabled(){return settings.enabled;}
    static void toggle(){settings.enabled=!settings.enabled;if(!settings.enabled)clearAlert();saveSettings();}
    private static boolean allowed(String meter){return settings.allows(meter);}
    private static boolean context(){return SlayerContext.get().skyblock();}
    static void profile(String key){
        // The API UUID is stable across launches; SH object identity is deliberately not a disk key.
        if(!key.contains(":api:")||key.equals(oldProfileApi))return;
        oldProfileApi="";
        var mc=Minecraft.getInstance();String named=mc.player==null||profileName.isEmpty()?"":mc.player.getUUID()+":name:"+profileName;
        boolean sameIdentity=scope.isEmpty()||scope.equals(named)||scope.equals(key);
        if(sameIdentity&&!named.isEmpty()&&!key.equals(book.aliases.get(named))){book.alias(named,key);dirty=true;}
        if(scope.equals(named)){scope=key;return;} // Same profile gaining its stable UUID must not cancel/repeat the alert.
        useScope(key);
    }
    private static void useScope(String key){if(!scope.equals(key)){scope=key;clearAlert();pendingAt=0;}}
    private static void ensureScope(){
        var mc=Minecraft.getInstance();if(scope.isEmpty()&&mc.player!=null&&!profileName.isEmpty()){String named=mc.player.getUUID()+":name:"+profileName;useScope(book.aliases.getOrDefault(named,named));}
    }
    static void slayer(SlayerData.Kind kind,SlayerData.Stats stats){
        if(!allowed("slayer:"+kind.name())||!context()||!oldProfileApi.isEmpty())return;ensureScope();
        if(stats.goalKnown&&stats.item.isEmpty()&&!scope.isEmpty()){
            var e=book.entries.get(scope+"|slayer:"+kind.name());if(e!=null&&!e.name.isEmpty()){e.name="";e.item="";e.goal=-1;dirty=true;}return;
        }
        if(!stats.goalKnown||stats.item.isEmpty()||stats.goal<=0||stats.meter<0)return;
        accept(new RngMeterReading("slayer:"+kind.name(),stats.item,stats.meter,stats.goal,false),stats.meterAt>0&&System.nanoTime()-stats.meterAt<5_000_000_000L);
    }
    static void accept(RngMeterReading reading,boolean live){
        if(scope.isEmpty()||!allowed(reading.meter()))return;
        var prior=book.entries.get(scope+"|"+reading.meter());
        // An unchanged optional mod cache is a baseline, never newer than saved live observations.
        if(!live&&prior!=null&&prior.value>=0)return;
        boolean changed=prior==null||prior.value!=reading.value()||prior.goal!=reading.goal()||!prior.name.equals(reading.name())||prior.estimated!=reading.estimated();
        if(book.update(scope,reading,live,settings.range)){if(queue.size()<20)queue.addLast(reading);dirty=true;}
        dirty|=changed;
    }
    static void message(String raw){
        var mc=Minecraft.getInstance();var server=mc.getCurrentServer();
        if(mc.level==null||server==null||!ChatLogic.hypixel(server.ip))return;
        for(String line:raw.split("\\R")){
            String s=SlayerData.clean(line);var p=PROFILE.matcher(s);
            if(p.matches()){
                String next=p.group(1),alreadySwitched="";
                if(!profileName.isEmpty()&&!profileName.equals(next)){
                    String previous=book.aliases.getOrDefault(mc.player.getUUID()+":name:"+profileName,"");
                    if(scope.contains(":api:")&&!previous.isEmpty()&&!scope.equals(previous))alreadySwitched=scope;
                    oldProfileApi=alreadySwitched.isEmpty()&&scope.contains(":api:")?scope:"";
                    scope="";clearAlert();pendingAt=0;
                }
                profileName=next;
                if(!alreadySwitched.isEmpty()){book.alias(mc.player.getUUID()+":name:"+next,alreadySwitched);dirty=true;scope=alreadySwitched;}
                ensureScope();continue;
            }
            if(!settings.enabled||!context())continue;ensureScope();
            // All named meter families share the same selected-item and saved-latch path.
            var selectedTarget=SlayerData.SELECT.matcher(s);
            if(selectedTarget.matches()){
                String key=RngMeterReading.meter(selectedTarget.group(1));
                if(key!=null&&!scope.isEmpty()&&allowed(key)){
                    var e=book.entry(scope,key);String name=selectedTarget.group(2);long goal=RngMeterGoals.goal(key,"",name);
                    if(e.item.equals(RngMilestoneState.itemKey(name))&&goal<=0)goal=e.goal;
                    if(key.startsWith("slayer:"))activeSlayer=SlayerData.Kind.find(selectedTarget.group(1));
                    if(e.value>=0)accept(new RngMeterReading(key,name,e.value,goal,e.estimated),true);else{e.name=name;e.item=RngMilestoneState.itemKey(name);e.goal=goal;dirty=true;}
                }
                continue;
            }
            var resetTarget=SlayerData.RESET.matcher(s);
            if(resetTarget.matches()){
                String key=RngMeterReading.meter(resetTarget.group(1));
                if(key!=null&&!scope.isEmpty()&&allowed(key)){var e=book.entry(scope,key);e.name="";e.item="";e.goal=-1;dirty=true;}
                continue;
            }
            var namedProgress=RngMeterReading.namedProgress(s);
            if(namedProgress!=null){
                if(!scope.isEmpty()&&allowed(namedProgress.meter())){var e=book.entry(scope,namedProgress.meter());accept(new RngMeterReading(namedProgress.meter(),e.name,namedProgress.value(),e.goal,false),true);}
                continue;
            }
            if(settings.slayers&&!scope.isEmpty()){
                var current=SlayerContext.get().kind();if(current!=null)activeSlayer=current;
                var level=SlayerData.LEVEL.matcher(s);if(level.matches())activeSlayer=SlayerData.Kind.find(level.group(1));
                var meter=SlayerData.METER.matcher(s);
                if(meter.matches()&&activeSlayer!=null){
                    String key="slayer:"+activeSlayer.name();var e=book.entry(scope,key);
                    long value=RngMeterReading.amount(meter.group(1));if(value>=0)accept(new RngMeterReading(key,e.name,value,e.goal,false),true);continue;
                }
            }
            if(START.matcher(s).matches()){resultSeen=false;pendingAt=0;continue;}
            if(!settings.dungeons||scope.isEmpty())continue;
            var drop=DROP.matcher(s);
            if(drop.matches()&&!floor.isEmpty()){
                String key="dungeon:"+floor;var e=book.entry(scope,key);
                if(e.item.equals(RngMilestoneState.itemKey(drop.group(1)))){book.reset(scope,key);pendingAt=0;dirty=true;}continue;
            }
            var team=TEAM.matcher(s);
            if(team.matches()&&floor.isEmpty())floor=RngMeterReading.floor(SlayerContext.get().lines());
            if(team.matches()&&!resultSeen&&!floor.isEmpty()){
                long parsed=RngMeterReading.amount(team.group(1));if(parsed<0||parsed>400)continue;
                resultSeen=true;long gain=RngMilestoneState.runGain((int)parsed,team.group(2));
                if(gain>0){pendingAt=System.nanoTime();pendingGain=gain;pendingFloor=floor;pendingScope=scope;}
            }
        }
    }
    private static void commitRun(){
        if(pendingAt==0)return;pendingAt=0;
        if(!scope.equals(pendingScope))return;
        var e=book.entries.get(scope+"|dungeon:"+pendingFloor);
        // Never assume zero for an unseen meter or a completed full meter with an unknown reset.
        if(e!=null&&e.value>=0&&(e.goal<=0||e.value<e.goal))accept(new RngMeterReading("dungeon:"+pendingFloor,e.name,e.value+pendingGain,e.goal,true),true);
    }
    private static void tick(Minecraft mc){
        if(mc.level!=world){commitRun();world=mc.level;floor="";activeSlayer=null;resultSeen=false;clearAlert();}
        long now=System.nanoTime();
        if(pendingAt>0&&now-pendingAt>=1_000_000_000L)commitRun();
        if(dirty&&(saveAt==0||now-saveAt>3_000_000_000L)){saveAt=now;flush();}
        if(!settings.enabled||mc.player==null||mc.level==null||!context()){if(!preview)clearAlert();return;}
        ensureScope();
        if(++ticks%10==0){String found=RngMeterReading.floor(SlayerContext.get().lines());if(!found.isEmpty())floor=found;readMenu(mc);}
        if(showing==null&&!queue.isEmpty())show(queue.removeFirst(),false);
        else if(showing!=null&&now-alertAt>(settings.seconds+.15)*1e9){showing=null;if(!queue.isEmpty())show(queue.removeFirst(),false);}
    }
    private static void readMenu(Minecraft mc){
        if(!(mc.gui.screen() instanceof AbstractContainerScreen<?> screen))return;
        String title=screen.getTitle().getString();if(!RngMeterReading.isMenu(title))return;
        var items=new ArrayList<RngMeterReading.Item>();int count=Math.min(90,Math.max(0,screen.getMenu().slots.size()-36));
        for(int i=0;i<count;i++){
            var stack=screen.getMenu().slots.get(i).getItem();var lore=stack.get(DataComponents.LORE);var custom=stack.get(DataComponents.CUSTOM_DATA);
            items.add(new RngMeterReading.Item(stack.getHoverName().getString(),custom==null?"":custom.copyTag().getStringOr("id",""),lore==null?List.of():lore.lines().stream().map(Component::getString).toList()));
        }
        for(var reading:RngMeterReading.menu(title,items))accept(reading,true);
    }
    private static void show(RngMeterReading reading,boolean sample){showing=reading;preview=sample;alertAt=System.nanoTime();if(settings.sound)RngMilestoneSound.play(settings.volume,settings.independent);}
    static void preview(){show(new RngMeterReading("dungeon:M7","Necron's Handle",settings.range.sample(1_000_000),1_000_000,false),true);}
    static void clearAlert(){boolean hadAlert=showing!=null||preview||!queue.isEmpty();showing=null;preview=false;queue.clear();if(hadAlert)RngMilestoneSound.stop();}
    static double alpha(long now){if(showing==null||now<alertAt)return 0;double t=(now-alertAt)/1e9;return t>=settings.seconds?0:Math.min(1,Math.min(t/.06,(settings.seconds-t)/.25));}
    private static void draw(GuiGraphicsExtractor g){
        double a=alpha(System.nanoTime());if(a<.01||!settings.enabled&&!preview)return;
        if(!preview&&!context())return;
        int w=g.guiWidth(),h=g.guiHeight(),opacity=(int)Math.round(a*255)<<24;g.nextStratum();
        g.fill(0,0,w,h,((int)(210*a)<<24)|0x080A12);
        double imageScale=Math.min(w/698d,h/529d);int iw=(int)Math.ceil(698*imageScale),ih=(int)Math.ceil(529*imageScale);
        if(settings.image){
            g.blit(RenderPipelines.GUI_TEXTURED,CAT,(w-iw)/2,(h-ih)/2,0,0,iw,ih,698,529,698,529,opacity|0xFFFFFF);
        }
        // The original meme's face is left of centre. Anchor above its forehead, not screen centre.
        int cx=settings.image?(int)((w-iw)/2+iw*.34):w/2,by=settings.image?(int)((h-ih)/2+ih*.14):(int)(h*.14);
        String title=RngMeterReading.SWITCH_OFF_TITLE,sub=showing.alertDetail();
        var font=TitleFonts.font();var heading=Component.literal(title).withStyle(net.minecraft.ChatFormatting.BOLD);int available=Math.max(16,2*Math.min(cx-8,w-8-cx));double scale=Math.max(.1,Math.min(2.4,available/(double)Math.max(1,font.width(heading))));var pose=g.pose();pose.pushMatrix();
        try{pose.translate(cx,by);pose.scale((float)scale,(float)scale);g.text(font,heading,-font.width(heading)/2,0,opacity|0xA2EDB0,true);}finally{pose.popMatrix();}
        sub=DmUi.fit(sub,available);g.text(font,sub,cx-font.width(sub)/2,Math.min(h-10,by+(int)Math.ceil(scale*12)),opacity|0xFFFFFF,true);
    }
    static void initialize(){
        try{if(Files.exists(CONFIG)){var loaded=JSON.fromJson(Files.readString(CONFIG),Settings.class);if(loaded!=null)settings=loaded;}}catch(Exception ignored){}settings.sanitize();
        try{if(Files.isRegularFile(DATA)&&Files.size(DATA)<1_000_000){var loaded=JSON.fromJson(Files.readString(DATA),RngMilestoneState.class);if(loaded!=null&&loaded.entries!=null&&loaded.aliases!=null&&loaded.entries.size()<=2000&&loaded.aliases.size()<=500){loaded.entries.entrySet().removeIf(e->e.getKey()==null||e.getValue()==null||e.getValue().item==null||e.getValue().name==null);loaded.aliases.entrySet().removeIf(e->e.getKey()==null||e.getValue()==null);book=loaded;}}}catch(Exception ignored){}
        ClientTickEvents.END_CLIENT_TICK.register(RngMilestoneAlerts::tick);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("spotify_dm","rng70"),(g,d)->{if(Minecraft.getInstance().gui.screen()==null)draw(g);});
        ScreenEvents.AFTER_INIT.register((mc,screen,w,h)->ScreenEvents.afterExtract(screen).register((s,g,mx,my,delta)->draw(g)));
        ClientPlayConnectionEvents.DISCONNECT.register((handler,mc)->{commitRun();scope="";profileName="";floor="";oldProfileApi="";activeSlayer=null;clearAlert();});
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc->{commitRun();flush();disk.shutdown();try{disk.awaitTermination(1,TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}RngMilestoneSound.close();});
    }
    private static void write(Path path,String json){try{Files.createDirectories(path.getParent());Path tmp=path.resolveSibling(path.getFileName()+".tmp");Files.writeString(tmp,json);Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(Exception e){System.getLogger("DM RNG").log(System.Logger.Level.WARNING,"Could not save "+path.getFileName());}}
    private static void flush(){if(!dirty||disk.isShutdown())return;dirty=false;String json=JSON.toJson(book);disk.execute(()->write(DATA,json));}
    private static void saveSettings(){settings.sanitize();String json=JSON.toJson(settings);if(!disk.isShutdown())disk.execute(()->write(CONFIG,json));}
    static void open(){var draft=new double[]{settings.minPercent,settings.maxPercent,settings.crossingTolerance};FormPage.open("RNG goal","Reminds you to turn off your selected meter at your chosen cutoff.",DmHome.Category.SLAYER,RngMilestoneAlerts::enabled,RngMilestoneAlerts::toggle,(p,w,i)->{
        w.note("When your selected item reaches this progress range, DM reminds you: TURN OFF RNG METER. Works for any observed RNG meter and selected item; you change the selection yourself.");
        w.header("Switch-off reminder range");
        w.slider("Minimum progress",0,100,.1,()->draft[0],v->{draft[0]=v;draft[1]=Math.max(v,draft[1]);},v->String.format(Locale.ROOT,"%.1f%%",v));
        w.slider("Maximum progress",0,100,.1,()->draft[1],v->{draft[1]=v;draft[0]=Math.min(v,draft[0]);},v->String.format(Locale.ROOT,"%.1f%%",v));
        w.slider("Crossing tolerance",0,5,.1,()->draft[2],v->draft[2]=v,v->String.format(Locale.ROOT,"+%.1f percentage points",v));
        w.button("Apply range",DmUi.Kind.PRIMARY,()->{settings.minPercent=draft[0];settings.maxPercent=draft[1];settings.crossingTolerance=draft[2];clearAlert();saveSettings();});
        w.note("Range edits take effect after Apply range. Set tolerance to 0 for a strict range. A nonzero tolerance also catches a small measured crossing above the range; it never catches up on an initial reading above it.");
        w.header("Alert");
        w.toggle("Slayer meters",null,()->settings.slayers,()->{settings.slayers=!settings.slayers;clearAlert();saveSettings();});
        w.toggle("Dungeon meters",null,()->settings.dungeons,()->{settings.dungeons=!settings.dungeons;clearAlert();saveSettings();});
        w.toggle("Other RNG meters","Experiments, Nucleus, Frozen Corpses and other named meters.",()->settings.otherMeters,()->{settings.otherMeters=!settings.otherMeters;clearAlert();saveSettings();});
        w.toggle("Fullscreen meme image","Existing surprised-cat meme; also draws over open menus.",()->settings.image,()->{settings.image=!settings.image;saveSettings();});
        w.slider("Alert duration",.5,5,.05,()->settings.seconds,v->{settings.seconds=v;saveSettings();},v->String.format(Locale.ROOT,"%.2fs",v));
        w.toggle("Boom sound",null,()->settings.sound,()->{settings.sound=!settings.sound;if(!settings.sound)RngMilestoneSound.stop();saveSettings();});
        w.toggle("Independent sound volume","Audible with Minecraft quiet. Respects system volume and mute.",()->settings.independent,()->{settings.independent=!settings.independent;RngMilestoneSound.stop();saveSettings();});
        w.slider("Boom volume",0,1,.01,()->settings.volume,v->{settings.volume=v;if(v<=0)RngMilestoneSound.stop();saveSettings();},v->Math.round(v*100)+"%");
        w.button("Preview switch-off reminder",DmUi.Kind.PRIMARY,RngMilestoneAlerts::preview);
        w.link("Full-meter progress & ETA","Optional Slayer estimates to 100%.",null,SlayerGoalTools::openProgress);
        w.header("Tracking");
        int count=0;for(var entry:book.entries.entrySet())if(entry.getKey().startsWith(scope+"|")&&!scope.isEmpty()&&entry.getValue().goal>0&&!entry.getValue().name.isEmpty()){
            var e=entry.getValue();String meter=entry.getKey().substring(scope.length()+1);w.note(meter+" · "+e.name+" · "+(e.estimated?"~":"")+String.format(Locale.ROOT,"%.2f%%",100d*e.value/e.goal)+(e.alerted!=null&&e.alerted.contains(e.item)?" · already alerted":""));if(++count>=20)break;
        }
        if(count==0)w.note("No selected meters synced yet. Reads selected items and XP from RNG menus you normally open and named server updates. No automatic menu opening.");
        i.note("Triggers once per selected item and meter cycle in the chosen range. A confirmed progress reset roughly 10 percentage points below the minimum re-arms it. Changing this range or switching items away and back does not replay an alert already shown. Explicit drops/resets also re-arm it.");
        i.note("Any named RNG meter is allowed. Unknown selections need one observed target/XP reading. Additional families sync from their menus and named server totals; DM does not guess hidden XP, rewards or boosts.");
        i.note("Dungeon totals need one observed starting reading, then gain score after completed S/S+ runs. ~ means locally tracked/rounded, not a new server reading. Fresh menu values correct the total. Progress/latches survive restarts and are separated by profile.");
        i.note("No clicks, menu opening, selection changes or gameplay actions are automated. The image does not intercept clicks.");
    });}
}
