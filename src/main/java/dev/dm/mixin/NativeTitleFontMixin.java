package dev.dm.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.dm.spotify.TitleFonts;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;

/** Native titles/subtitles, including RFU, use the same font for measuring and extracting glyphs. */
@Mixin(Hud.class)
abstract class NativeTitleFontMixin {
    @WrapMethod(method="extractTitle")
    private void dm$font(GuiGraphicsExtractor g,DeltaTracker delta,Operation<Void> original){TitleFonts.scoped(()->original.call(g,delta));}
}
