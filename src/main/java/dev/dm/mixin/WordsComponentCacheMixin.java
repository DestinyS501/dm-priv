package dev.dm.mixin;

import dev.dm.spotify.Words;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Invalidate only this component's visual cache when preferences change; its raw text is untouched. */
@Mixin(MutableComponent.class)
abstract class WordsComponentCacheMixin {
    @Shadow private Language decomposedWith;
    @Unique private long dm$wordRevision=Long.MIN_VALUE;
    @Inject(method="getVisualOrderText()Lnet/minecraft/util/FormattedCharSequence;",at=@At("HEAD"))
    private void dm$revision(CallbackInfoReturnable<FormattedCharSequence> ci){long revision=Words.cacheRevision();if(dm$wordRevision!=revision){dm$wordRevision=revision;decomposedWith=null;}}
}
