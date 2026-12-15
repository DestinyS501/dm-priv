package dev.dm.mixin;

import dev.dm.spotify.RareDropSounds;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Optional tracker hook: run only after SkyHanni elects to issue a rare-drop title.
 * SkyHanni is Kotlin, so these methods have hyphenated, hash-suffixed JVM names
 * (handlePossibleRareDrop-0mM9I0c, sendTitle-pX6VMpQ$default). Mixin's literal selector parser
 * rejects '-' in a name and crashes the game while SkyHanni loads (0.32.0). Regex selectors
 * accept it, also tolerate a changed hash suffix, and with require=0 a future SkyHanni that no
 * longer matches simply skips this optional hook instead of crashing.
 */
@Pseudo
@Mixin(targets="at.hannibal2.skyhanni.utils.tracker.SkyHanniItemTracker",remap=false)
abstract class SkyHanniRareDropMixin {
    @Inject(method="name=/^handlePossibleRareDrop-[A-Za-z0-9_]+$/ desc=/^\\(Ljava\\/lang\\/String;IZ\\)V$/",at=@At(value="INVOKE",target="owner=/^at\\/hannibal2\\/skyhanni\\/data\\/title\\/TitleManager$/ name=/^sendTitle-[A-Za-z0-9_]+\\$default$/",shift=At.Shift.AFTER),require=0,remap=false)
    private void dm$dropSound(String internalName,int amount,boolean message,CallbackInfo ci){
        RareDropSounds.detected(internalName);
    }
}
