package dev.dm.mixin;

import dev.dm.spotify.HurtFlashState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
abstract class HurtFlashStateMixin implements HurtFlashState {
    @Unique private boolean dm$hurtFlashMob;
    public boolean dm$hurtFlashMob(){return dm$hurtFlashMob;}
    public void dm$hurtFlashMob(boolean mob){dm$hurtFlashMob=mob;}
}
