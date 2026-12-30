package dev.dm.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.dm.spotify.Words;
import net.minecraft.client.StringSplitter;
import net.minecraft.network.chat.*;
import net.minecraft.util.FormattedCharSequence;
import java.util.*;
import java.util.function.BiConsumer;
import org.spongepowered.asm.mixin.Mixin;

/** Replacement lengths enter vanilla layout before line splitting; raw cursor-index APIs stay raw. */
@Mixin(value=StringSplitter.class,priority=1500)
abstract class WordsSplitterMixin {
    @WrapMethod(method="stringWidth(Ljava/lang/String;)F")
    private float dm$stringWidth(String text,Operation<Float> original){
        if(!Words.active())return original.call(text);var raw=FormattedText.of(text);var edited=Words.text(raw);
        return edited==raw?original.call(text):((StringSplitter)(Object)this).stringWidth(edited);
    }
    @WrapMethod(method="stringWidth(Lnet/minecraft/network/chat/FormattedText;)F")
    private float dm$textWidth(FormattedText text,Operation<Float> original){return original.call(Words.text(text));}
    @WrapMethod(method="stringWidth(Lnet/minecraft/util/FormattedCharSequence;)F")
    private float dm$sequenceWidth(FormattedCharSequence text,Operation<Float> original){return original.call(Words.sequence(text));}
    @WrapMethod(method="headByWidth(Lnet/minecraft/network/chat/FormattedText;ILnet/minecraft/network/chat/Style;)Lnet/minecraft/network/chat/FormattedText;")
    private FormattedText dm$head(FormattedText text,int width,Style style,Operation<FormattedText> original){var edited=Words.text(text,style);return Words.mark(original.call(edited,width,style),edited);}
    @WrapMethod(method="splitLines(Ljava/lang/String;ILnet/minecraft/network/chat/Style;)Ljava/util/List;")
    private List<FormattedText> dm$lines(String text,int width,Style style,Operation<List<FormattedText>> original){
        if(!Words.active())return original.call(text,width,style);var raw=FormattedText.of(text);var edited=Words.text(raw,style);
        return edited==raw?original.call(text,width,style):((StringSplitter)(Object)this).splitLines(edited,width,style);
    }
    @WrapMethod(method="splitLines(Lnet/minecraft/network/chat/FormattedText;ILnet/minecraft/network/chat/Style;Ljava/util/function/BiConsumer;)V")
    private void dm$lines(FormattedText text,int width,Style style,BiConsumer<FormattedText,Boolean> consumer,Operation<Void> original){
        var edited=Words.text(text,style);BiConsumer<FormattedText,Boolean> wrapped=(line,wrappedLine)->consumer.accept(Words.mark(line,edited),wrappedLine);original.call(edited,width,style,wrapped);
    }
}
