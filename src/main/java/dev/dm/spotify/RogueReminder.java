package dev.dm.spotify;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.Identifier;
import java.util.regex.Pattern;

public final class RogueReminder {
    private static final RogueClock clock=new RogueClock();
    private static final Pattern MANA=Pattern.compile("(?i)(?:^|\\s)-[\\d,.]+\\s*(?:✎\\s*)?Mana\\s*\\(Speed Boost\\)");
    private static final Pattern USED=Pattern.compile("(?i)^Used Speed Boost!(?:\\s*\\([\\d,.]+ Mana\\))?$");
    static boolean confirms(String text,boolean overlay){
        String plain=text.replaceAll("§.","").trim();
        return overlay?MANA.matcher(plain).find()||USED.matcher(plain).matches():USED.matcher(plain).matches();
    }
    private static ClientLevel world;
    private static boolean armed,alert;
    private static long lastCue,alertSince,lastTraffic;
    private static boolean pressed,heldAttempt;
    private static String source="No use detected";
    private static boolean rogue(net.minecraft.world.item.ItemStack stack){
        var data=stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        if(data!=null&&"ROGUE_SWORD".equals(data.copyTag().getStringOr("id","")))return true;
        return stack.getHoverName().getString().replaceAll("§.","").toLowerCase(java.util.Locale.ROOT).contains("rogue sword");
    }
    private static void arm(long now,String cue){clock.activate(now);armed=true;alert=false;source=cue;}
    static boolean enabled(){return ModulePreferences.enabled(ModulePreferences.Feature.ROGUE_SWORD);}
    static void toggle(){
        if(ModulePreferences.set(ModulePreferences.Feature.ROGUE_SWORD,!enabled())){
            world=null;clock.clear();armed=alert=pressed=heldAttempt=false;
            lastCue=lastTraffic=0;source="No use detected";
        }
    }
    static String status(){
        var mc=Minecraft.getInstance();
        return "Rogue Sword: "+(alert?"reminder visible":armed?"tracking":"idle")+" | "+source+" | End: "+(inEnd(mc)?"yes":"not detected");
    }
    private static void sync(Minecraft mc){
        if(world!=mc.level){world=mc.level;clock.clear();armed=alert=pressed=false;lastCue=lastTraffic=0;source="No use detected";}
    }
    private static boolean checkedIslandApi;
    private static Object endIsland;
    private static java.lang.reflect.Method isInIsland;
    static boolean skyHanniEnd(){
        try {
            if(!checkedIslandApi){
                checkedIslandApi=true;
                if(net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("skyhanni")){
                    var type=Class.forName("at.hannibal2.skyhanni.data.IslandType");
                    endIsland=type.getField("THE_END").get(null);
                    isInIsland=type.getMethod("isInIsland");
                }
            }
            return isInIsland!=null&&Boolean.TRUE.equals(isInIsland.invoke(endIsland));
        } catch(ReflectiveOperationException|LinkageError ignored){return false;}
    }
    private static boolean inEnd(Minecraft mc){
        var server=mc.getCurrentServer();
        if(server==null||!ChatLogic.hypixel(server.ip)||mc.getConnection()==null)return false;
        if(skyHanniEnd())return true;
        for(var p:mc.getConnection().getOnlinePlayers()){
            var name=p.getTabListDisplayName();
            if(name!=null&&name.getString().replaceAll("§.","").trim().equalsIgnoreCase("Area: The End"))return true;
        }
        if(mc.level!=null)for(var team:mc.level.getScoreboard().getPlayerTeams()){
            String line=(team.getPlayerPrefix().getString()+team.getPlayerSuffix().getString()).replaceAll("§.","").replace("’","'");
            if(line.contains("⏣")&&(line.contains("The End")||line.contains("Dragon's Nest")||line.contains("Void Sepulture")||line.contains("Zealot Bruiser Hideout")))return true;
        }
        return false;
    }
    public static void traffic(){if(enabled()&&armed&&!alert)lastTraffic=System.nanoTime();}
    public static void time(long tick){
        if(!enabled())return;
        var mc=Minecraft.getInstance();sync(mc);
        if(world!=null)clock.sample(tick,System.nanoTime());
    }
    public static void message(String text,boolean overlay){
        if(!enabled())return;
        if(overlay)lastTraffic=System.nanoTime();
        if(!confirms(text,overlay)){
            if(armed&&source.equals("sword input (estimated)")&&text.replaceAll("§.","").toLowerCase(java.util.Locale.ROOT).contains("not enough mana")){
                armed=false;alert=true;alertSince=System.nanoTime();source="not enough mana";
            }
            return;
        }
        var mc=Minecraft.getInstance();sync(mc);
        if(world==null||!inEnd(mc))return;
        long now=System.nanoTime();
        // Ignore the same action-bar line being rebroadcast for a single cast.
        if(lastCue==0||now-lastCue>1_500_000_000L){
            arm(now,"server confirmed Speed Boost");
        }
        lastCue=now;
    }
    static void initialize(){
        net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register((player,level,hand)->{
            var mc=Minecraft.getInstance(); long now=System.nanoTime();
            if(enabled()&&player==mc.player&&rogue(player.getItemInHand(hand))&&inEnd(mc)
                &&(lastCue==0||now-lastCue>1_500_000_000L)&&!heldAttempt){
                sync(mc);arm(now,"sword input (estimated)");heldAttempt=true;
            }
            return net.minecraft.world.InteractionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc->{
            if(!enabled())return;
            sync(mc);
            long now=System.nanoTime();
            boolean down=mc.options.keyUse.isDown()&&mc.gui.screen()==null&&mc.player!=null;
            if(!down)heldAttempt=false;
            if(down&&!pressed&&!heldAttempt&&rogue(mc.player.getMainHandItem())&&inEnd(mc)&&(lastCue==0||now-lastCue>1_500_000_000L))
                arm(now,"sword input (estimated)");
            pressed=down;
            if(armed&&!alert&&clock.due(now,lastTraffic!=0&&now-lastTraffic<4_000_000_000L)){
                if(inEnd(mc)){alert=true;alertSince=System.nanoTime();}
                // If island information is briefly unavailable, retry on the next tick.
            }
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("spotify_dm","rogue_reminder"),(g,d)->{
            var mc=Minecraft.getInstance();
            if(!enabled()||!alert||world!=mc.level||mc.player==null||mc.gui.hud.isHidden())return;
            String text="Use Rogue Sword";
            int color=System.nanoTime()-alertSince<2_000_000_000L?0xFFFFFF55:0xFFE6CC86;
            g.text(TitleFonts.font(),text,(g.guiWidth()-TitleFonts.font().width(text))/2,g.guiHeight()/2+22,color);
        });
    }
}
