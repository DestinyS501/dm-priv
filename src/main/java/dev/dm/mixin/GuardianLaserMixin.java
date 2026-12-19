package dev.dm.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.dm.spotify.EmanLasers;
import dev.dm.spotify.LaserTint;
import dev.dm.spotify.LaserTintState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.GuardianRenderer;
import net.minecraft.client.renderer.entity.state.GuardianRenderState;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuardianRenderer.class)
abstract class GuardianLaserMixin {
    @Inject(method="extractRenderState(Lnet/minecraft/world/entity/monster/Guardian;Lnet/minecraft/client/renderer/entity/state/GuardianRenderState;F)V",at=@At("TAIL"))
    private void dm$capture(Guardian entity,GuardianRenderState state,float partialTick,CallbackInfo ci){
        var tint=(LaserTintState)state;int color=EmanLasers.tint(entity);
        tint.dm$laserTint(color);tint.dm$laserWidth(color==0?1:EmanLasers.thickness());
    }
    @WrapOperation(method="submit(Lnet/minecraft/client/renderer/entity/state/GuardianRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
        at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/entity/GuardianRenderer;renderBeam(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/world/phys/Vec3;FFF)V"))
    private void dm$scope(PoseStack pose,SubmitNodeCollector collector,Vec3 direction,float time,float scale,float animation,Operation<Void> original,@Local(argsOnly=true) GuardianRenderState state){
        var tint=(LaserTintState)state;int previous=LaserTint.enter(tint.dm$laserTint());
        float width=LaserTint.enterWidth(tint.dm$laserWidth());
        try{original.call(pose,collector,direction,time,scale,animation);}finally{LaserTint.leaveWidth(width);LaserTint.leave(previous);}
    }
    // Radius is captured into deferred geometry; the beam axis and length are not scaled.
    @ModifyConstant(method="renderBeam",constant={@Constant(floatValue=.2f),@Constant(floatValue=.282f)})
    private static float dm$radius(float original){return LaserTint.radius(original);}
    // Recolour the three captured RGB values, keeping vanilla UV, light and timing.
    @ModifyVariable(method="renderBeam",at=@At("STORE"),ordinal=0)
    private static int dm$red(int original){return LaserTint.channel(original,16);}
    @ModifyVariable(method="renderBeam",at=@At("STORE"),ordinal=1)
    private static int dm$green(int original){return LaserTint.channel(original,8);}
    @ModifyVariable(method="renderBeam",at=@At("STORE"),ordinal=2)
    private static int dm$blue(int original){return LaserTint.channel(original,0);}
}
