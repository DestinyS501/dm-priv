package dev.dm.spotify;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.ChatFormatting;

final class DmChat {
    static MutableComponent prefix() {
        String label="[DM]";
        int[] colours={0x37E4F5,0x63EBD3,0x90F2B1,0xBDFA90};
        MutableComponent result=Component.empty();
        for(int i=0;i<label.length();i++) {
            int colour=colours[i];
            result.append(Component.literal(label.substring(i,i+1)).withStyle(s->s.withColor(colour)));
        }
        return result.append(Component.literal(" "));
    }
    static void send(String text) { send(Component.literal(text).withStyle(ChatFormatting.WHITE)); }
    static void send(Component content) {
        var mc=Minecraft.getInstance();
        mc.execute(()->mc.gui.hud.getChat().addClientSystemMessage(prefix().append(content)));
    }
}
