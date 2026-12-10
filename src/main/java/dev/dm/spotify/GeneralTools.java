package dev.dm.spotify;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.network.chat.Component;
import java.util.List;

/** Manual reminders and local coordinate copying; no inventory or world tracking. */
final class GeneralTools {
    private static final PersonalTimers timers=new PersonalTimers();
    private static final SystemToast.SystemToastId REMINDER=new SystemToast.SystemToastId(5000);
    static List<PersonalTimers.Timer> timers(){return timers.active();}
    static void open(){DmStudio.show(ReminderScreen::page);}
    static boolean startTimer(String duration,String label){
        try{var timer=timers.add(duration,label,System.nanoTime());DmChat.send("Reminder set: "+timer.label()+" · "+PersonalTimers.remaining(timer,System.nanoTime())+" (real time).");return true;}
        catch(IllegalArgumentException e){DmChat.send(e.getMessage());return false;}
    }
    static void cancel(long id){timers.cancel(id);}
    static void copyCoordinates(){
        var mc=Minecraft.getInstance();if(mc.player==null)return;
        var pos=mc.player.blockPosition();String coordinates=pos.getX()+" "+pos.getY()+" "+pos.getZ();
        mc.keyboardHandler.setClipboard(coordinates);DmChat.send("Copied coordinates: "+coordinates);
    }
    static void initialize(){
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            var done=timers.expired(System.nanoTime());
            if(!done.isEmpty()){
                String text=done.size()==1?done.getFirst().label():done.size()+" reminders: "+ChatLogic.limit(String.join(", ",done.stream().map(PersonalTimers.Timer::label).toList()),100);
                SystemToast.addOrUpdate(mc.gui.toastManager(),REMINDER,DmChat.prefix().append(Component.literal("Reminder ready").withColor(0x69DCEC)),Component.literal(text));
            }
        });
    }
}
