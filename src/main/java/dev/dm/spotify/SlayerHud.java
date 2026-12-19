package dev.dm.spotify;

import com.google.gson.Gson;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import java.nio.file.*;
import java.util.*;

/** Background-free Slayer progress, independent display filtering and an in-game editor. */
public final class SlayerHud {
    private static final Path FILE=FabricLoader.getInstance().getConfigDir().resolve("dm-slayer.json");
    private static final Gson JSON=new Gson();
    private static final int CYAN=0xFF69DCEC,GREEN=0xFF91E9B0,WHITE=0xFFEAF3F6,MUTED=0xFFB2BFCF;
    private record Settings(boolean chat,boolean hud,double x,double y,double scale) {}
    private static Settings settings=new Settings(false,false,0.025,0.35,1);
    private static SlayerData data=new SlayerData();
    private static final SlayerBridge bridge=new SlayerBridge();
    private static final Map<SlayerData.Kind,Long> externalMeters=new EnumMap<>(SlayerData.Kind.class);
    private static final Map<SlayerData.Kind,SlayerBridge.Target> externalTargets=new EnumMap<>(SlayerData.Kind.class);
    private static Object world;
    private static String scope="";
    private static boolean skyblock,quest;
    private static long recent;
    private static int ticks;
    private static String plain(String s){return SlayerData.clean(s);}
    private static boolean hypixel(){
        var server=Minecraft.getInstance().getCurrentServer();
        return server!=null&&ChatLogic.hypixel(server.ip);
    }
    public static boolean hide(String text){
        if(!settings.chat||!SlayerData.hiddenLine(text)||!hypixel())return false;
        scanLocation();return skyblock;
    }
    private static boolean trackingStats(){
        return settings.hud||RngMilestoneAlerts.enabled()||SlayerGoalTools.noticeEnabled()||SlayerGoalTools.pageOpen();
    }
    private static boolean tracking(){
        return trackingStats()||SlayerSpawnTitle.enabled()||SlayerSpawnMarker.enabled();
    }
    public static void observe(String text){
        if(!tracking())return;
        if(!hypixel()||Minecraft.getInstance().level==null)return;
        syncWorld(Minecraft.getInstance());
        // The scoreboard can arrive after the first server message on an island transfer.
        scanLocation();
        if(!skyblock)return;
        SlayerSpawnTitle.observe(text);
        SlayerSpawnMarker.chat(text);
        if(!trackingStats())return;
        String s=plain(text);
        try{
            data.observe(s,System.nanoTime());
            if(s.lines().map(SlayerData::clean).anyMatch(line->SlayerData.LEVEL.matcher(line).matches()||SlayerData.METER.matcher(line).matches()))recent=System.nanoTime();
            if(data.current!=null){var v=data.stats(data.current);if(v.goalKnown&&!v.item.isEmpty()&&v.goal<0)SlayerGoals.select(data,data.current,"",v.item,-1);}
        }catch(NumberFormatException ignored){}
    }
    private static void scanLocation(){
        var context=SlayerContext.get();skyblock=context.skyblock();quest=context.quest();
        if(context.kind()!=null)data.current=context.kind();
    }
    private static void syncWorld(Minecraft mc){
        if(world!=mc.level){
            SlayerGoalTools.worldChanged();
            world=mc.level;data.current=null;data.resetRates();recent=0;skyblock=quest=false;
            if(world==null){data=new SlayerData();scope="";externalMeters.clear();externalTargets.clear();}
        }
    }
    private static void tick(Minecraft mc){
        syncWorld(mc);
        if(!tracking()||++ticks%10!=0||mc.level==null||mc.player==null||!hypixel())return;
        scanLocation();if(!skyblock)return;
        var snapshot=bridge.snapshot();
        if(!snapshot.scope().isEmpty()){
            String next=mc.player.getUUID()+":"+snapshot.scope();
            SlayerGoalTools.profile(next);
            RngMilestoneAlerts.profile(next);
            if(!scope.equals(next)){
                // The first bridge sync can follow a completion message; preserve that first observation.
                if(!scope.isEmpty()){data=new SlayerData();recent=0;SlayerSpawnTitle.clear();}
                scope=next;externalMeters.clear();externalTargets.clear();
            }
            long now=System.nanoTime();
            for(var e:snapshot.entries().entrySet()){
                var kind=e.getKey();var entry=e.getValue();var v=data.stats(kind);
                if(entry.xp()!=0||v.level<=0)data.updateXp(kind,entry.xp(),now);
                Long previous=externalMeters.put(kind,entry.meter());
                if(entry.meter()>=0&&(v.meter<0||previous!=null&&previous.longValue()!=entry.meter())){v.meter=entry.meter();if(previous!=null)v.meterAt=now;}
            }
            for(var e:snapshot.targets().entrySet()){
                var kind=e.getKey();var target=e.getValue();var v=data.stats(kind);
                var previous=externalTargets.put(kind,target);
                // A changed SH cache is useful; its unchanged cache must not undo a new menu/chat selection.
                if(!v.goalKnown||previous!=null&&(!previous.id().equals(target.id())||previous.goal()!=target.goal())){
                    if(target.id().isEmpty()){if(previous!=null&&!previous.id().isEmpty()){v.item="";v.goal=-1;v.goalKnown=true;}}
                    else SlayerGoals.select(data,kind,target.id(),target.id(),target.goal());
                }
                if(v.meter<0&&target.meter()>=0)v.meter=target.meter();
            }
        }
        if(!trackingStats())return;
        if(quest&&snapshot.active()!=null)data.current=snapshot.active();
        readMenu(mc);
        for(var e:data.values.entrySet()){SlayerGoalTools.goal(e.getKey(),e.getValue());RngMilestoneAlerts.slayer(e.getKey(),e.getValue());}
    }
    private static void readMenu(Minecraft mc){
        if(!(mc.gui.screen() instanceof AbstractContainerScreen<?> screen))return;
        String title=plain(screen.getTitle().getString());
        if(!title.equals("Slayer")&&!title.endsWith(" RNG Meter"))return;
        var items=new ArrayList<SlayerMenu.Item>();
        // Exclude the player's inventory from selected-item detection.
        int count=Math.max(0,screen.getMenu().slots.size()-36);
        for(int i=0;i<count;i++){
            var stack=screen.getMenu().slots.get(i).getItem();
            var lore=stack.get(DataComponents.LORE);var custom=stack.get(DataComponents.CUSTOM_DATA);
            items.add(new SlayerMenu.Item(plain(stack.getHoverName().getString()),custom==null?"":custom.copyTag().getStringOr("id",""),
                lore==null?List.of():lore.lines().stream().map(c->plain(c.getString())).toList()));
        }
        var selection=SlayerMenu.read(title,items);
        if(selection!=null){
            data.current=selection.kind();recent=System.nanoTime();
            SlayerGoals.select(data,selection.kind(),selection.id(),selection.name(),-1);
        }
    }
    static void initialize(){
        try{
            if(Files.exists(FILE)){
                var v=JSON.fromJson(Files.readString(FILE),Settings.class);
                if(v!=null&&Double.isFinite(v.x)&&Double.isFinite(v.y)&&Double.isFinite(v.scale))
                    settings=new Settings(v.chat,v.hud,clamp(v.x,0,1),clamp(v.y,0,1),clamp(v.scale,0.5,3));
            }
        }catch(Exception ignored){}
        ClientTickEvents.END_CLIENT_TICK.register(SlayerHud::tick);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("spotify_dm","slayer"),(g,d)->{
            var mc=Minecraft.getInstance();
            if(!settings.hud||!skyblock||mc.player==null||mc.level==null||mc.gui.hud.isHidden()||mc.gui.screen()!=null||data.current==null)return;
            if(!quest&&(recent==0||System.nanoTime()-recent>30_000_000_000L))return;
            draw(g,data.current,data.stats(data.current));
        });
    }
    static boolean hudEnabled(){return settings.hud;}
    static void toggleHud(){setHud(!settings.hud);}
    static boolean chatFilter(){return settings.chat;}
    static void toggleChatFilter(){setChat(!settings.chat);}
    private static SlayerData.Stats previewExample;
    /** Current Slayer columns, or the editor's example, at the saved position, for the DM menu preview. */
    static void preview(GuiGraphicsExtractor g){
        if(data.current!=null){draw(g,data.current,data.stats(data.current));return;}
        if(previewExample==null){var e=new SlayerData.Stats();e.goalKnown=true;e.item="Warden Heart";e.goal=2_500_000;e.meter=1_025_000;e.xp=7_830_500;previewExample=e;}
        draw(g,SlayerData.Kind.ZOMBIE,previewExample);
    }
    static void openEditor(){HudStudio.open(model(),DmHome.Category.SLAYER);}
    static List<String> goalReport(){
        if(data.current==null)return List.of("Start a Slayer quest to choose the active meter.","Open its RNG Meter menu to sync your selected item.");
        var kind=data.current;var stats=data.stats(kind);long now=System.nanoTime();
        if(!stats.goalKnown||stats.item.isEmpty()||stats.goal<=0)return List.of(kind.label+" RNG meter","Open the RNG Meter menu and select an item.","DM reads your selection without changing it.");
        if(stats.meter<0)return List.of(kind.label+" · "+stats.item,"Waiting for an RNG XP reading.");
        double bosses=stats.rate.bossesRemaining(stats.meter,stats.goal,now),eta=stats.rate.etaSeconds(stats.meter,stats.goal,now);
        return List.of(kind.label+" · "+stats.item,String.format(Locale.ROOT,"Progress: %.1f%%",100*SlayerData.ratio(stats.meter,stats.goal)),
            "Remaining meter XP: "+number(Math.max(0,stats.goal-stats.meter)),
            "Estimated bosses left: "+(Double.isFinite(bosses)?"~"+number((long)bosses):"Collecting"),
            "Meter ETA: "+(stats.rate.paused(now)?"Waiting for more kills":SlayerRate.duration(eta)),
            "Uses observed RNG XP per completed boss.","At least 3 readings are needed; drops can happen earlier.");
    }
    private static void setChat(boolean enabled){
        settings=new Settings(enabled,settings.hud,settings.x,settings.y,settings.scale);save();
        var mc=Minecraft.getInstance();if(mc.gui!=null)mc.gui.hud.getChat().rescaleChat();
    }
    private static void setHud(boolean enabled){settings=new Settings(settings.chat,enabled,settings.x,settings.y,settings.scale);save();}
    private static void save(){
        try{
            Files.createDirectories(FILE.getParent());Path tmp=FILE.resolveSibling("dm-slayer.json.tmp");
            Files.writeString(tmp,JSON.toJson(settings));Files.move(tmp,FILE,StandardCopyOption.REPLACE_EXISTING);
        }catch(Exception ignored){DmChat.send("Could not save Slayer HUD settings.");}
    }
    private static double clamp(double n,double min,double max){return Math.max(min,Math.min(max,n));}
    private static double scale(){return settings.scale;}
    private static String percent(){return String.format(Locale.US,"%.1f",scale()*100).replaceAll("\\.0$","");}
    private static String number(long n){return String.format(Locale.US,"%,d",n);}
    private static String fit(String text,int width){
        var font=Minecraft.getInstance().font;
        if(font.width(text)<=width)return text;
        int end=text.length();
        while(end>0&&font.width(text.substring(0,end)+"…")>width)end=text.offsetByCodePoints(end,-1);
        return text.substring(0,end)+"…";
    }
    private static String compact(long value){
        long divisor;String suffix;
        if(value>=1_000_000_000){divisor=1_000_000_000;suffix="B";}
        else if(value>=1_000_000){divisor=1_000_000;suffix="M";}
        else if(value>=1_000){divisor=1_000;suffix="K";}
        else return number(value);
        return String.format(Locale.US,"%.2f",(double)value/divisor).replaceAll("\\.?0+$","")+suffix;
    }
    /** One text cell: x offset, row y, text, colour. */
    private record Cell(int x,int y,String text,int color) {}
    private record View(List<Cell> cells,boolean bar,double progress,int barY,int width,int height) {}
    private static View renderedView;
    private static SlayerData.Stats renderedStats;
    private static SlayerData.Kind renderedKind;
    private static long viewUntil;
    private static int renderedWidth;
    private static double renderedScale;
    private static View renderView(SlayerData.Kind kind,SlayerData.Stats stats){
        long now=System.nanoTime();int width=Minecraft.getInstance().getWindow().getGuiScaledWidth();
        if(renderedView==null||renderedStats!=stats||renderedKind!=kind||now>=viewUntil||width!=renderedWidth||scale()!=renderedScale){
            renderedView=view(kind,stats);renderedStats=stats;renderedKind=kind;renderedWidth=width;renderedScale=scale();viewUntil=now+100_000_000L;
        }
        return renderedView;
    }
    private static final int GOLD=0xFFF5C76B,FAINT=0xFF7D8899;
    /** Kill timing for the HUD: the live tier's times, or an example in the editor. */
    private static SlayerTimer.Times timesFor(SlayerData.Kind kind,int[] tierOut){
        int tier=0;
        try{var q=SlayerContext.get();if(q.kind()==kind)tier=q.tier();}catch(RuntimeException ignored){}
        String b=SlayerTimer.bucket();
        if(tier==0&&b.startsWith(kind.boss+" "))tier=SkyText.roman(b.substring(kind.boss.length()+1));
        tierOut[0]=tier;
        var t=tier>0?SlayerTimer.peek(kind.boss+" "+SkyText.toRoman(tier)):null;
        if(t==null&&data.current==null){
            var e=new SlayerTimer.Times();e.kills=42;e.lastKill=18_200;e.best=15_000;e.lastQuest=52_000;
            for(long k:new long[]{24_000,21_500,18_200})e.kills20.add(k);for(long k:new long[]{58_000,55_000,52_000})e.quests20.add(k);
            tierOut[0]=tierOut[0]==0?5:tierOut[0];return e;
        }
        return t;
    }
    private static View view(SlayerData.Kind kind,SlayerData.Stats v){
        boolean bar=v.goalKnown&&!v.item.isEmpty()&&v.goal>0;
        long now=System.nanoTime();
        int available=Math.max(30,(int)((Minecraft.getInstance().getWindow().getGuiScaledWidth()-16)/scale()));
        int width=Math.min(200,available),col=width/3;
        var cells=new ArrayList<Cell>();
        int[] tier=new int[1];var t=timesFor(kind,tier);
        // Title: boss and tier, session kills; right: slayer XP (with the last gain).
        String title=(kind.boss+(tier[0]>0?" "+SkyText.toRoman(tier[0]):"")).toUpperCase(Locale.ROOT);
        String kills=t!=null&&t.kills>0?" · "+number(t.kills):"";
        String delta=v.delta>0&&now-v.deltaAt<4_000_000_000L?"+"+compact(v.delta)+" ":"";
        String xp=v.xp>=0?compact(v.xp)+" XP":v.toNext>=0?compact(v.toNext)+" to next":"";
        int xpWidth=Minecraft.getInstance().font.width(delta+xp);
        cells.add(new Cell(0,0,fit(title+kills,Math.max(0,width-xpWidth-6)),CYAN));
        if(!delta.isEmpty())cells.add(new Cell(width-xpWidth,0,delta,GREEN));
        cells.add(new Cell(width-Minecraft.getInstance().font.width(xp),0,xp,MUTED));
        // Kill times: spawn to kill.
        double avg=t==null?-1:t.avgKill();long last=t==null?-1:t.lastKill,best=t==null?-1:t.best;
        String[] l1={"KILL","AVG KILL","BEST"},v1={SlayerTimer.seconds(last),SlayerTimer.seconds(avg),SlayerTimer.seconds(best)};
        int[] c1={last>0&&avg>0&&last<=avg?GREEN:WHITE,WHITE,GOLD};
        // Pace.
        double pace=v.rate.killsPerHour(now);
        double avgQuest=t==null?-1:t.avgQuest();
        String perHour=Double.isFinite(pace)?number(Math.round(pace)):avgQuest>0?"~"+number(Math.round(3_600_000/avgQuest)):"—";
        long xpPerKill=v.delta>0?v.delta:0;
        double bosses=Double.isFinite(pace)?pace:avgQuest>0?3_600_000/avgQuest:Double.NaN;
        String xpHour=xpPerKill>0&&Double.isFinite(bosses)?compact(Math.round(xpPerKill*bosses)):"—";
        String[] l2={"QUEST","BOSSES/H","XP/H"},v2={SlayerTimer.seconds(avgQuest),perHour,xpHour};
        for(int i=0;i<3;i++){
            cells.add(new Cell(i*col,13,fit(l1[i],col-5),FAINT));cells.add(new Cell(i*col,23,fit(v1[i],col-5),c1[i]));
            cells.add(new Cell(i*col,36,fit(l2[i],col-5),FAINT));cells.add(new Cell(i*col,46,fit(v2[i],col-5),WHITE));
        }
        // RNG meter.
        String target=v.item.isEmpty()?"RNG meter":v.item;
        double seconds=v.rate.etaSeconds(v.meter,v.goal,now);
        String eta=!bar?"":v.meter<0?"":seconds==0?" · ready":v.rate.paused(now)?"":" · "+SlayerRate.duration(seconds);
        String progress=v.meter<0?"Syncing":bar?String.format(Locale.US,"%.1f%%",100*SlayerData.ratio(v.meter,v.goal))+eta
            :v.item.isEmpty()?compact(v.meter)+" XP stored":compact(v.meter)+" XP";
        progress=fit(progress,Math.max(0,width/2));
        cells.add(new Cell(width-Minecraft.getInstance().font.width(progress),59,progress,WHITE));
        cells.add(new Cell(0,59,fit(target,Math.max(0,width-Minecraft.getInstance().font.width(progress)-8)),v.item.isEmpty()?MUTED:GOLD));
        return new View(List.copyOf(cells),bar,SlayerData.ratio(v.meter,v.goal),71,width,bar?75:69);
    }
    private static int left(int width,int hudWidth){return (int)clamp(settings.x*width,0,Math.max(0,width-hudWidth*scale()));}
    private static int top(int height,int hudHeight){return (int)clamp(settings.y*height,0,Math.max(0,height-hudHeight*scale()));}
    private static void draw(GuiGraphicsExtractor g,SlayerData.Kind kind,SlayerData.Stats v){
        var view=renderView(kind,v);var font=Minecraft.getInstance().font;var pose=g.pose();
        pose.pushMatrix();pose.translate(left(g.guiWidth(),view.width),top(g.guiHeight(),view.height));pose.scale((float)scale(),(float)scale());
        g.fill(-3,-3,view.width+3,view.height+2,0x66000000);
        g.fill(-3,-3,view.width+3,-2,0x6669DCEC);
        g.fill(-1,10,view.width+1,11,0x33FFFFFF);
        for(var c:view.cells)g.text(font,c.text(),c.x(),c.y(),c.color());
        if(view.bar){
            int y=view.barY;
            g.fill(0,y,view.width,y+3,0xAA273344);
            int filled=(int)Math.round(view.width*view.progress);
            for(int x=0;x<filled;x++){
                double tt=(double)x/Math.max(1,view.width-1);int color=0xFF000000;
                for(int shift:new int[]{16,8,0})color|=(int)Math.round(((CYAN>>shift)&255)*(1-tt)+((GREEN>>shift)&255)*tt)<<shift;
                g.fill(x,y,x+1,y+3,color);
            }
        }
        pose.popMatrix();
    }
    // ---- studio editor ---------------------------------------------------------------------------
    private static SlayerData.Stats editorExample;
    private static SlayerData.Stats example(){
        if(editorExample==null){
            var e=new SlayerData.Stats();e.goalKnown=true;e.item="Warden Heart";e.goal=2_500_000;e.meter=1_025_000;e.xp=7_830_500;
            long now=System.nanoTime();
            for(int i=0;i<3;i++){long time=now-(2-i)*3_000_000_000L;e.rate.kill(time);e.rate.meter(1_021_700+i*1_650,time);}
            editorExample=e;
        }
        return editorExample;
    }
    private static SlayerData.Kind editorKind(){return data.current==null?SlayerData.Kind.ZOMBIE:data.current;}
    private static SlayerData.Stats editorStats(){return data.current==null?example():data.stats(data.current);}
    static HudStudio.Model model(){
        return new HudStudio.Model(){
            public String title(){return "Slayer progress";}
            public String subtitle(){return data.current==null?"Example values · live values appear during a Slayer quest":"Live values · drag on the preview · scroll to resize";}
            public int[] bounds(int w,int h){var v=view(editorKind(),editorStats());return new int[]{left(w,v.width),top(h,v.height),(int)Math.ceil(v.width*scale()),(int)Math.ceil(v.height*scale())};}
            public void moveTo(double l,double t,int w,int h){
                var v=view(editorKind(),editorStats());
                settings=new Settings(settings.chat,settings.hud,clamp(l,0,Math.max(0,w-v.width*scale()))/Math.max(1,w),clamp(t,0,Math.max(0,h-v.height*scale()))/Math.max(1,h),settings.scale);
            }
            public double scale(){return settings.scale;}
            public void scale(double v){settings=new Settings(settings.chat,settings.hud,settings.x,settings.y,clamp(v,0.5,3));}
            public boolean canCenterX(){return false;}
            public boolean centerX(){return false;}
            public void centerX(boolean on,int w,int h){}
            public void reset(){settings=new Settings(settings.chat,settings.hud,0.025,0.35,1);}
            public void draw(GuiGraphicsExtractor g){SlayerHud.draw(g,editorKind(),editorStats());}
            public void save(){SlayerHud.save();}
            public java.util.function.BooleanSupplier enabled(){return SlayerHud::hudEnabled;}
            public Runnable toggle(){return SlayerHud::toggleHud;}
            public void controls(DmStudio.Form f,HudStudio page){
                f.header("Slayer");
                f.toggle("Chat filter","Hides the routine Slayer lines this HUD replaces.",SlayerHud::chatFilter,SlayerHud::toggleChatFilter);
                f.link("Boss title",null,null,()->page.open(()->new HudStudio(SlayerSpawnTitle.model(),page.section)));
                f.link("Highlights",null,null,SlayerVisuals::open);
                f.link("RNG goal",null,null,SlayerGoalTools::open);
            }
        };
    }
}
