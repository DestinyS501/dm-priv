package dev.dm.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.dm.spotify.ScaleMe;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;

/** Vanilla divides preview dimensions by model scale, then resets scale to one.
 * Exclude our cosmetic world scale (and forced name) from that extraction only. */
@Mixin(InventoryScreen.class)
abstract class InventoryScaleMixin {
    @WrapMethod(method="extractRenderState(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;")
    private static EntityRenderState dm$fittedPreview(LivingEntity entity,Operation<EntityRenderState> original){
        ScaleMe.beginInventoryPreview();
        try{return original.call(entity);}
        finally{ScaleMe.endInventoryPreview();}
    }
}
