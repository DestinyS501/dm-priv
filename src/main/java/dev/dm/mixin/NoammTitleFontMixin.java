package dev.dm.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.dm.spotify.TitleFonts;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.*;

@Pseudo
@Mixin(targets="com.github.noamm9.features.impl.floor7.F7Titles",remap=false)
abstract class NoammTitleFontMixin {
    @WrapMethod(method={"init$lambda$3","init$lambda$8","init$lambda$13","init$lambda$18","init$lambda$23"},require=0,remap=false)
    private static kotlin.Pair<?,?> dm$font(GuiGraphicsExtractor g,boolean preview,Operation<kotlin.Pair<?,?>> original){return TitleFonts.scoped(()->original.call(g,preview));}
}
