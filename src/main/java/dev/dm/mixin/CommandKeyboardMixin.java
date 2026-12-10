package dev.dm.mixin;

import dev.dm.spotify.CommandBindings;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=KeyboardHandler.class,priority=1100)
public abstract class CommandKeyboardMixin {
    @Inject(method="keyPress",at=@At("HEAD"),cancellable=true)
    private void dm$commandKey(long window,int action,KeyEvent event,CallbackInfo ci){
        if(CommandBindings.keyboard(window,action,event))ci.cancel();
    }
}
