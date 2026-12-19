package dev.dm.spotify;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;

/**
 * Lets the mouse wheel scroll any tooltip taller than the screen, so long item value breakdowns
 * (and long lore) stay readable. Only overflowing tooltips take the wheel; everything else keeps
 * vanilla scrolling. The offset resets when a different tooltip appears.
 */
public final class TooltipScroll {
    private static final long FRESH=150_000_000L;
    private static int offset,lastW,lastH,lastScreenH;
    private static long lastDrawn;
    private TooltipScroll(){}

    static void initialize(){
        ScreenEvents.AFTER_INIT.register((mc,screen,w,h)->ScreenMouseEvents.allowMouseScroll(screen).register((s,mx,my,dx,dy)->!scroll(dy,System.nanoTime())));
    }
    private static int min,max;
    /** Vertical shift for a tooltip of this size drawn at y; called while the tooltip is positioned. */
    public static int offset(int width,int height,int screenHeight,int y){
        if(!enabled()){min=max=offset=0;return 0;}
        long now=System.nanoTime();
        if(width!=lastW||height!=lastH||screenHeight!=lastScreenH||now-lastDrawn>FRESH)offset=0;
        lastW=width;lastH=height;lastScreenH=screenHeight;lastDrawn=now;
        // A tooltip taller than the screen may move between "top edge at 4" and "bottom edge at screen-4".
        if(height+8>screenHeight){min=Math.min(0,screenHeight-4-height-y);max=Math.max(0,4-y);}else{min=0;max=0;}
        offset=Math.max(min,Math.min(max,offset));
        return offset;
    }
    /** Consumes the wheel when the tooltip on screen is taller than the screen. Wheel up reveals the top. */
    static boolean scroll(double amount,long now){
        if(!enabled()||now-lastDrawn>FRESH||min==max||amount==0)return false;
        int next=Math.max(min,Math.min(max,offset+(int)Math.round(Math.signum(amount)*Math.max(1,Math.abs(amount))*12)));
        // Already at that end: let the wheel reach the menu and other mods.
        if(next==offset)return false;
        offset=next;return true;
    }
    static boolean test=false;
    /** SkyHanni has its own "Scrollable Tooltips"; when it is installed DM leaves the wheel to it. */
    private static final boolean SKYHANNI=net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("skyhanni");
    private static boolean enabled(){return test||ProfitTrackers.settings().tooltipScroll&&!SKYHANNI;}
    static boolean deferred(){return SKYHANNI;}
    /** For tests. */
    static void reset(){offset=0;lastW=lastH=lastScreenH=0;lastDrawn=0;min=max=0;}
}
