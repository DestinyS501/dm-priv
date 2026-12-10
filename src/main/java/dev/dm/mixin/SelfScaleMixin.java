package dev.dm.mixin;

import dev.dm.spotify.ScaleMe;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Only the local avatar's cosmetic render state is changed. */
@Mixin(AvatarRenderer.class)
public abstract class SelfScaleMixin {
    @Inject(method="extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",at=@At("TAIL"))
    private void dm$scaleSelf(Avatar avatar,AvatarRenderState state,float partialTick,CallbackInfo ci){
        ScaleMe.transform(state,ScaleMe.factorFor(avatar));
    }

    @Inject(method="shouldShowName(Lnet/minecraft/world/entity/Avatar;D)Z",at=@At("HEAD"),cancellable=true)
    private void dm$showOwnName(Avatar avatar,double distance,CallbackInfoReturnable<Boolean> ci){
        if(ScaleMe.showOwnName(avatar))ci.setReturnValue(true);
    }
}
