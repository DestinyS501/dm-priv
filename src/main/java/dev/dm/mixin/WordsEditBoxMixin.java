package dev.dm.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.dm.spotify.Words;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;

/** Editable text and cursor positions remain logical originals, including on screens outside DM. */
@Mixin(value=EditBox.class,priority=1500)
abstract class WordsEditBoxMixin {
    @WrapMethod(method="extractWidgetRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V")
    private void dm$render(GuiGraphicsExtractor g,int mx,int my,float delta,Operation<Void> original){Words.mute();try{original.call(g,mx,my,delta);}finally{Words.unmute();}}
    @WrapMethod(method="updateTextPosition()V")
    private void dm$position(Operation<Void> original){Words.mute();try{original.call();}finally{Words.unmute();}}
    @WrapMethod(method="scrollTo(I)V")
    private void dm$scroll(int pos,Operation<Void> original){Words.mute();try{original.call(pos);}finally{Words.unmute();}}
    @WrapMethod(method="getScreenX(I)I")
    private int dm$x(int pos,Operation<Integer> original){return Words.without(()->original.call(pos));}
    @WrapMethod(method="findClickedPositionInText(Lnet/minecraft/client/input/MouseButtonEvent;)I")
    private int dm$click(MouseButtonEvent e,Operation<Integer> original){return Words.without(()->original.call(e));}
}
