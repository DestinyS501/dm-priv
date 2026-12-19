package dev.dm.mixin;

import dev.dm.spotify.LaserTintState;
import net.minecraft.client.renderer.entity.state.GuardianRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(GuardianRenderState.class)
abstract class GuardianTintStateMixin implements LaserTintState {
    @Unique private int dm$laserColor;
    @Unique private float dm$laserWidth=1;
    public int dm$laserTint(){return dm$laserColor;}
    public void dm$laserTint(int color){dm$laserColor=color;}
    public float dm$laserWidth(){return dm$laserWidth;}
    public void dm$laserWidth(float width){dm$laserWidth=width;}
}
