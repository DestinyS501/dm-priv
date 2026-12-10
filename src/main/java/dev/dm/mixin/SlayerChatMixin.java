package dev.dm.mixin;

import dev.dm.spotify.SlayerHud;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatComponent.class)
public abstract class SlayerChatMixin {
    // Hide only the rendered queue. Vanilla logging, retained messages and mod events still run.
    @Inject(method="addMessageToDisplayQueue",at=@At("HEAD"),cancellable=true)
    private void dm$slayerDisplay(GuiMessage message,CallbackInfo ci){
        if(message.source()!=GuiMessageSource.PLAYER&&SlayerHud.hide(message.content().getString()))ci.cancel();
    }
}
