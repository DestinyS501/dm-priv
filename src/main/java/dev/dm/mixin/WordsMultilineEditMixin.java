package dev.dm.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.dm.spotify.Words;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.MultiLineEditBox;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value=MultiLineEditBox.class,priority=1500)
abstract class WordsMultilineEditMixin {
    @WrapMethod(method="extractContents(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V")
    private void dm$contents(GuiGraphicsExtractor g,int x,int y,float delta,Operation<Void> original){Words.mute();try{original.call(g,x,y,delta);}finally{Words.unmute();}}
}
