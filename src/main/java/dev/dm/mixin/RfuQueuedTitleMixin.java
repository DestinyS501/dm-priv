package dev.dm.mixin;

import dev.dm.spotify.RfuRareBridge;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets="cloud.glitchdev.rfu.utils.Title$TitleObj",remap=false)
abstract class RfuQueuedTitleMixin {
    @Inject(method="<init>(Ljava/lang/String;Ljava/lang/String;IIILkotlin/jvm/functions/Function0;)V",at=@At("TAIL"),require=0,remap=false)
    private void dm$tag(CallbackInfo ci){RfuRareBridge.created(this);}
}
