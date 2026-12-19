package dev.dm.mixin;

import dev.dm.spotify.HurtFlash;
import dev.dm.spotify.HurtFlashState;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(LivingEntityRenderer.class)
abstract class HurtFlashRendererMixin {
    @Inject(method="extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",at=@At("TAIL"))
    private void dm$classifyMob(LivingEntity entity,LivingEntityRenderState state,float partialTick,CallbackInfo ci){
        ((HurtFlashState)state).dm$hurtFlashMob(entity instanceof Mob);
    }
    @Inject(method="getOverlayCoords",at=@At("RETURN"),cancellable=true)
    private static void dm$hurtColour(LivingEntityRenderState state,float whiteProgress,CallbackInfoReturnable<Integer> ci){
        int before=ci.getReturnValueI();
        int after=HurtFlash.coordinates(before,((HurtFlashState)state).dm$hurtFlashMob());
        if(after!=before)ci.setReturnValue(after);
    }
}
