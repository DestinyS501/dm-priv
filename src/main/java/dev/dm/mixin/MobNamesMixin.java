package dev.dm.mixin;

import dev.dm.spotify.MobNames;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
abstract class MobNamesMixin {
    @Inject(method="extractNameTags(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;FDD)V",at=@At("TAIL"))
    private void dm$mobNames(Entity entity,EntityRenderState state,float partialTick,double distanceSq,double maximumDistanceSq,CallbackInfo ci){MobNames.filter(entity,state);}
}
