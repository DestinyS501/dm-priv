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
        if(!TooltipScroll.begin(font,lines,x,y,g.guiWidth(),g.guiHeight(),positioner)){original.call(font,lines,x,y,positioner,background,focused);return;}
        var pose=g.pose();pose.pushMatrix();
        try{TooltipScroll.transform(pose);original.call(font,lines,x,y,positioner,background,focused);}
        finally{pose.popMatrix();}
    }
}
