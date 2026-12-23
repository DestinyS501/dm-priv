package dev.dm.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.dm.spotify.TooltipScroll;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.List;

/**
 * Moves and zooms tooltips by the wheel offsets from {@link TooltipScroll}. Wraps the whole tooltip
 * call, so it also covers mods (such as Athen's custom tooltips) that replace vanilla's drawing.
 */
@Mixin(GuiGraphicsExtractor.class)
abstract class TooltipScrollMixin {
    @WrapMethod(method="tooltip")
    private void dm$transform(Font font,List<ClientTooltipComponent> lines,int x,int y,ClientTooltipPositioner positioner,Identifier background,boolean focused,Operation<Void> original){
        var g=(GuiGraphicsExtractor)(Object)this;
        if(!TooltipScroll.render(g,font,lines,positioner,focused,(content,pos,header)->original.call(font,content,x,y,pos,background,header)))
            original.call(font,lines,x,y,positioner,background,focused);
    }
    // Athen's renderer clips against these after placement. Only the current DM tooltip gets
    // virtual layout space, so its own clip doesn't discard the lines we need to scroll to.
    @Inject(method="guiWidth",at=@At("RETURN"),cancellable=true)
    private void dm$tooltipWidth(CallbackInfoReturnable<Integer> ci){ci.setReturnValue(TooltipScroll.viewportWidth(ci.getReturnValue()));}
    @Inject(method="guiHeight",at=@At("RETURN"),cancellable=true)
    private void dm$tooltipHeight(CallbackInfoReturnable<Integer> ci){ci.setReturnValue(TooltipScroll.viewportHeight(ci.getReturnValue()));}
}
