package dev.dm.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.dm.spotify.TitleFonts;
import org.spongepowered.asm.mixin.*;

@Pseudo
@Mixin(targets="at.hannibal2.skyhanni.data.title.TitleContext",remap=false)
abstract class SkyHanniTitleFontMixin {
    @WrapMethod(method={"tryRenderGlobalTitle()V","tryRenderInventoryTitle()V"},require=0,remap=false)
    private void dm$font(Operation<Void> original){TitleFonts.scoped(()->original.call());}
}
