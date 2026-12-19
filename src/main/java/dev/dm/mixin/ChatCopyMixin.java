package dev.dm.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import dev.dm.spotify.ChatCopy;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Right-click a chat message to copy it (see {@link ChatCopy}); left-clicks stay vanilla. */
@Mixin(ChatScreen.class)
abstract class ChatCopyMixin {
    @Shadow private ChatComponent.DisplayMode displayMode;
    @Inject(method="mouseClicked",at=@At("HEAD"),cancellable=true)
    private void dm$copy(MouseButtonEvent event,boolean doubled,CallbackInfoReturnable<Boolean> cir){
        if(event.button()==InputConstants.MOUSE_BUTTON_RIGHT&&ChatCopy.rightClick(event.x(),event.y(),displayMode))cir.setReturnValue(true);
    }
}
