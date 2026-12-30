package dev.dm.mixin;

import dev.dm.spotify.Words;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Optional exact-signature bridge. Saved SkyHanni rules are never edited. */
@Pseudo
@Mixin(targets="at.hannibal2.skyhanni.mixins.hooks.VisualWordsHook",remap=false)
abstract class SkyHanniWordsMixin {
    @Inject(method="modifyOrderedText(Lnet/minecraft/util/FormattedCharSequence;)Lnet/minecraft/util/FormattedCharSequence;",at=@At("HEAD"),cancellable=true,require=0,remap=false)
    private static void dm$ordered(FormattedCharSequence text,CallbackInfoReturnable<FormattedCharSequence> ci){if(Words.ownsExternal())ci.setReturnValue(text);}
    @Inject(method="modifyString(Ljava/lang/String;)Ljava/lang/String;",at=@At("HEAD"),cancellable=true,require=0,remap=false)
    private static void dm$string(String text,CallbackInfoReturnable<String> ci){if(Words.ownsExternal())ci.setReturnValue(text);}
    @Inject(method="modifyFormattedText(Lnet/minecraft/network/chat/FormattedText;)Lnet/minecraft/network/chat/FormattedText;",at=@At("HEAD"),cancellable=true,require=0,remap=false)
    private static void dm$formatted(FormattedText text,CallbackInfoReturnable<FormattedText> ci){if(Words.ownsExternal())ci.setReturnValue(text);}
}
