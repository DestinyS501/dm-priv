package dev.dm.mixin;

import dev.dm.spotify.ChatTools;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(ChatScreen.class)
abstract class ChatTabsMixin {
    @Shadow protected EditBox input;
    @Inject(method="extractRenderState",at=@At("TAIL"))
    private void dm$tabs(GuiGraphicsExtractor g,int x,int y,float delta,CallbackInfo ci){
        if(!input.getValue().stripLeading().startsWith("/")){
            ChatTools.drawTabs(g,x,y);if(ChatTools.tabs())input.setHint(ChatTools.inputHint());
        }
    }
    @Inject(method="mouseClicked",at=@At("HEAD"),cancellable=true)
    private void dm$click(MouseButtonEvent e,boolean twice,CallbackInfoReturnable<Boolean> ci){
        if(e.button()==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT&&!input.getValue().stripLeading().startsWith("/")&&ChatTools.clickTab(e.x(),e.y()))ci.setReturnValue(true);
    }
    @Inject(method="keyPressed",at=@At("HEAD"),cancellable=true)
    private void dm$invalidTarget(KeyEvent key,CallbackInfoReturnable<Boolean> ci){
        if(key.isConfirmation()&&ChatTools.rejectRoute(input.getValue()))ci.setReturnValue(true);
    }
    @Inject(method="handleChatInput",at=@At("HEAD"),cancellable=true)
    private void dm$validate(String message,boolean history,CallbackInfo ci){if(ChatTools.rejectRoute(message))ci.cancel();}
    @ModifyVariable(method="handleChatInput",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private String dm$route(String message){return ChatTools.routeInput(message);}
}
