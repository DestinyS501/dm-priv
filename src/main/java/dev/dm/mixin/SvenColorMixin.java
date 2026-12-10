package dev.dm.mixin;

import dev.dm.spotify.SvenSolver;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
abstract class SvenColorMixin {
    @Inject(method="getTeamColor",at=@At("HEAD"),cancellable=true)
    private void dm$svenColor(CallbackInfoReturnable<Integer> ci){if(SvenSolver.highlighted((Entity)(Object)this))ci.setReturnValue(SvenSolver.color());}
}
