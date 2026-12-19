package dev.dm.spotify;

import java.util.List;

/** Personal reminders page inside the DM studio. Text refreshes at 2 Hz; no gameplay HUD. */
final class ReminderScreen {
    private ReminderScreen(){}
    private static String duration="5m",label="Reminder";
    private static boolean valid(String s){try{PersonalTimers.parse(s);return true;}catch(IllegalArgumentException e){return false;}}
    static FormPage page(){
        int[] shown={-1};
        return new FormPage("Personal reminders","Real time · 30s / 5m / 1h30m · up to six at once.",DmHome.Category.GENERAL,(p,w,i)->{
            List<PersonalTimers.Timer> active=GeneralTools.timers();shown[0]=active.size();
            w.header("New reminder");
            w.field("Duration",()->duration,20,ReminderScreen::valid,s->duration=s);
            w.field("Label",()->label,48,s->true,s->label=s);
            w.button(active.size()<6?"Add reminder":"Six reminders running",DmUi.Kind.PRIMARY,()->{if(active.size()<6&&GeneralTools.startTimer(duration,label))p.refresh();});
            w.add(24,null,(x,y,width)->{
                String[] presets={"30s","1m","5m"};var parts=new java.util.ArrayList<net.minecraft.client.gui.components.AbstractWidget>();
                int bw=(width-8)/3;for(int k=0;k<3;k++){String v=presets[k];var b=new DmUi.Button(x+k*(bw+4),y+2,bw,18,v,DmUi.Kind.SECONDARY,()->{GeneralTools.startTimer(v,label);p.refresh();});b.active=active.size()<6;parts.add(b);}
                return new DmStudio.Form.Group(parts);
            },0,true);
            w.header("Running");
            if(active.isEmpty())w.custom(16,(g,x,y,width,mx,my)->DmUi.text(g,"No reminders running.",x,y+3,DmUi.OK));
            for(var timer:active){
                w.add(22,(g,x,y,width,mx,my)->{
                    DmUi.round(g,x,y,width,20,DmUi.RAISED);
                    String time=PersonalTimers.remaining(timer,System.nanoTime());
                    DmUi.text(g,DmUi.fit(timer.label(),width-90),x+8,y+6,DmUi.TEXT);
                    DmUi.text(g,time,x+width-30-DmUi.font().width(time),y+6,DmUi.PINK);
                },(x,y,width)->DmUi.Button.icon(x+width-22,y+2,18,16,"✕","Cancel reminder",DmUi.Kind.GHOST,()->{GeneralTools.cancel(timer.id());p.refresh();}),0,true);
            }
            i.header("How it works");
            i.note("Reminders use real time, keep running across menus and worlds, and reset when Minecraft closes. A short notification appears when one is ready.");
        }).ticker(p->{if(GeneralTools.timers().size()!=shown[0])p.refresh();});
    }
}
