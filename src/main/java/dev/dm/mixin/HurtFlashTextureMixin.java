package dev.dm.mixin;

import dev.dm.spotify.HurtFlash;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(OverlayTexture.class)
abstract class HurtFlashTextureMixin {
    @Shadow @Final private DynamicTexture texture;
    @Inject(method="<init>",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/texture/DynamicTexture;upload()V"))
    private void dm$prepareHurtRow(CallbackInfo ci){HurtFlash.attach(texture);}
    @Inject(method="close",at=@At("HEAD"))
    private void dm$releaseHurtRow(CallbackInfo ci){HurtFlash.detach(texture);}
}
