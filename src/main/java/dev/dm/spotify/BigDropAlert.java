package dev.dm.spotify;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Valuable tracker drops: a "+Tracker Drop" chat line, a title, the totem-of-undying animation
 * showing the item (what NoPo adds on top of SkyHanni) and DM's custom rare-drop sound.
 * One alert per pickup; the threshold defaults to 5M like the user's SkyHanni setting.
 */
final class BigDropAlert {
    private static final RareDropGate GATE=new RareDropGate();
    private BigDropAlert(){}

    static boolean qualifies(double value,double threshold){return threshold>0&&value>=threshold;}
    static String chatText(String id,long amount,double value){
        return "§a+Tracker Drop§7: "+(amount>1?"§7"+SkyText.grouped(amount)+"x ":"")+SkyData.displayName(id)+" §7(§6"+SkyText.coins(value)+"§7)";
    }

    static void consider(String id,long amount,double value,ItemStack stack){
        var s=ProfitTrackers.settings();
        if(!qualifies(value,s.alertThreshold))return;
        var mc=Minecraft.getInstance();if(mc==null)return;
        if(!mc.isSameThread()){mc.execute(()->consider(id,amount,value,stack));return;}
        if(!GATE.accept(id+"#"+amount,System.nanoTime()))return;
        fire(id,amount,value,stack,s.alertChat,s.alertTitle,s.totem(),s.alertSound);
    }
    static void preview(){
        var s=ProfitTrackers.settings();
        String id=SkyData.info("JUDGEMENT_CORE")!=null?"JUDGEMENT_CORE":"SKYBLOCK_COIN";
        double v=Math.max(s.alertThreshold,ProfitTracker.price(id));
        fire(id,1,v,null,s.alertChat,s.alertTitle,s.totem(),s.alertSound);
    }
    private static void fire(String id,long amount,double value,ItemStack stack,boolean chat,boolean title,boolean totem,boolean sound){
        var mc=Minecraft.getInstance();var p=mc.player;if(p==null)return;
        if(chat)DmChat.send(Component.literal(chatText(id,amount,value)));
        if(title){
            mc.gui.hud.setTimes(5,40,10);
            mc.gui.hud.setTitle(Component.literal("§a+ "+(amount>1?SkyText.grouped(amount)+"x ":"")+SkyData.displayName(id)));
            mc.gui.hud.setSubtitle(Component.literal(SkyText.coins(value)+" coins").withStyle(ChatFormatting.GOLD));
        }
        if(totem)try{p.displayItemActivation(stack!=null&&!stack.isEmpty()?stack.copyWithCount(1):SkyItems.icon(id));}catch(RuntimeException ignored){}
        // While SkyHanni is installed its own alert already plays the custom sound through DM's mixin.
        if(sound&&!FabricLoader.getInstance().isModLoaded("skyhanni"))RareDropSounds.detected(id);
    }
}
