package dev.dm.mixin;

import dev.dm.spotify.SvenSolver;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
abstract class SvenGlowMixin {
    @Inject(method="shouldEntityAppearGlowing",at=@At("RETURN"),cancellable=true)
    private void dm$svenGlow(Entity entity,CallbackInfoReturnable<Boolean> ci){if(SvenSolver.highlighted(entity))ci.setReturnValue(true);}
}
