package dev.dm.mixin;

import dev.dm.spotify.RareDropSounds;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Optional tracker hook: run only after SkyHanni elects to issue a rare-drop title. */
@Pseudo
@Mixin(targets="at.hannibal2.skyhanni.utils.tracker.SkyHanniItemTracker",remap=false)
abstract class SkyHanniRareDropMixin {
    @Inject(method="handlePossibleRareDrop-0mM9I0c(Ljava/lang/String;IZ)V",at=@At(value="INVOKE",target="Lat/hannibal2/skyhanni/data/title/TitleManager;sendTitle-pX6VMpQ$default(Lat/hannibal2/skyhanni/data/title/TitleManager;Ljava/lang/String;Ljava/lang/String;JLjava/lang/Enum;Lat/hannibal2/skyhanni/data/title/TitleManager$TitleLocation;Lat/hannibal2/skyhanni/data/title/TitleManager$TitleAddType;DZZLat/hannibal2/skyhanni/data/title/TitleManager$CountdownTitleDisplayType;JLkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function0;JILjava/lang/Object;)Lat/hannibal2/skyhanni/data/title/TitleContext;",shift=At.Shift.AFTER),require=0,remap=false)
    private void dm$dropSound(String internalName,int amount,boolean message,CallbackInfo ci){
        RareDropSounds.detected(internalName);
    }
}
