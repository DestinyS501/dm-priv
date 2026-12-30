package dev.dm.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.dm.spotify.Words;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value=ClientLanguage.class,priority=1500)
abstract class WordsLanguageMixin {
    @WrapMethod(method="getVisualOrder(Lnet/minecraft/network/chat/FormattedText;)Lnet/minecraft/util/FormattedCharSequence;")
    private FormattedCharSequence dm$words(FormattedText text,Operation<FormattedCharSequence> original){return Words.ordered(text,t->original.call(t));}
}
