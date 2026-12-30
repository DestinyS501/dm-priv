package dev.dm.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.dm.spotify.Words;
import net.minecraft.client.gui.Font;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value=Font.class,priority=1500)
abstract class WordsFontMixin {
    @WrapMethod(method="prepareText(Ljava/lang/String;FFIZI)Lnet/minecraft/client/gui/Font$PreparedText;")
    private Font.PreparedText dm$words(String text,float x,float y,int colour,boolean shadow,int background,Operation<Font.PreparedText> original){
        if(!Words.active())return original.call(text,x,y,colour,shadow,background);
        var raw=FormattedText.of(text);var edited=Words.text(raw);
        if(edited==raw)return original.call(text,x,y,colour,shadow,background);
        var seq=Words.ordered(edited,t->Language.getInstance().getVisualOrder(t));
        return ((Font)(Object)this).prepareText(seq,x,y,colour,shadow,false,background);
    }
    @WrapMethod(method="prepareText(Lnet/minecraft/util/FormattedCharSequence;FFIZZI)Lnet/minecraft/client/gui/Font$PreparedText;")
    private Font.PreparedText dm$words(FormattedCharSequence text,float x,float y,int colour,boolean shadow,boolean inverse,int background,Operation<Font.PreparedText> original){return original.call(Words.sequence(text),x,y,colour,shadow,inverse,background);}
    @ModifyVariable(method="prepare8xTextOutline(Lnet/minecraft/util/FormattedCharSequence;FFI)Lnet/minecraft/client/gui/Font$PreparedText;",at=@At("HEAD"),argsOnly=true)
    private FormattedCharSequence dm$outline(FormattedCharSequence text){return Words.sequence(text);}
}
