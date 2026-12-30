package dev.dm.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.dm.spotify.Words;
import net.minecraft.client.gui.components.MultilineTextField;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value=MultilineTextField.class,priority=1500)
abstract class WordsMultilineFieldMixin {
    @WrapMethod(method="seekCursorToPoint(DD)V")
    private void dm$point(double x,double y,Operation<Void> original){Words.mute();try{original.call(x,y);}finally{Words.unmute();}}
    @WrapMethod(method="seekCursorLine(I)V")
    private void dm$line(int line,Operation<Void> original){Words.mute();try{original.call(line);}finally{Words.unmute();}}
    @WrapMethod(method="reflowDisplayLines()V")
    private void dm$reflow(Operation<Void> original){Words.mute();try{original.call();}finally{Words.unmute();}}
}
