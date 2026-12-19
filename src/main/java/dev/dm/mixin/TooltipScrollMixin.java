package dev.dm.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.dm.spotify.TooltipScroll;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import org.joml.Vector2ic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Moves and zooms tooltips by the wheel offsets from {@link TooltipScroll}. */
@Mixin(GuiGraphicsExtractor.class)
abstract class TooltipScrollMixin {
    @WrapOperation(method="tooltip",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;positionTooltip(IIIIII)Lorg/joml/Vector2ic;"))
    private Vector2ic dm$position(ClientTooltipPositioner positioner,int screenW,int screenH,int x,int y,int w,int h,Operation<Vector2ic> original){
        // Fit the tooltip as it will be drawn (zoomed), then remember where it went.
        Vector2ic pos=original.call(positioner,screenW,screenH,x,y,TooltipScroll.fitWidth(w),TooltipScroll.fitHeight(h));
        TooltipScroll.positioned(w,h,screenW,screenH,pos.x(),pos.y());
        return pos;
    }
    @Inject(method="tooltip",at=@At(value="INVOKE",target="Lorg/joml/Matrix3x2fStack;pushMatrix()Lorg/joml/Matrix3x2fStack;",shift=At.Shift.AFTER))
    private void dm$transform(CallbackInfo ci){
        TooltipScroll.transform(((GuiGraphicsExtractor)(Object)this).pose());
    }
}
