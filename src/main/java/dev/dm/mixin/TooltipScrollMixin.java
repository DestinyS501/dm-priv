package dev.dm.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.dm.spotify.TooltipScroll;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import org.joml.Vector2i;
import org.joml.Vector2ic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Shifts tooltips taller than the screen by the wheel offset from {@link TooltipScroll}. */
@Mixin(GuiGraphicsExtractor.class)
abstract class TooltipScrollMixin {
    @WrapOperation(method="tooltip",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;positionTooltip(IIIIII)Lorg/joml/Vector2ic;"))
    private Vector2ic dm$scroll(ClientTooltipPositioner positioner,int screenW,int screenH,int x,int y,int w,int h,Operation<Vector2ic> original){
        Vector2ic pos=original.call(positioner,screenW,screenH,x,y,w,h);
        int dy=TooltipScroll.offset(w,h,screenH,pos.y());
        return dy==0?pos:new Vector2i(pos.x(),pos.y()+dy);
    }
}
