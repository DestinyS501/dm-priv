package dev.dm.mixin;

import dev.dm.spotify.CommandBindings;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=MouseHandler.class,priority=1100)
public abstract class CommandMouseMixin {
    @Inject(method="onButton",at=@At("HEAD"),cancellable=true)
    private void dm$commandMouse(long window,MouseButtonInfo event,int action,CallbackInfo ci){
        if(CommandBindings.mouse(window,event,action))ci.cancel();
    }
}
