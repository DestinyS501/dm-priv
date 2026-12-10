package dev.dm.mixin;

import dev.dm.spotify.RfuRareBridge;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="cloud.glitchdev.rfu.utils.Title$displayTitles$1",remap=false)
abstract class RfuDisplayingTitleMixin {
    @Inject(method="invokeSuspend$lambda$0(Lcloud/glitchdev/rfu/utils/Title$TitleObj;)V",at=@At("HEAD"),require=0,remap=false)
    private static void dm$show(@Coerce Object title,CallbackInfo ci){RfuRareBridge.displaying(title);}
}
