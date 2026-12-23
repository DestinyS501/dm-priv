package dev.dm.spotify;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.nio.file.*;
import java.util.List;

/** RNG cutoff reminder entry point, with the existing full-meter estimates available separately. */
final class SlayerGoalTools {
    private static final Path FILE=FabricLoader.getInstance().getConfigDir().resolve("dm-goals.json");
    private static final Gson JSON=new Gson();
    private static final class Settings {boolean readyNotice=false;}
    private static Settings settings=new Settings();
    private static String scope="";
    private static final SlayerGoalNotice notices=new SlayerGoalNotice();
    static void worldChanged(){scope="";notices.clear();}
    static void profile(String next){if(!next.equals(scope)){scope=next;notices.clear();}}
    static void goal(SlayerData.Kind kind,SlayerData.Stats stats){
        boolean crossed=notices.update(kind,stats.item,stats.goalKnown?stats.goal:-1,stats.meter);
        if(crossed&&settings.readyNotice&&stats.rate.recentKill(System.nanoTime()))DmChat.send(kind.label+" RNG meter ready: "+stats.item+". Your selected meter reached 100%.");
    }
    static void initialize(){
        Path legacy=FILE.resolveSibling("dm-notebook.json");
        try{
            Path input=Files.exists(FILE)?FILE:legacy;
            if(Files.exists(input)){var loaded=JSON.fromJson(Files.readString(input),Settings.class);if(loaded!=null)settings=loaded;if(input.equals(legacy))save();}
        }catch(Exception ignored){}
    }
    static boolean noticeEnabled(){return settings.readyNotice;}
    private static FormPage activePage;
    static boolean pageOpen(){return activePage!=null&&Minecraft.getInstance().gui.screen()==activePage;}
    static void open(){RngMilestoneAlerts.open();}
    static void openProgress(){DmStudio.show(()->activePage=page());}
    private static void save(){try{Files.createDirectories(FILE.getParent());var tmp=FILE.resolveSibling("dm-goals.json.tmp");Files.writeString(tmp,JSON.toJson(settings));Files.move(tmp,FILE,StandardCopyOption.REPLACE_EXISTING);}catch(Exception e){DmChat.send("Could not save RNG goal preferences.");}}
    private static FormPage page(){
        List<String>[] lines=new List[]{SlayerHud.goalReport()};
        return new FormPage("Full-meter progress","Remaining XP, bosses and ETA to a full 100% meter.",DmHome.Category.SLAYER,(p,w,i)->{
            w.header("Current meter");
            w.custom(Math.max(1,lines[0].size())*14+6,(g,x,y,width,mx,my)->{
                var current=lines[0];
                DmUi.round(g,x,y,width,current.size()*14+4,DmUi.PANEL);
                for(int k=0;k<current.size();k++)DmUi.text(g,DmUi.fit(current.get(k),width-16),x+8,y+5+k*14,k==0?DmUi.PINK:DmUi.TEXT);
            });
            i.header("Notice");
            i.toggle("100% meter notice","Optional full-meter notice; separate from your cutoff reminder.",()->settings.readyNotice,()->{settings.readyNotice=!settings.readyNotice;save();});
            i.gap(4);
            i.note("DM reads your RNG Meter selection; it never changes it. Estimates use RNG XP observed per completed boss.");
        }).ticker(p->{var next=SlayerHud.goalReport();if(next.size()!=lines[0].size()){lines[0]=next;p.refresh();}else lines[0]=next;});
    }
}
